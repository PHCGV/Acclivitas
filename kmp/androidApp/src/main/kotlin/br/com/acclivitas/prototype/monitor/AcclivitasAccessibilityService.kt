package br.com.acclivitas.prototype.monitor

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import br.com.acclivitas.prototype.NativeAndroidApplication
import br.com.acclivitas.prototype.RestrictionActivity
import br.com.acclivitas.prototype.shared.PrototypeGraph
import br.com.acclivitas.prototype.shared.data.ObserverSessionContext
import br.com.acclivitas.prototype.shared.data.StudySnapshot
import br.com.acclivitas.prototype.shared.monitor.MonitorAuthorization
import br.com.acclivitas.prototype.shared.monitor.NativeAuthorizationStatus
import br.com.acclivitas.prototype.shared.monitor.AndroidMonitorRuntime
import br.com.pausa.core.AccessDecision
import br.com.pausa.core.monitor.ForegroundSample
import br.com.pausa.core.monitor.ForegroundUsageTracker
import br.com.pausa.core.monitor.MonitorBackendKind
import br.com.pausa.core.monitor.ObservedConsumptionStatus
import br.com.pausa.core.monitor.ObservedUsageContext
import java.time.LocalDateTime as JavaLocalDateTime
import java.util.UUID
import kotlinx.datetime.LocalDateTime as KotlinxLocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground-only AccessibilityService for `ANDROID_ACCESSIBILITY` mode.
 *
 * Strictly observes `TYPE_WINDOW_STATE_CHANGED` package names while the screen is unlocked,
 * filters active IME packages, charges budget atomically using Room + monotonic epochs/cursors,
 * and launches `RestrictionActivity` (with `VerifyLaunch` -> `GLOBAL_ACTION_HOME` fallback).
 * Never reads window content, text, or notifications, and never disables persisted policy on interrupt/destroy.
 */
class AcclivitasAccessibilityService : AccessibilityService() {

    private sealed interface ServiceCommand {
        data class Connected(val monotonicMs: Long) : ServiceCommand
        data class WindowChanged(val packageName: String?, val monotonicMs: Long) : ServiceCommand
        data class ScreenStateChanged(val unlocked: Boolean, val monotonicMs: Long) : ServiceCommand
        data class Tick(val monotonicMs: Long) : ServiceCommand
        data class PolicySnapshotUpdated(val snapshot: StudySnapshot, val monotonicMs: Long) : ServiceCommand
        data object Interrupted : ServiceCommand
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val tracker = ForegroundUsageTracker(maxSampleGapMs = MAX_SAMPLE_GAP_MS)
    private var serviceScope: CoroutineScope? = null
    private var commands: Channel<ServiceCommand>? = null
    private var tickerJob: Job? = null
    private var snapshotObserverJob: Job? = null
    private var receiverRegistered = false

    private var currentForegroundPackage: String? = null
    private var lastNativeObservationMs: Long? = null
    private var foregroundContext: Triple<Long, String, String>? = null
    private var observerSession: ObserverSessionContext? = null
    private var lastRestrictionLaunchAtMs: Long = Long.MIN_VALUE
    private var pendingVerifyJob: Job? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            if (action == Intent.ACTION_SCREEN_OFF ||
                action == Intent.ACTION_SCREEN_ON ||
                action == Intent.ACTION_USER_PRESENT
            ) {
                enqueue(
                    ServiceCommand.ScreenStateChanged(
                        unlocked = queryScreenUnlocked(),
                        monotonicMs = monotonicNowMs(),
                    ),
                )
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        AndroidMonitorRuntime.setConnected(true)
        registerScreenReceiver()
        startWorkerIfNeeded()
        enqueue(ServiceCommand.Connected(monotonicMs = monotonicNowMs()))
        refreshGatewayAuthorizationAsync()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString()?.trim().orEmpty()
        if (pkg in queryEnabledImePackages()) return
        enqueue(ServiceCommand.WindowChanged(packageName = pkg.takeIf { it.isNotEmpty() }, monotonicMs = monotonicNowMs()))
    }

    override fun onInterrupt() {
        // Never overwrite persisted nativePolicy.active on system interruption.
        AndroidMonitorRuntime.setConnected(false)
        enqueue(ServiceCommand.Interrupted)
    }

    override fun onDestroy() {
        AndroidMonitorRuntime.setConnected(false)
        unregisterScreenReceiver()
        stopWorker()
        super.onDestroy()
    }

    private fun startWorkerIfNeeded() {
        if (serviceScope != null) return
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val channel = Channel<ServiceCommand>(Channel.UNLIMITED)
        serviceScope = scope
        commands = channel

        scope.launch {
            for (cmd in channel) {
                try {
                    handleCommand(scope, cmd)
                } catch (c: CancellationException) {
                    throw c
                } catch (_: Throwable) {
                    invalidateForeground()
                }
            }
        }

        val graph = resolveGraph() ?: return
        snapshotObserverJob = scope.launch {
            graph.repository.state.collectLatest { snap ->
                if (snap != null) {
                    enqueue(ServiceCommand.PolicySnapshotUpdated(snap, monotonicNowMs()))
                }
            }
        }
    }

    private fun stopWorker() {
        pendingVerifyJob?.cancel()
        pendingVerifyJob = null
        tickerJob?.cancel()
        tickerJob = null
        snapshotObserverJob?.cancel()
        snapshotObserverJob = null
        commands?.close()
        commands = null
        serviceScope?.cancel()
        serviceScope = null
        tracker.reset()
        observerSession = null
        currentForegroundPackage = null
        lastNativeObservationMs = null
        foregroundContext = null
    }

    private fun enqueue(command: ServiceCommand) {
        commands?.trySend(command)
    }

    private suspend fun handleCommand(scope: CoroutineScope, command: ServiceCommand) {
        val graph = resolveGraph() ?: return
        val repository = graph.repository
        val snapshot = if (command is ServiceCommand.Tick) repository.refresh()
            else repository.state.value ?: repository.initialize()
        if (snapshot.backend != MonitorBackendKind.ANDROID_ACCESSIBILITY) {
            invalidateForeground()
            return
        }

        val capturedAtMs = when (command) {
            is ServiceCommand.Connected -> command.monotonicMs
            is ServiceCommand.WindowChanged -> command.monotonicMs
            is ServiceCommand.ScreenStateChanged -> command.monotonicMs
            is ServiceCommand.Tick -> command.monotonicMs
            is ServiceCommand.PolicySnapshotUpdated -> command.monotonicMs
            ServiceCommand.Interrupted -> null
        }
        if (capturedAtMs != null && monotonicNowMs() - capturedAtMs > MAX_SAMPLE_GAP_MS) {
            invalidateForeground()
            return
        }

        when (command) {
            is ServiceCommand.Connected -> {
                invalidateForeground()
                observerSession = repository.allocateObserverEpoch(command.monotonicMs)
                tracker.reset()
                evaluateCurrentForeground(
                    scope = scope,
                    graph = graph,
                    snapshot = repository.state.value ?: snapshot,
                    monotonicMs = command.monotonicMs,
                    unlocked = queryScreenUnlocked(),
                )
            }

            is ServiceCommand.WindowChanged -> {
                currentForegroundPackage = command.packageName
                lastNativeObservationMs = command.monotonicMs
                foregroundContext = snapshot.settings.nativePolicy?.let {
                    Triple(it.policyRevision, snapshot.budget.profile.name, snapshot.budget.generation)
                }
                evaluateCurrentForeground(
                    scope = scope,
                    graph = graph,
                    snapshot = snapshot,
                    monotonicMs = command.monotonicMs,
                    unlocked = queryScreenUnlocked(),
                )
            }

            is ServiceCommand.ScreenStateChanged -> {
                // Unlock is not evidence that the previously selected app is still foreground.
                invalidateForeground()
            }

            is ServiceCommand.Tick -> {
                val previous = lastNativeObservationMs
                if (previous == null || command.monotonicMs < previous ||
                    command.monotonicMs - previous > MAX_SAMPLE_GAP_MS
                ) {
                    invalidateForeground()
                    return
                }
                lastNativeObservationMs = command.monotonicMs
                evaluateCurrentForeground(
                    scope = scope,
                    graph = graph,
                    snapshot = snapshot,
                    monotonicMs = command.monotonicMs,
                    unlocked = queryScreenUnlocked(),
                )
            }

            is ServiceCommand.PolicySnapshotUpdated -> {
                evaluateCurrentForeground(
                    scope = scope,
                    graph = graph,
                    snapshot = command.snapshot,
                    monotonicMs = command.monotonicMs,
                    unlocked = queryScreenUnlocked(),
                )
            }

            ServiceCommand.Interrupted -> {
                invalidateForeground()
                observerSession = null
            }
        }
    }

    private suspend fun evaluateCurrentForeground(
        scope: CoroutineScope,
        graph: PrototypeGraph,
        snapshot: StudySnapshot,
        monotonicMs: Long,
        unlocked: Boolean,
    ) {
        val repository = graph.repository
        val authorization = graph.gateway.refreshAuthorization() as? MonitorAuthorization.Native
        if (!AndroidMonitorRuntime.connected.value || authorization?.status != NativeAuthorizationStatus.CONNECTED) {
            invalidateForeground()
            return
        }
        val policy = snapshot.settings.nativePolicy
        val expectedContext = policy?.let {
            Triple(it.policyRevision, snapshot.budget.profile.name, snapshot.budget.generation)
        }
        if (foregroundContext != expectedContext) {
            invalidateForeground()
            return
        }
        val foregroundPkg = currentForegroundPackage
        if (policy == null || !policy.active || foregroundPkg.isNullOrBlank()) {
            tracker.reset()
            stopTicker()
            return
        }

        if (foregroundPkg !in policy.selectedApps) {
            tracker.reset()
            stopTicker()
            return
        }

        if (!unlocked) {
            invalidateForeground()
            return
        }

        val currentDecision = evaluateForegroundDecision(snapshot, foregroundPkg)
        if (currentDecision != AccessDecision.ALLOWED) {
            tracker.reset()
            stopTicker()
            triggerRestriction(scope, foregroundPkg, monotonicMs)
            return
        }

        val session = observerSession ?: repository.allocateObserverEpoch(monotonicMs).also {
            observerSession = it
        }

        val sampleContext = ObservedUsageContext(
            observerEpoch = session.context.observerEpoch,
            policyRevision = policy.policyRevision,
            profile = snapshot.budget.profile,
            budgetGeneration = snapshot.budget.generation,
            selectedPackages = policy.selectedApps,
            screenUnlocked = unlocked,
            accessDecision = currentDecision,
        )
        val interval = tracker.record(
            ForegroundSample(
                monotonicMs = monotonicMs,
                packageName = foregroundPkg,
                context = sampleContext,
            ),
        )

        if (interval != null) {
            val result = repository.consumeObservedInterval(interval, screenUnlocked = unlocked)
            when (result.status) {
                ObservedConsumptionStatus.APPLIED -> {
                    if (result.budget.remainingMs <= 0L) {
                        tracker.reset()
                        stopTicker()
                        triggerRestriction(scope, foregroundPkg, monotonicMs)
                        return
                    }
                }

                ObservedConsumptionStatus.REJECTED_EPOCH_MISMATCH,
                ObservedConsumptionStatus.REJECTED_SEQUENCE_GAP,
                ObservedConsumptionStatus.REJECTED_OVERLAP_OR_ROLLBACK -> {
                    observerSession = repository.allocateObserverEpoch(monotonicMs)
                    tracker.reset()
                }

                ObservedConsumptionStatus.REJECTED_ACCESS_DENIED,
                ObservedConsumptionStatus.REJECTED_CONTEXT_MISMATCH -> {
                    val refreshed = repository.refresh()
                    val refreshedPolicy = refreshed.settings.nativePolicy
                    if (refreshedPolicy != null &&
                        refreshedPolicy.active &&
                        foregroundPkg in refreshedPolicy.selectedApps &&
                        evaluateForegroundDecision(refreshed, foregroundPkg) != AccessDecision.ALLOWED
                    ) {
                        tracker.reset()
                        stopTicker()
                        triggerRestriction(scope, foregroundPkg, monotonicMs)
                        return
                    }
                }

                else -> Unit
            }
        }

        ensureTickerRunning(scope)
    }

    private fun evaluateForegroundDecision(snapshot: StudySnapshot, packageName: String): AccessDecision {
        val policy = snapshot.settings.nativePolicy ?: return AccessDecision.UNSELECTED
        val nowJava = localWallClockNow()
        val now = KotlinxLocalDateTime(
            year = nowJava.year,
            month = nowJava.monthValue,
            day = nowJava.dayOfMonth,
            hour = nowJava.hour,
            minute = nowJava.minute,
        )
        return AccessDecision.evaluate(
            active = policy.active,
            selected = packageName in policy.selectedApps,
            remainingMs = snapshot.budget.remainingMs,
            focus = policy.focusWindow,
            now = now,
        )
    }

    private fun ensureTickerRunning(scope: CoroutineScope) {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (true) {
                delay(tickIntervalMs)
                enqueue(ServiceCommand.Tick(monotonicMs = monotonicNowMs()))
            }
        }
    }

    private fun invalidateForeground() {
        tracker.reset()
        currentForegroundPackage = null
        foregroundContext = null
        lastNativeObservationMs = null
        pendingVerifyJob?.cancel()
        pendingVerifyJob = null
        stopTicker()
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun triggerRestriction(scope: CoroutineScope, packageName: String, monotonicMs: Long) {
        if (lastRestrictionLaunchAtMs != Long.MIN_VALUE &&
            monotonicMs - lastRestrictionLaunchAtMs < RESTRICTION_COOLDOWN_MS
        ) {
            return
        }
        lastRestrictionLaunchAtMs = monotonicMs

        val requestId = UUID.randomUUID().toString()
        AndroidMonitorRuntime.acknowledgeRestriction(null)
        val intent = Intent(this, RestrictionActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP,
            )
            putExtra(RestrictionActivity.EXTRA_ORIGIN_PACKAGE, packageName)
            putExtra(RestrictionActivity.EXTRA_REQUEST_ID, requestId)
        }

        mainHandler.post {
            val started = try {
                startActivity(intent)
                true
            } catch (_: RuntimeException) {
                false
            }
            if (!started) {
                performGlobalAction(GLOBAL_ACTION_HOME)
                showBlockedToastOnCurrentThread()
            }
        }

        pendingVerifyJob?.cancel()
        pendingVerifyJob = scope.launch {
            delay(verifyLaunchTimeoutMs)
            if (AndroidMonitorRuntime.acknowledgedRestrictionId != requestId) {
                applyHomeFallback()
            }
        }
    }

    private fun applyHomeFallback() {
        mainHandler.post {
            performGlobalAction(GLOBAL_ACTION_HOME)
            showBlockedToastOnCurrentThread()
        }
    }

    private fun showBlockedToastOnCurrentThread() {
        Toast.makeText(
            applicationContext,
            "Acesso bloqueado pelo Acclivitas. Abra o app para estudar e liberar minutos.",
            Toast.LENGTH_SHORT,
        ).show()
    }

    private fun refreshGatewayAuthorizationAsync() {
        val graph = resolveGraph() ?: return
        serviceScope?.launch {
            runCatching { graph.refreshAppsAndAuthorization() }
        }
    }

    private fun registerScreenReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiverRegistered = true
    }

    private fun unregisterScreenReceiver() {
        if (!receiverRegistered) return
        runCatching { unregisterReceiver(screenReceiver) }
        receiverRegistered = false
    }

    private fun queryEnabledImePackages(): Set<String> =
        getSystemService(InputMethodManager::class.java)
            ?.enabledInputMethodList
            ?.mapTo(mutableSetOf()) { it.packageName }
            ?: emptySet()

    private fun queryScreenUnlocked(): Boolean {
        val powerManager = getSystemService(PowerManager::class.java)
        val keyguardManager = getSystemService(KeyguardManager::class.java)
        val interactive = powerManager?.isInteractive ?: true
        val locked = keyguardManager?.isKeyguardLocked ?: false
        return interactive && !locked
    }

    private fun resolveGraph(): PrototypeGraph? =
        (application as? NativeAndroidApplication)?.takeIf { it.isGraphReady() }?.graph

    internal fun connectForTest() = onServiceConnected()

    internal fun interruptForTest() = onInterrupt()

    internal fun tickForTest() = enqueue(ServiceCommand.Tick(monotonicNowMs()))

    internal fun injectWindowChangedForTest(packageName: String) {
        onAccessibilityEvent(
            AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED).apply {
                this.packageName = packageName
            },
        )
    }

    companion object {
        internal const val MAX_SAMPLE_GAP_MS: Long = 2_500L
        internal const val DEFAULT_TICK_INTERVAL_MS: Long = 1_000L
        internal const val DEFAULT_VERIFY_TIMEOUT_MS: Long = 600L
        internal const val RESTRICTION_COOLDOWN_MS: Long = 1_500L

        internal var monotonicNowMs: () -> Long = { SystemClock.elapsedRealtime() }
        internal var localWallClockNow: () -> JavaLocalDateTime = { JavaLocalDateTime.now() }
        internal var tickIntervalMs: Long = DEFAULT_TICK_INTERVAL_MS
        internal var verifyLaunchTimeoutMs: Long = DEFAULT_VERIFY_TIMEOUT_MS
    }
}
