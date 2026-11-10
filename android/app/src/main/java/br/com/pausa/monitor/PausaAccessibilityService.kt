package br.com.pausa.monitor

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.*
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import br.com.pausa.PausaApplication
import br.com.pausa.RestrictionActivity
import br.com.pausa.core.AccessDecision
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

data class MonitorStatus(
    val connected: Boolean = false,
    val counting: Boolean = false,
    val blocked: Boolean = false,
    val error: String? = null,
)

object MonitorRuntime {
    internal val mutableState = MutableStateFlow(MonitorStatus())
    val state = mutableState.asStateFlow()
    internal var acknowledgedRestriction: String? = null
}

class PausaAccessibilityService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val signals = Channel<Signal>(Channel.UNLIMITED)
    private val graph get() = (application as PausaApplication).graph
    private val repository get() = graph.repository
    private var foregroundPackage: String? = null
    private var lastMark = 0L
    private var countingPackage: String? = null
    private var countingGeneration: String? = null
    private var openingRestriction: String? = null
    private var registeredReceiver = false
    private var keyboardPackages = emptySet<String>()

    private sealed interface Signal {
        data class Window(val pkg: String) : Signal
        data class VerifyLaunch(val id: String) : Signal
        data object Tick : Signal
        data object Screen : Signal
        data object Refresh : Signal
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) { signals.trySend(Signal.Screen) }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        lastMark = SystemClock.elapsedRealtime()
        keyboardPackages = getSystemService(InputMethodManager::class.java).enabledInputMethodList.map { it.packageName }.toSet()
        MonitorRuntime.mutableState.value = MonitorStatus(connected = true)
        ContextCompat.registerReceiver(this, screenReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_USER_PRESENT)
        }, ContextCompat.RECEIVER_NOT_EXPORTED)
        registeredReceiver = true
        scope.launch {
            for (signal in signals) {
                try { handle(signal) }
                catch (error: Exception) {
                    if (error is CancellationException) throw error
                    countingPackage = null
                    openingRestriction = null
                    MonitorRuntime.mutableState.value = MonitorStatus(true, error = "Controle pausado: volte ao Pausa para verificar o acesso.")
                    try {
                        repository.setActive(false)
                        repository.recordMonitorEvent("Falha no monitor: controle pausado para verificação.")
                    } catch (nested: Exception) { if (nested is CancellationException) throw nested }
                }
            }
        }
        scope.launch {
            repository.snapshot.filterNotNull().map { state ->
                val row = state.current
                // Ignore ordinary balance updates so timer writes cannot feed themselves.
                listOf(row.profile, row.generation, row.active, row.selectedPackages, row.remainingMs == 0L, row.rewardCount, state.focus)
            }.distinctUntilChanged().collectLatest { signals.send(Signal.Refresh) }
        }
        scope.launch { while (isActive) { delay(1_000); signals.send(Signal.Tick) } }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg in keyboardPackages && event.className?.toString() == "android.inputmethodservice.SoftInputWindow") return
        signals.trySend(Signal.Window(pkg))
    }

    private fun unlocked() = getSystemService(PowerManager::class.java).isInteractive &&
        !getSystemService(KeyguardManager::class.java).isKeyguardLocked

    private suspend fun handle(signal: Signal) {
        if (signal is Signal.VerifyLaunch) {
            if (openingRestriction == signal.id) {
                openingRestriction = null
                if (MonitorRuntime.acknowledgedRestriction != signal.id) fallbackHome()
                else repository.recordMonitorEvent("Tela de restrição confirmada em primeiro plano.")
            }
            return
        }
        val now = SystemClock.elapsedRealtime()
        val stored = repository.snapshot.value?.current
        if (stored?.profile == "NORMAL" && stored.period != LocalDate.now().toString()) repository.refresh()
        val previous = countingPackage
        val generation = countingGeneration
        if (previous != null && generation != null && now > lastMark) repository.consume(now - lastMark, previous, true, generation)
        lastMark = now
        if (signal is Signal.Window && unlocked()) foregroundPackage = signal.pkg
        val state = repository.snapshot.value
        val row = state?.current
        val decision = if (row != null) AccessDecision.evaluate(row.active, foregroundPackage in row.selectedPackages,
            row.remainingMs, state.focus.window(), LocalDateTime.now()) else AccessDecision.PAUSED
        val blocked = unlocked() && decision.restricted
        countingPackage = if (unlocked() && decision == AccessDecision.ALLOWED) foregroundPackage else null
        countingGeneration = if (countingPackage != null) row?.generation else null
        if (blocked && openingRestriction == null) openRestriction(requireNotNull(foregroundPackage))
        MonitorRuntime.mutableState.value = MonitorStatus(true, countingPackage != null, blocked)
    }

    private suspend fun openRestriction(origin: String) {
        val id = UUID.randomUUID().toString()
        openingRestriction = id
        countingPackage = null
        try {
            startActivity(Intent(this, RestrictionActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(RestrictionActivity.EXTRA_ORIGIN, origin).putExtra(RestrictionActivity.EXTRA_REQUEST, id))
            repository.recordMonitorEvent("Abertura da tela de restrição solicitada.")
            scope.launch { delay(1_200); signals.send(Signal.VerifyLaunch(id)) }
        } catch (_: ActivityNotFoundException) { openingRestriction = null; fallbackHome() }
        catch (_: SecurityException) { openingRestriction = null; fallbackHome() }
    }

    private suspend fun fallbackHome() {
        val sentHome = performGlobalAction(GLOBAL_ACTION_HOME)
        foregroundPackage = null
        countingPackage = null
        repository.recordMonitorEvent(if (sentHome) "Android impediu a tela de restrição. Início aberto; abra o Pausa manualmente."
            else "Não foi possível abrir a restrição ou o início. Use o botão de início e abra o Pausa.")
        Toast.makeText(this, "Abra o Pausa para estudar. O acesso continua restrito.", Toast.LENGTH_LONG).show()
    }

    override fun onInterrupt() {
        countingPackage = null; foregroundPackage = null; openingRestriction = null
        MonitorRuntime.mutableState.value = MonitorStatus(true, error = "Serviço interrompido. Retome o controle no Pausa.")
        pauseControl()
    }

    override fun onDestroy() {
        if (registeredReceiver) unregisterReceiver(screenReceiver)
        signals.close(); scope.cancel()
        MonitorRuntime.mutableState.value = MonitorStatus()
        pauseControl()
        super.onDestroy()
    }

    private fun pauseControl() {
        graph.scope.launch {
            try { repository.setActive(false) }
            catch (error: Exception) { if (error is CancellationException) throw error }
        }
    }
}
