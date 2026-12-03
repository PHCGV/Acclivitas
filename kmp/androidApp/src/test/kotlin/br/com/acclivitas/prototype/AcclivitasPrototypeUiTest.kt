package br.com.acclivitas.prototype

import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import br.com.acclivitas.prototype.shared.data.PrototypeSampleCatalog
import br.com.pausa.core.Profile
import br.com.pausa.core.StudyAnswer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [34],
    qualifiers = "pt-rBR-w360dp-h800dp",
    application = TestApplication::class,
)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class AcclivitasPrototypeUiTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app: TestApplication
        get() = compose.activity.application as TestApplication

    @Before
    fun awaitGraphReady() {
        waitFor {
            app.graph.repository.state.value != null || app.graph.startupError.value != null
        }
        check(app.graph.startupError.value == null) { app.graph.startupError.value!! }
    }

    @After
    fun closeApplicationResources() {
        app.graph.close()
        app.testDbFile.delete()
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun `complete five item lesson shows feedback grants single bonus claims simulated return and saves screenshots`() {
        val repo = app.graph.repository
        compose.onNodeWithText("Acclivitas").assertIsDisplayed()
        compose.onNodeWithText("01:00").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "home-claro") }

        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Como quer estudar?").assertIsDisplayed()
        compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
        waitFor { repo.state.value?.activeSession != null }

        compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()

        val sampleInputs = listOf(
            "Good morning" to false,
            "I'm fine, thank you!" to true,
            "meet" to true,
            "Hi" to false,
            "How are you?" to true,
        )

        sampleInputs.forEachIndexed { index, (input, isText) ->
            compose.onNodeWithText("Conferir resposta").performScrollTo().assertIsNotEnabled()
            if (isText) {
                compose.onNodeWithText("Sua resposta").performScrollTo().performTextInput(input)
            } else {
                compose.onNodeWithText(input).performScrollTo().performClick()
            }
            compose.onNodeWithText("Conferir resposta").performScrollTo().assertIsEnabled().performClick()
            waitFor { repo.state.value!!.activeSession!!.answers.size == index + 1 }

            compose.onNodeWithText("Correto").performScrollTo().assertIsDisplayed()
            if (index == 0) {
                compose.runOnIdle { captureNativeScreenshot(compose.activity, "feedback-claro") }
            }

            val nextLabel = if (index == sampleInputs.lastIndex) "Ver resultado" else "Próxima questão"
            compose.onNodeWithText(nextLabel).performScrollTo().performClick()
            waitFor { repo.state.value!!.activeSession!!.feedbackAcknowledgedCount == index + 1 }
        }

        compose.onNodeWithText("5/5").assertIsDisplayed()
        compose.onNodeWithText("+30 s para redes").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Concluir").assertDoesNotExist()
        assertEquals(90_000L, repo.state.value!!.budget.remainingMs)
        assertEquals(1, repo.state.value!!.budget.rewardCount)
        assertEquals(1, repo.state.value!!.bonusGrants.size)

        compose.runOnIdle { captureNativeScreenshot(compose.activity, "resultado-claro") }

        compose.onNodeWithText("Ver respostas").performScrollTo().performClick()
        compose.onNodeWithText("Respostas e explicações").assertIsDisplayed()
        compose.onNodeWithText("Sua resposta: Good morning").performScrollTo().assertIsDisplayed()

        // Android Back on ReviewAnswers returns to Result before exiting to Hoje
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("5/5").assertIsDisplayed()
        compose.onNodeWithText("Respostas e explicações").assertDoesNotExist()

        compose.onNodeWithText("Voltar para Hoje").performScrollTo().performClick()
        compose.onNodeWithText("01:30").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `simulated paused origin claims single return outcome without launching real app`() {
        val repo = app.graph.repository
        compose.onNodeWithText("Gerenciar redes").performScrollTo().performClick()
        compose.onNodeWithText("Aplicativos").performScrollTo().performClick()
        compose.onNodeWithText("com.example.social").performScrollTo().performClick()
        waitFor { "com.example.social" in repo.state.value!!.settings.simulatedPolicy.selectedApps }
        compose.waitForIdle()
        compose.onNodeWithText("Ativar controle simulado").performScrollTo().assertIsEnabled().performClick()
        waitFor { repo.state.value!!.settings.simulatedPolicy.active }
        compose.onNodeWithContentDescription("Voltar").performClick()

        compose.onNodeWithText("Diagnóstico").performScrollTo().performClick()
        compose.onNodeWithText("Simular estudo a partir de pausa (com.example.social)")
            .performScrollTo()
            .performClick()

        compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
        waitFor { repo.state.value?.activeSession != null }
        compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()

        val answers = listOf(
            "Good morning" to false,
            "I'm fine, thank you!" to true,
            "meet" to true,
            "Hi" to false,
            "How are you?" to true,
        )
        answers.forEachIndexed { index, (input, isText) ->
            if (isText) {
                compose.onNodeWithText("Sua resposta").performScrollTo().performTextInput(input)
            } else {
                compose.onNodeWithText(input).performScrollTo().performClick()
            }
            compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
            waitFor { repo.state.value!!.activeSession!!.answers.size == index + 1 }
            val nextLabel = if (index == answers.lastIndex) "Ver resultado" else "Próxima questão"
            compose.onNodeWithText(nextLabel).performScrollTo().performClick()
            waitFor { repo.state.value!!.activeSession!!.feedbackAcknowledgedCount == index + 1 }
        }

        compose.onNodeWithText("5/5").assertIsDisplayed()
        compose.onNodeWithText("Monitor: SIMULATED").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Concluir").performScrollTo().performClick()
        waitUntilText("Concluído (simulado)")
        compose.onNodeWithText("Concluído (simulado)").performScrollTo().assertIsDisplayed()
        assertNull(shadowOf(compose.activity).nextStartedActivity)
        assertEquals(1, repo.state.value!!.bonusGrants.size)
    }

    @Test
    fun `free study completes five items without granting time or bonus`() {
        val repo = app.graph.repository
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Só estudar").performScrollTo().performClick()
        waitFor { repo.state.value?.activeSession != null }
        assertFalse(repo.state.value!!.activeSession!!.countForBalance)

        compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()

        val answers = listOf(
            "Good morning" to false,
            "I'm fine, thank you!" to true,
            "meet" to true,
            "Hi" to false,
            "How are you?" to true,
        )
        answers.forEachIndexed { index, (input, isText) ->
            if (isText) {
                compose.onNodeWithText("Sua resposta").performScrollTo().performTextInput(input)
            } else {
                compose.onNodeWithText(input).performScrollTo().performClick()
            }
            compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
            waitFor { repo.state.value!!.activeSession!!.answers.size == index + 1 }
            val nextLabel = if (index == answers.lastIndex) "Ver resultado" else "Próxima questão"
            compose.onNodeWithText(nextLabel).performScrollTo().performClick()
            waitFor { repo.state.value!!.activeSession!!.feedbackAcknowledgedCount == index + 1 }
        }

        compose.onNodeWithText("5/5").assertIsDisplayed()
        compose.onNodeWithText("Nenhum tempo concedido").performScrollTo().assertIsDisplayed()
        assertEquals(60_000L, repo.state.value!!.budget.remainingMs)
        assertEquals(0, repo.state.value!!.budget.rewardCount)
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())
    }

    @Test
    fun `help dialog preserves input exit saves draft and resume skips bonus choice`() {
        val repo = app.graph.repository
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
        waitFor { repo.state.value?.activeSession != null }
        val startedSessionId = repo.state.value!!.activeSession!!.id

        compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()
        compose.onNodeWithText("Good morning").performScrollTo().performClick()
        compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.answers.size == 1 }
        compose.onNodeWithText("Próxima questão").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.feedbackAcknowledgedCount == 1 }

        // Enter partial text on item 1
        compose.onNodeWithText("Sua resposta").performScrollTo().performTextInput("I am fine")

        // Open options -> Help in Portuguese -> close; input must stay intact
        compose.onNodeWithContentDescription("Opções da lição").performClick()
        compose.onNodeWithText("Ajuda em português").performClick()
        compose.onNodeWithText("Voltar à atividade").performClick()
        compose.onNodeWithText("I am fine").assertIsDisplayed()

        // Exit lesson -> flushes draft and returns to Hoje
        compose.onNodeWithContentDescription("Opções da lição").performClick()
        compose.onNodeWithText("Sair da lição").performClick()
        waitFor { repo.state.value!!.activeSession?.currentDraft?.answer == StudyAnswer.Text("I am fine") }
        waitUntilText("01:00")

        compose.onNodeWithText("01:00").performScrollTo().assertIsDisplayed()
        // Resume from Hoje -> goes straight to activity with draft restored and no bonus choice prompt
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Como quer estudar?").assertDoesNotExist()
        compose.onNodeWithText("I am fine").performScrollTo().assertIsDisplayed()
        assertEquals(startedSessionId, repo.state.value!!.activeSession!!.id)
    }

    @Test
    fun `recreating activity preserves unacknowledged last feedback without skipping to result or double granting`() {
        val repo = app.graph.repository
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
        waitFor { repo.state.value?.activeSession != null }
        compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()

        val answers = listOf(
            "Good morning" to false,
            "I'm fine, thank you!" to true,
            "meet" to true,
            "Hi" to false,
            "How are you?" to true,
        )
        answers.forEachIndexed { index, (input, isText) ->
            if (isText) {
                compose.onNodeWithText("Sua resposta").performScrollTo().performTextInput(input)
            } else {
                compose.onNodeWithText(input).performScrollTo().performClick()
            }
            compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
            waitFor { repo.state.value!!.activeSession!!.answers.size == index + 1 }
            if (index < answers.lastIndex) {
                compose.onNodeWithText("Próxima questão").performScrollTo().performClick()
                waitFor { repo.state.value!!.activeSession!!.feedbackAcknowledgedCount == index + 1 }
            }
        }

        // At 5th item feedback, before tapping "Ver resultado"
        assertTrue(repo.state.value!!.activeSession!!.awaitingFinalFeedbackAck)
        assertEquals(1, repo.state.value!!.budget.rewardCount)
        assertEquals(90_000L, repo.state.value!!.budget.remainingMs)

        // Recreate Activity (simulates rotation / process-bound Activity restart on the same app repo)
        compose.activityRule.scenario.recreate()
        assertSame(repo, app.graph.repository)

        compose.onNodeWithText("Ver resultado").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("5/5").assertDoesNotExist()

        // Exit to Hoje and resume -> must still land on last feedback before result
        compose.onNodeWithContentDescription("Opções da lição").performClick()
        compose.onNodeWithText("Sair da lição").performClick()
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Ver resultado").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("5/5").assertDoesNotExist()

        compose.onNodeWithText("Ver resultado").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.isResultReady }
        compose.onNodeWithText("5/5").assertIsDisplayed()
        assertEquals(1, repo.state.value!!.budget.rewardCount)
        assertEquals(90_000L, repo.state.value!!.budget.remainingMs)
        assertEquals(1, repo.state.value!!.bonusGrants.size)
        assertNotNull(PrototypeSampleCatalog.findEntry(br.com.pausa.core.StudySource.Lesson(PrototypeSampleCatalog.DEFAULT_LESSON_ID)))
    }

    @Test
    fun `balance management switches time modes toggles simulation and consumes simulated time`() {
        val repo = app.graph.repository
        compose.onNodeWithText("Gerenciar redes").performScrollTo().performClick()
        compose.onNodeWithText("Saldo de redes").assertIsDisplayed()
        compose.onNodeWithText("Configurar acesso (simulado)").performScrollTo().assertIsDisplayed()

        compose.onNodeWithText("Normal").performScrollTo().performClick()
        waitFor { repo.state.value!!.budget.profile == Profile.NORMAL }
        compose.onNodeWithText("30:00").performScrollTo().assertIsDisplayed()

        compose.onNodeWithText("Aplicativos").performScrollTo().performClick()
        compose.onNodeWithText("com.example.social").performScrollTo().performClick()
        waitFor { "com.example.social" in repo.state.value!!.settings.simulatedPolicy.selectedApps }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Voltar").performClick()

        // Selected apps + inactive policy -> primary CTA must advertise immediate activation
        compose.onNodeWithText("Ativar controle (simulado)").performScrollTo().assertIsEnabled().performClick()
        waitFor { repo.state.value!!.settings.simulatedPolicy.active }
        compose.onNodeWithText("Pausar controle (simulado)").performScrollTo().assertIsDisplayed()
        assertNull(shadowOf(compose.activity).nextStartedActivity)

        compose.onNodeWithText("Diagnóstico").performScrollTo().performClick()
        compose.onNodeWithText("Controle simulado (SIMULATED)").assertIsDisplayed()
        compose.onNodeWithText("Simular uso de 15s na rede").performScrollTo().performClick()
        waitFor { repo.state.value!!.budget.remainingMs == 1_785_000L }
        compose.onNodeWithText("29:45").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `android back immediately after typing flushes draft to hoje without closing activity or granting`() {
        val repo = app.graph.repository
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
        waitFor { repo.state.value?.activeSession != null }

        compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()
        compose.onNodeWithText("Good morning").performScrollTo().performClick()
        compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.answers.size == 1 }
        compose.onNodeWithText("Próxima questão").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.feedbackAcknowledgedCount == 1 }

        compose.onNodeWithText("Sua resposta").performScrollTo().performTextInput("I am fine")
        var hadCallback = false
        compose.runOnIdle {
            hadCallback = compose.activity.onBackPressedDispatcher.hasEnabledCallbacks()
            compose.activity.onBackPressedDispatcher.onBackPressed()
        }

        assertTrue("Expected enabled BackHandler callback before onBackPressed", hadCallback)
        assertFalse("Activity should not finish on Back during study", compose.activity.isFinishing)
        compose.waitForIdle()
        waitFor { repo.state.value!!.activeSession?.currentDraft?.answer == StudyAnswer.Text("I am fine") }
        waitUntilText("01:00")
        assertFalse(compose.activity.isFinishing)
        compose.onNodeWithText("01:00").performScrollTo().assertIsDisplayed()
        assertEquals(0, repo.state.value!!.budget.rewardCount)
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())

        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("I am fine").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `day rollover expires active normal session returns to hoje with notice and preserves history`() {
        val repo = app.graph.repository
        compose.onNodeWithText("Gerenciar redes").performScrollTo().performClick()
        compose.onNodeWithText("Normal").performScrollTo().performClick()
        waitFor { repo.state.value!!.budget.profile == Profile.NORMAL }
        compose.onNodeWithContentDescription("Voltar").performClick()

        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
        waitFor { repo.state.value?.activeSession != null }
        val expiredSessionId = repo.state.value!!.activeSession!!.id

        compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()
        compose.onNodeWithText("Good morning").performScrollTo().performClick()
        compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.answers.size == 1 }

        app.testClock.advanceDays(1)
        app.graph.refreshInBackground()
        waitFor { repo.state.value!!.budget.period == "2026-11-28" }

        compose.onNodeWithText("Esta sessão expirou após a virada de período.")
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Continuar lição").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Conferir resposta").assertDoesNotExist()
        assertTrue(repo.state.value!!.sessions.any { it.id == expiredSessionId })
        assertNull(repo.state.value!!.activeSession)
    }

    @Test
    fun `day rollover while typing on normal exits to hoje with notice on back without refresh`() {
        verifyDayRolloverWithPendingDraftExitsToHome(useSystemBack = true)
    }

    @Test
    fun `day rollover while typing on normal exits to hoje with notice on menu exit without refresh`() {
        verifyDayRolloverWithPendingDraftExitsToHome(useSystemBack = false)
    }

    private fun verifyDayRolloverWithPendingDraftExitsToHome(useSystemBack: Boolean) {
        val repo = app.graph.repository
        compose.onNodeWithText("Gerenciar redes").performScrollTo().performClick()
        compose.onNodeWithText("Normal").performScrollTo().performClick()
        waitFor { repo.state.value!!.budget.profile == Profile.NORMAL }
        compose.onNodeWithContentDescription("Voltar").performClick()

        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
        waitFor { repo.state.value?.activeSession != null }
        val expiredSessionId = repo.state.value!!.activeSession!!.id

        compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()
        compose.onNodeWithText("Good morning").performScrollTo().performClick()
        compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.answers.size == 1 }
        compose.onNodeWithText("Próxima questão").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.feedbackAcknowledgedCount == 1 }

        compose.onNodeWithText("Sua resposta").performScrollTo().performTextInput("I am fine")

        // Advance day WITHOUT calling refreshInBackground() or repo.refresh()
        app.testClock.advanceDays(1)

        if (useSystemBack) {
            compose.runOnIdle {
                compose.activity.onBackPressedDispatcher.onBackPressed()
            }
        } else {
            compose.onNodeWithContentDescription("Opções da lição").performClick()
            compose.onNodeWithText("Sair da lição").performClick()
        }

        assertFalse("Activity should not finish on Back during expired study exit", compose.activity.isFinishing)
        waitUntilText("Continuar lição")
        compose.onNodeWithText("Esta sessão expirou após a virada de período.")
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Continuar lição").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Conferir resposta").assertDoesNotExist()

        val snapshot = repo.state.value!!
        assertEquals("2026-11-28", snapshot.budget.period)
        assertNull(snapshot.activeSession)
        assertEquals(0, snapshot.budget.rewardCount)
        assertTrue(snapshot.bonusGrants.isEmpty())
        val historical = snapshot.sessions.single { it.id == expiredSessionId }
        assertEquals(1, historical.answers.size)
        assertNull(historical.completedAtMs)
    }

    @Test
    fun `draft save failure keeps field and screen with error then retry and exit restores draft without extra answer or grant`() {
        val repo = app.graph.repository
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
        waitFor { repo.state.value?.activeSession != null }

        compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()
        compose.onNodeWithText("Good morning").performScrollTo().performClick()
        compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.answers.size == 1 }
        compose.onNodeWithText("Próxima questão").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.feedbackAcknowledgedCount == 1 }

        app.faultRepo.saveDraftFailure = "Falha simulada ao gravar rascunho."
        compose.onNodeWithText("Sua resposta").performScrollTo().performTextInput("I am doing well")

        compose.onNodeWithContentDescription("Opções da lição").performClick()
        compose.onNodeWithText("Sair da lição").performClick()

        try {
            waitFor {
                compose.onAllNodesWithText("Falha simulada ao gravar rascunho.").fetchSemanticsNodes().isNotEmpty() &&
                    compose.onAllNodesWithText("Tentar novamente").fetchSemanticsNodes().isNotEmpty()
            }
        } catch (timeout: Throwable) {
            throw AssertionError(
                "Timed out waiting for draft failure banner. events=${app.faultRepo.saveDraftEvents}\n" +
                    compose.onRoot(useUnmergedTree = true).printToString(),
                timeout,
            )
        }
        compose.onNodeWithText("Falha simulada ao gravar rascunho.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("I am doing well").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Conferir resposta").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Continuar lição").assertDoesNotExist()

        app.faultRepo.saveDraftFailure = null
        compose.onNodeWithText("Tentar novamente").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession?.currentDraft?.answer == StudyAnswer.Text("I am doing well") }

        compose.onNodeWithContentDescription("Opções da lição").performClick()
        compose.onNodeWithText("Sair da lição").performClick()
        waitUntilText("01:00")
        compose.onNodeWithText("01:00").performScrollTo().assertIsDisplayed()

        assertEquals(1, repo.state.value!!.activeSession!!.answers.size)
        assertEquals(0, repo.state.value!!.budget.rewardCount)
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())

        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("I am doing well").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `delayed choice draft success releasing after text draft failure preserves error banner retry and text state`() {
        val repo = app.graph.repository
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
        waitFor { repo.state.value?.activeSession != null }

        compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()

        val (choiceDelegateCompleted, releaseChoiceGate) = app.faultRepo.armNextSuccessGate()
        try {
            // Item 1 (Choice): async saveDraft runs delegate.saveDraft and pauses after DB write
            compose.onNodeWithText("Good morning").performScrollTo().performClick()
            waitFor { choiceDelegateCompleted.isCompleted }

            compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
            waitFor { repo.state.value!!.activeSession!!.answers.size == 1 }
            compose.onNodeWithText("Próxima questão").performScrollTo().performClick()
            waitFor { repo.state.value!!.activeSession!!.feedbackAcknowledgedCount == 1 }

            // Item 2 (Text): fail draft save and confirm error banner + retry are shown
            app.faultRepo.saveDraftFailure = "Falha simulada no rascunho 2."
            compose.onNodeWithText("Sua resposta").performScrollTo().performTextInput("I am doing well")

            compose.onNodeWithContentDescription("Opções da lição").performClick()
            compose.onNodeWithText("Sair da lição").performClick()

            waitFor {
                compose.onAllNodesWithText("Falha simulada no rascunho 2.").fetchSemanticsNodes().isNotEmpty() &&
                    compose.onAllNodesWithText("Tentar novamente").fetchSemanticsNodes().isNotEmpty()
            }

            // Release the delayed Choice 1 saveDraft success AFTER Text 2 error is visible
            releaseChoiceGate.complete(Unit)
            compose.waitForIdle()
            shadowOf(Looper.getMainLooper()).idle()

            val diagnosticSuffix = "events=${app.faultRepo.saveDraftEvents}\n" +
                compose.onRoot(useUnmergedTree = true).printToString()
            check(compose.onAllNodesWithText("Falha simulada no rascunho 2.").fetchSemanticsNodes().isNotEmpty()) {
                "Expected newer Text 2 error banner to stay visible after old Choice 1 gate release. $diagnosticSuffix"
            }
            check(compose.onAllNodesWithText("Tentar novamente").fetchSemanticsNodes().isNotEmpty()) {
                "Expected newer Text 2 retry button to stay visible after old Choice 1 gate release. $diagnosticSuffix"
            }
            compose.onNodeWithText("Falha simulada no rascunho 2.").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Tentar novamente").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("I am doing well").performScrollTo().assertIsDisplayed()

            assertEquals(1, repo.state.value!!.activeSession!!.answers.size)
            assertEquals(0, repo.state.value!!.budget.rewardCount)
            assertTrue(repo.state.value!!.bonusGrants.isEmpty())
        } finally {
            releaseChoiceGate.complete(Unit)
            app.faultRepo.clearHooks()
        }
    }

    private fun waitUntilText(text: String) {
        waitFor {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitFor(condition: () -> Boolean) {
        compose.waitUntil(10_000) {
            shadowOf(Looper.getMainLooper()).idle()
            condition()
        }
    }
}
