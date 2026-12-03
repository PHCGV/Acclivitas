package br.com.pausa.monitor

import android.accessibilityservice.AccessibilityService
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import br.com.pausa.PausaApplication
import br.com.pausa.RestrictionActivity
import java.time.Duration
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class MonitorFlowTest {
    private val app get() = RuntimeEnvironment.getApplication() as PausaApplication
    private lateinit var service: PausaAccessibilityService

    @Before fun setup() {
        waitFor { app.graph.repository.snapshot.value != null }
        action {
            app.graph.repository.clearData()
            app.graph.repository.acceptDisclosure()
            app.graph.repository.setSelectedPackages(setOf("test.social"))
            app.graph.repository.setActive(true)
            app.graph.repository.consume(60_000, "test.social", true)
        }
        MonitorRuntime.acknowledgedRestriction = null
        service = Robolectric.buildService(PausaAccessibilityService::class.java).create().get()
        PausaAccessibilityService::class.java.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
    }

    @After fun cleanup() {
        service.onDestroy()
        shadowOf(Looper.getMainLooper()).idle()
        app.graph.scope.cancel()
        app.graph.database.close()
    }

    private fun openSocial() {
        service.onAccessibilityEvent(AccessibilityEvent.obtain().apply {
            eventType = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            packageName = "test.social"; className = "test.social.MainActivity"
        })
    }

    @Test fun `exhausted app launches a normal private activity with exact origin`() {
        openSocial()
        waitFor { shadowOf(app).peekNextStartedActivity() != null }
        val launched = shadowOf(app).nextStartedActivity
        assertEquals(RestrictionActivity::class.java.name, launched.component!!.className)
        assertEquals("test.social", launched.getStringExtra(RestrictionActivity.EXTRA_ORIGIN))
        MonitorRuntime.acknowledgedRestriction = launched.getStringExtra(RestrictionActivity.EXTRA_REQUEST)
        waitFor { app.graph.repository.snapshot.value!!.events.any { it.message.contains("Abertura da tela") } }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1500))
        waitFor { app.graph.repository.snapshot.value!!.events.any { it.message.contains("confirmada em primeiro plano") } }
        assertFalse(shadowOf(service).globalActionsPerformed.contains(AccessibilityService.GLOBAL_ACTION_HOME))
        assertEquals(0L, app.graph.repository.snapshot.value!!.current.remainingMs)
        val info = app.packageManager.getActivityInfo(launched.component!!, 0)
        assertFalse(info.exported)
    }

    @Test fun `launch without resumed acknowledgement falls back to home and records why`() {
        openSocial()
        waitFor { shadowOf(app).peekNextStartedActivity() != null }
        waitFor { app.graph.repository.snapshot.value!!.events.any { it.message.contains("Abertura da tela") } }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1500))
        waitFor { app.graph.repository.snapshot.value!!.events.any { it.message.contains("Android impediu") } }
        assertTrue(shadowOf(service).globalActionsPerformed.contains(AccessibilityService.GLOBAL_ACTION_HOME))
    }

    @Test fun `focus launches restriction with positive quota and preserves it`() {
        action {
            val repo = app.graph.repository
            val attempt = repo.startQuiz()
            repo.bank.resolve(attempt.questionIds).forEach { repo.answer(attempt.id, it.id, it.answerIndex) }
            val time = java.time.LocalTime.now()
            val minute = time.hour * 60 + time.minute
            repo.setFocus(br.com.pausa.core.FocusWindow(true, (minute + 1435) % 1440, (minute + 5) % 1440))
        }
        openSocial()
        waitFor { shadowOf(app).peekNextStartedActivity() != null }
        assertEquals(30_000L, app.graph.repository.snapshot.value!!.current.remainingMs)
        waitFor { MonitorRuntime.state.value.blocked }
        assertFalse(MonitorRuntime.state.value.counting)
    }

    private fun action(block: suspend () -> Unit) {
        val error = AtomicReference<Throwable?>(null)
        val job = app.graph.scope.launch(Dispatchers.IO) { try { block() } catch (t: Throwable) { error.set(t) } }
        waitFor { job.isCompleted }
        error.get()?.let { throw AssertionError(it) }
    }

    private fun waitFor(condition: () -> Boolean) {
        val end = System.nanoTime() + 10_000_000_000
        while (!condition() && System.nanoTime() < end) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(5) }
        assertTrue("Operação Android não terminou", condition())
    }
}
