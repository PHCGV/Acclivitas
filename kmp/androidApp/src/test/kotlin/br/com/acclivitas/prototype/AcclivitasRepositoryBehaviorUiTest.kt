package br.com.acclivitas.prototype

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import br.com.acclivitas.prototype.shared.App
import br.com.acclivitas.prototype.shared.data.IdGenerator
import br.com.acclivitas.prototype.shared.data.PrototypeSampleCatalog
import br.com.acclivitas.prototype.shared.data.RoomStudyRepository
import br.com.acclivitas.prototype.shared.data.StartStudy
import br.com.acclivitas.prototype.shared.data.StudyClock
import br.com.acclivitas.prototype.shared.data.StudyRepository
import br.com.acclivitas.prototype.shared.data.StudySession
import br.com.acclivitas.prototype.shared.data.db.ACCLIVITAS_MIGRATIONS
import br.com.acclivitas.prototype.shared.data.db.AcclivitasDatabase
import br.com.pausa.core.AccessDecision
import br.com.pausa.core.FocusWindow
import br.com.pausa.core.Profile
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudySource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [34],
    qualifiers = "pt-rBR-w360dp-h800dp",
    application = TestApplication::class,
)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class AcclivitasRepositoryBehaviorUiTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private class SequentialIds : IdGenerator {
        private var count = 0
        override fun nextId(): String {
            count += 1
            return "beh-$count"
        }
    }

    private class FaultySaveDraftRepository(
        private val delegate: RoomStudyRepository,
    ) : StudyRepository by delegate {
        var failSaveDraft: Boolean = true

        override suspend fun saveDraft(
            sessionId: String,
            itemId: String,
            answer: StudyAnswer?,
        ): StudySession {
            if (failSaveDraft) {
                throw IllegalStateException("Falha simulada ao salvar rascunho")
            }
            return delegate.saveDraft(sessionId, itemId, answer)
        }
    }

    private var openDb: AcclivitasDatabase? = null
    private var openDbFile: File? = null
    private var ioScope: CoroutineScope? = null

    @After
    fun tearDown() {
        ioScope?.cancel()
        openDb?.close()
        openDbFile?.delete()
        val app = ApplicationProvider.getApplicationContext<TestApplication>()
        app.graph.close()
        app.testDbFile.delete()
    }

    private fun openIsolatedRepository(
        clock: StudyClock = MutableTestStudyClock(),
    ): RoomStudyRepository {
        val app = ApplicationProvider.getApplicationContext<TestApplication>()
        val dbFile = File(app.filesDir, "behavior-${UUID.randomUUID()}.db")
        val db = Room.databaseBuilder<AcclivitasDatabase>(
            context = app,
            name = dbFile.absolutePath,
        )
            .setDriver(AndroidSQLiteDriver())
            .addMigrations(*ACCLIVITAS_MIGRATIONS)
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        openDb = db
        openDbFile = dbFile
        ioScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        return RoomStudyRepository(db, clock = clock, ids = SequentialIds())
    }

    @Test
    fun `normal day rollover exits expired study screen to home shows notice and preserves history`() {
        val clock = MutableTestStudyClock(
            nowMs = 1_795_773_600_000L,
            currentLocalNow = LocalDateTime.parse("2026-11-27T10:00:00"),
        )
        val repo = openIsolatedRepository(clock)
        runIo {
            repo.initialize()
            repo.changeProfile(Profile.NORMAL)
        }

        compose.setContent {
            App(repository = repo)
        }

        compose.onNodeWithText("30:00").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
        waitFor { repo.state.value?.activeSession != null }

        compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()
        compose.onNodeWithText("Good morning").performScrollTo().performClick()
        compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.answers.size == 1 }
        compose.onNodeWithText("Próxima questão").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.feedbackAcknowledgedCount == 1 }

        // Advance day and refresh repository
        clock.advanceDays(1)
        runIo { repo.refresh() }

        waitFor { repo.state.value!!.activeSession == null }
        compose.onNodeWithText("Esta sessão expirou após a virada de período.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Tempo para redes").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Conferir resposta").assertDoesNotExist()
        assertNull(repo.state.value!!.activeSession)
        assertEquals(1, repo.state.value!!.sessions.size)
    }

    @Test
    fun `saveDraft failure keeps input and error visible and allows retry exit without extra answer or grant`() {
        val realRepo = openIsolatedRepository()
        runIo { realRepo.initialize() }
        val faultyRepo = FaultySaveDraftRepository(realRepo)

        compose.setContent {
            App(repository = faultyRepo)
        }

        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
        waitFor { realRepo.state.value?.activeSession != null }

        compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()
        compose.onNodeWithText("Good morning").performScrollTo().performClick()
        compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
        waitFor { realRepo.state.value!!.activeSession!!.answers.size == 1 }
        compose.onNodeWithText("Próxima questão").performScrollTo().performClick()
        waitFor { realRepo.state.value!!.activeSession!!.feedbackAcknowledgedCount == 1 }

        compose.onNodeWithText("Sua resposta").performScrollTo().performTextInput("I am fine")

        // Attempting exit while saveDraft fails must keep user on activity with text & error visible
        compose.onNodeWithContentDescription("Opções da lição").performClick()
        compose.onNodeWithText("Sair da lição").performClick()

        waitFor {
            compose.onAllNodesWithText("Falha simulada ao salvar rascunho").fetchSemanticsNodes().isNotEmpty() &&
                compose.onAllNodesWithText("Tentar novamente").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Falha simulada ao salvar rascunho").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("I am fine").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Tempo para redes").assertDoesNotExist()
        assertEquals(1, realRepo.state.value!!.activeSession!!.answers.size)
        assertEquals(0, realRepo.state.value!!.budget.rewardCount)

        // Restore persistence, retry, then exit and reopen with draft intact
        faultyRepo.failSaveDraft = false
        compose.onNodeWithText("Tentar novamente").performScrollTo().performClick()
        waitFor { realRepo.state.value!!.activeSession?.currentDraft?.answer == StudyAnswer.Text("I am fine") }

        compose.onNodeWithContentDescription("Opções da lição").performClick()
        compose.onNodeWithText("Sair da lição").performClick()
        waitFor { compose.onAllNodesWithText("Tempo para redes").fetchSemanticsNodes().isNotEmpty() }

        compose.onNodeWithText("Tempo para redes").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("I am fine").performScrollTo().assertIsDisplayed()
        assertEquals(1, realRepo.state.value!!.activeSession!!.answers.size)
        assertEquals(0, realRepo.state.value!!.budget.rewardCount)
        assertTrue(realRepo.state.value!!.bonusGrants.isEmpty())
    }

    @Test
    fun `day rollover in balance management avoids false negative debit and reports updated access decision`() {
        val clock = MutableTestStudyClock(
            nowMs = 1_795_773_600_000L,
            currentLocalNow = LocalDateTime.parse("2026-11-27T10:00:00"),
        )
        val repo = openIsolatedRepository(clock)
        runIo {
            repo.initialize()
            repo.changeProfile(Profile.NORMAL)
            repo.setSimulatedPolicy(
                active = true,
                selectedApps = setOf("com.example.social"),
                // Focus 07:30-08:30 is inactive at 10:00 on day 1, then active at 08:00 on day 2
                focusWindow = FocusWindow.create(enabled = true, startMinute = 7 * 60 + 30, endMinute = 8 * 60 + 30),
            )
            val session = repo.startStudy(
                StartStudy(
                    source = StudySource.Lesson(PrototypeSampleCatalog.DEFAULT_LESSON_ID),
                    countForBalance = true,
                ),
            )
            val answers = listOf(
                StudyAnswer.Choice(1),
                StudyAnswer.Text("I'm fine, thank you!"),
                StudyAnswer.Text("meet"),
                StudyAnswer.Choice(1),
                StudyAnswer.Text("How are you?"),
            )
            session.items.zip(answers).forEach { (item, ans) ->
                repo.submitAnswer(session.id, item.id, ans)
                repo.acknowledgeFeedback(session.id, item.id)
            }
        }

        compose.setContent {
            App(repository = repo)
        }

        compose.onNodeWithText("35:00").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Gerenciar redes").performScrollTo().performClick()
        compose.onNodeWithText("35:00").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Controle simulado ativo").performScrollTo().assertIsDisplayed()

        // Navigate into Diagnóstico before advancing day
        compose.onNodeWithText("Diagnóstico").performScrollTo().performClick()

        // Roll over to next day at 08:00 (inside focus window) WITHOUT calling repo.refresh()
        clock.nowMs += 22L * 3_600_000L
        clock.currentLocalNow = LocalDateTime.parse("2026-11-28T08:00:00")

        compose.onNodeWithText("Simular uso de 15s na rede").performScrollTo().performClick()
        waitFor { repo.state.value!!.budget.period == "2026-11-28" }

        assertEquals(1_800_000L, repo.state.value!!.budget.remainingMs)
        assertEquals(0, repo.state.value!!.budget.rewardCount)
        assertEquals(AccessDecision.FOCUS, repo.state.value!!.accessDecision)

        compose.onNodeWithText("30:00").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Período renovado (Horário de foco ativo (simulado)). Nenhum tempo descontado.")
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("-05:00", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Uso simulado registrado", substring = true).assertDoesNotExist()
    }

    private fun runIo(block: suspend () -> Unit) {
        val error = AtomicReference<Throwable?>(null)
        val job = ioScope!!.launch(Dispatchers.IO) {
            try {
                block()
            } catch (t: Throwable) {
                error.set(t)
            }
        }
        waitFor { job.isCompleted }
        error.get()?.let { throw AssertionError("Background action failed", it) }
    }

    private fun waitFor(condition: () -> Boolean) {
        compose.waitUntil(10_000) {
            shadowOf(Looper.getMainLooper()).idle()
            condition()
        }
    }
}
