package br.com.acclivitas.prototype

import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.acclivitas.prototype.shared.data.*
import br.com.acclivitas.prototype.shared.media.*
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyAnswer
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode

class FakeFinalSpeechGateway : SpeechGateway {
        var transcript = ""
        override suspend fun availability(locale: String) = VoiceSupport(VoiceAvailability.AVAILABLE)
        override suspend fun recognize(locale: String) = RecognitionResult.FinalTranscript(transcript, locale)
        override fun cancel() {}
}

class VoiceTestApplication : TestApplication() {
    val speech = FakeFinalSpeechGateway()
    override fun createCatalog() = br.com.acclivitas.prototype.shared.data.PackagedCurriculumCatalog()
    override fun createSpeechGateway(): SpeechGateway = speech
    override fun createTtsGateway(): TtsGateway = object : TtsGateway {
        override suspend fun availability(locale: String) = VoiceSupport(VoiceAvailability.AVAILABLE)
        override suspend fun speak(text: String, locale: String) = PlaybackResult.Completed
        override fun stop() {}
    }
}

/** Fake native ports test UI contracts only; this is not a speech recognition/device result. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "pt-rBR-w390dp-h844dp", application = VoiceTestApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class VoiceJourneyUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val app get() = compose.activity.application as VoiceTestApplication

    private fun <T> io(block: suspend () -> T): T {
        val future = CompletableFuture<T>()
        CoroutineScope(Dispatchers.IO).launch { try { future.complete(block()) } catch (error: Throwable) { future.completeExceptionally(error) } }
        return future.get(15, TimeUnit.SECONDS)
    }
    private fun waitFor(condition: () -> Boolean) {
        compose.waitUntil(15_000) { shadowOf(Looper.getMainLooper()).idle(); condition() }
        compose.waitForIdle()
    }
    @Before fun ready() { waitFor { app.graph.repository.state.value != null }; assertNull(app.graph.startupError.value) }
    @After fun close() { app.graph.close(); app.testDbFile.delete() }

    @Test fun finalTranscriptRequiresConfirmationAndIsStoredAsSpokenOnce() {
        val repo = app.graph.repository
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession?.preparation?.mobileLesson != null }
        val session = repo.state.value!!.activeSession!!
        assertEquals(ExerciseKind.SPEAK, session.items.last().kind)
        io {
            fun current() = requireNotNull(repo.state.value!!.activeSession)
            suspend fun reachQuestion() {
                while (current().preparation!!.mobileLesson!!.phase != MobileLessonPhase.QUESTION) {
                    val progress = current().preparation!!.mobileLesson!!
                    val command = if (progress.phase == MobileLessonPhase.CARDS && !progress.revealed)
                        MobileLessonCommand.REVEAL else MobileLessonCommand.NEXT
                    repo.advanceMobileLesson(session.id, progress.revision, command)
                }
            }
            for (item in session.items.dropLast(1)) {
                reachQuestion()
                val answer = if (item.kind in listOf(ExerciseKind.CHOICE, ExerciseKind.LISTEN)) StudyAnswer.Choice(item.correctIndex)
                    else StudyAnswer.Text(item.accepted.first())
                repo.submitAnswer(session.id, item.id, answer)
                val feedback = current().preparation!!.mobileLesson!!
                repo.advanceMobileLesson(session.id, feedback.revision, MobileLessonCommand.NEXT)
            }
            reachQuestion()
        }
        waitFor { compose.onAllNodes(hasText("Gravar no aparelho")).fetchSemanticsNodes().isNotEmpty() }
        app.speech.transcript = session.items.last().accepted.first()
        compose.onNodeWithText("Gravar no aparelho").performScrollTo().performClick()
        waitFor { compose.onAllNodes(hasText("Foi entendido:", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(4, repo.state.value!!.activeSession!!.answers.size)
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())
        captureNativeScreenshot(compose.activity, "voice-confirmation-fake-port-390")
        val confirm = compose.onNodeWithText("Conferir")
        if (!confirm.isDisplayed()) confirm.performScrollTo()
        confirm.performClick()
        waitFor { repo.state.value!!.activeSession!!.answers.size == 5 }
        assertTrue(repo.state.value!!.activeSession!!.answers.last().answer is StudyAnswer.Spoken)
        assertFalse(repo.state.value!!.activeSession!!.isResultReady)
        assertEquals(1, repo.state.value!!.bonusGrants.size)
        assertEquals(90_000L, repo.state.value!!.budget.remainingMs)
    }
}
