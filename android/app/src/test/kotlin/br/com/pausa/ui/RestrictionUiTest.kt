package br.com.pausa.ui

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import br.com.pausa.PausaApplication
import br.com.pausa.RestrictionActivity
import br.com.pausa.monitor.MonitorRuntime
import br.com.pausa.monitor.MonitorStatus
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "pt-rBR-w411dp-h891dp")
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class RestrictionUiTest {
    @get:Rule val compose = createAndroidComposeRule<RestrictionActivity>()
    private lateinit var graph: br.com.pausa.AppGraph
    private val repo get() = graph.repository
    private val model get() = ViewModelProvider(compose.activity)[PausaViewModel::class.java]

    @Before fun reset() {
        graph = (compose.activity.application as PausaApplication).graph
        waitFor { repo.snapshot.value != null }
        action {
            repo.clearData(); repo.setEnglishCourse(br.com.pausa.core.StudyCourse.ENGLISH_LEGACY.id); repo.acceptDisclosure()
            repo.setSelectedPackages(setOf("example.social")); repo.setActive(true)
            repo.consume(60_000, "example.social", true)
        }
        while (shadowOf(compose.activity).nextStartedActivity != null) { /* Clear startup intents. */ }
    }

    @After fun close() {
        MonitorRuntime.mutableState.value = MonitorStatus()
        graph.scope.cancel(); graph.database.close()
    }

    private fun showRestriction() {
        compose.runOnIdle {
            br.com.pausa.MainActivity::class.java.getDeclaredMethod("onNewIntent", Intent::class.java)
                .apply { isAccessible = true }.invoke(compose.activity, Intent(compose.activity.intent)
                .putExtra(RestrictionActivity.EXTRA_ORIGIN, "example.social")
                .putExtra(RestrictionActivity.EXTRA_REQUEST, "test-request"))
        }
        compose.onNodeWithText("Seu tempo\nacabou.").assertIsDisplayed()
        compose.runOnIdle {captureNative(compose.activity,"restricao")}
    }

    private fun completeQuiz() {
        showRestriction()
        compose.onNodeWithText("Fazer uma lição  ↗").performScrollTo().performClick()
        compose.onNodeWithText("Como quer estudar agora?").assertDoesNotExist()
        waitFor { repo.snapshot.value!!.attempts.isNotEmpty() }
        val attempt = repo.snapshot.value!!.attempts.first()
        repo.bank.resolve(attempt.questionIds).forEachIndexed { index, q ->
            compose.onNodeWithText(q.options[q.answerIndex], substring = false).performScrollTo().performClick()
            compose.onNodeWithText("Conferir resposta").performClick()
            waitFor { repo.snapshot.value!!.attempts.first().answers.size == index + 1 }
            compose.onNodeWithText("Você acertou!").performScrollTo().assertIsDisplayed()
            if (index < 4) compose.onNodeWithText("Próxima questão").performClick()
        }
        assertNull(shadowOf(compose.activity).peekNextStartedActivity())
        compose.runOnIdle {
            model.permissionEnabled.value = true
            MonitorRuntime.mutableState.value = MonitorStatus(connected = true)
        }
        compose.onNodeWithText("Concluir", substring = false).performClick()
        waitFor { repo.snapshot.value!!.attempts.first().returnHandled }
        waitFor { !model.busy.value }
    }

    @Test fun `last explanation precedes automatic return and reopening result never returns again`() {
        val component = ComponentName("example.social", "example.social.MainActivity")
        val pm = shadowOf(compose.activity.packageManager)
        pm.addActivityIfNotPresent(component)
        pm.addIntentFilterForActivity(component, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        completeQuiz()
        val launched = shadowOf(compose.activity).nextStartedActivity
        assertNotNull(launched)
        assertEquals(component, launched.component)
        compose.onNodeWithText("5 de 5").assertIsDisplayed()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("5 de 5").performScrollTo().assertIsDisplayed()
        assertNull(shadowOf(compose.activity).peekNextStartedActivity())
        compose.onNodeWithText("Voltar ao meu saldo").performScrollTo().performClick()
        compose.onNodeWithText("Idiomas", substring = false).performClick()
        compose.onNodeWithText("Revisar explicações", substring = true).performScrollTo().performClick()
        compose.onNodeWithText("5 de 5").assertIsDisplayed()
        assertNull(shadowOf(compose.activity).peekNextStartedActivity())
        assertEquals(1, repo.snapshot.value!!.current.rewardCount)
    }

    @Test fun `removed originating app leaves result and records unavailable return`() {
        completeQuiz()
        compose.onNodeWithText("5 de 5").assertIsDisplayed()
        assertNull(shadowOf(compose.activity).peekNextStartedActivity())
        assertTrue(repo.snapshot.value!!.events.any { it.message.contains("Retorno indisponível") })
        assertTrue(repo.snapshot.value!!.attempts.first().returnMessage!!.contains("origem"))
        compose.onNodeWithText("O aplicativo de origem foi removido ou não pode ser aberto. O resultado continua disponível.").performScrollTo().assertIsDisplayed()
        assertEquals(30_000L, repo.snapshot.value!!.current.remainingMs)
    }

    private fun action(block: suspend () -> Unit) {
        val error = AtomicReference<Throwable?>(null)
        val job = graph.scope.launch(Dispatchers.IO) { try { block() } catch (t: Throwable) { error.set(t) } }
        waitFor { job.isCompleted }
        error.get()?.let { throw AssertionError(it) }
    }
    private fun waitFor(condition: () -> Boolean) {
        compose.waitUntil(10_000) { shadowOf(Looper.getMainLooper()).idle(); condition() }
    }
}
