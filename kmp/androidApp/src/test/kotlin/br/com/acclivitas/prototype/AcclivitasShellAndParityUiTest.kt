package br.com.acclivitas.prototype.shared.presentation

import android.content.Context
import android.os.Looper
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.core.view.WindowCompat
import br.com.acclivitas.prototype.MainActivity
import br.com.acclivitas.prototype.TestApplication
import br.com.acclivitas.prototype.captureNativeScreenshot
import br.com.acclivitas.prototype.shared.data.PrototypeSampleCatalog
import br.com.pausa.core.Profile
import br.com.pausa.core.StudyAnswer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [34],
    qualifiers = "pt-rBR-w360dp-h800dp",
    application = TestApplication::class,
)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class AcclivitasShellAndParityUiTest {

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

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `liva gallery exposes all 17 approved poses in both variants without changing study or balance`() {
        val repo = app.graph.repository
        val before = repo.state.value!!.budget
        compose.onNodeWithText("Perfil").performClick()
        compose.onNodeWithText("Liva").performScrollTo().performClick()
        compose.onNodeWithText("Gestos da Liva").performScrollTo().performClick()
        compose.waitForIdle()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "liva-gallery-3d-360") }

        val poses = listOf(
            "Aceno", "Guiar", "Pensando", "Correto", "Rever resposta", "Celebrar unidade", "Foco", "Pausa",
            "Quase", "High five", "Recompensa", "Aguardando", "Relaxar", "Repouso", "Ouvir", "Falar", "Moeda de tempo",
        )
        poses.forEach { label ->
            compose.onNodeWithText(label).performScrollTo().assertIsDisplayed().performClick()
        }
        compose.onNodeWithText("Liva 2D").performScrollTo().performClick()
        waitFor { app.graph.appearanceStore.preferences.value.livaVariant == LivaVariant.TWO_D }
        compose.waitForIdle()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "liva-gallery-2d-360") }

        assertEquals(17, poses.size)
        assertEquals(before, repo.state.value!!.budget)
        assertNull(repo.state.value!!.activeSession)
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())
    }

    @Test
    fun `navigating four shell destinations creates no session and preserves budget`() {
        val repo = app.graph.repository
        compose.onNodeWithText("Acclivitas").assertIsDisplayed()
        compose.onNodeWithText("Seu tempo hoje").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Revisar").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Meta da amostra").performScrollTo().assertIsDisplayed()

        compose.onNodeWithText("Idiomas").performClick()
        compose.onNodeWithText("Inglês · A1").assertIsDisplayed()
        compose.onNodeWithText(PrototypeSampleCatalog.defaultLesson.title).performScrollTo().assertIsDisplayed()

        compose.onNodeWithText("Baralhos").performClick()
        compose.onNodeWithText("Seu primeiro baralho").assertIsDisplayed()
        compose.onNodeWithText("Importar baralho").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Explorar AnkiWeb").performScrollTo().assertIsEnabled()
        compose.onNodeWithText("Abre o navegador do sistema. Requer internet.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Revisar amostra em inglês").performScrollTo().assertIsDisplayed()

        compose.onNodeWithText("Perfil").performClick()
        compose.onNodeWithText("Você").assertIsDisplayed()
        compose.onNodeWithText("Perfil local").assertIsDisplayed()
        compose.onNodeWithText("Progresso por idioma").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("0 de 1 lição").performScrollTo().assertIsDisplayed()

        // Tapping Inglês card in Perfil opens Idiomas destination
        compose.onNodeWithText("Inglês").performScrollTo().performClick()
        compose.onNodeWithText("Inglês · A1").assertIsDisplayed()

        compose.onNodeWithText("Hoje").performClick()
        compose.onNodeWithText("Acclivitas").assertIsDisplayed()

        val state = repo.state.value!!
        assertNull(state.activeSession)
        assertTrue(state.sessions.isEmpty())
        assertEquals(60_000L, state.budget.remainingMs)
        assertTrue(state.bonusGrants.isEmpty())
    }

    @Test
    fun `redes keeps bottom nav bar unselected and switches cleanly to root tabs`() {
        bottomNavTab("Hoje").assertIsSelected()
        compose.onNodeWithText("Gerenciar redes").performScrollTo().performClick()
        compose.onNodeWithText("Saldo de redes").assertIsDisplayed()

        bottomNavTab("Hoje").assertIsNotSelected()
        bottomNavTab("Idiomas").assertIsNotSelected()
        bottomNavTab("Baralhos").assertIsNotSelected()
        bottomNavTab("Perfil").assertIsNotSelected()

        bottomNavTab("Perfil").performClick()
        compose.onNodeWithText("Você").assertIsDisplayed()
        bottomNavTab("Perfil").assertIsSelected()
        bottomNavTab("Hoje").assertIsNotSelected()
    }

    @Test
    fun `study activity and preparation place footer CTA at bottom without overlapping options`() {
        val repo = app.graph.repository
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
        waitFor { repo.state.value?.activeSession != null }

        compose.onNodeWithText("Preparação sem nota e sem bônus de tempo.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Ir para a atividade").performScrollTo().assertIsDisplayed()
        val prepLastExampleBottom = compose.onNodeWithText("Prazer em conhecer você.").getBoundsInRoot().bottom
        val prepCtaTop = compose.onNodeWithText("Ir para a atividade").getBoundsInRoot().top
        assertTrue(
            "Expected Preparation CTA positioned cleanly below examples without overlapping (prepCtaTop=$prepCtaTop, lastExampleBottom=$prepLastExampleBottom)",
            prepCtaTop >= prepLastExampleBottom,
        )

        compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()
        compose.onNodeWithText("Conferir resposta").assertIsDisplayed()
        val optionBottom = compose.onNodeWithText("Excuse me").getBoundsInRoot().bottom
        val activityCtaTop = compose.onNodeWithText("Conferir resposta").getBoundsInRoot().top
        val activityCtaBottom = compose.onNodeWithText("Conferir resposta").getBoundsInRoot().bottom
        assertTrue(
            "Expected Activity CTA anchored at bottom with generous separation (gap=${activityCtaTop - optionBottom}, bottom=$activityCtaBottom)",
            (activityCtaTop - optionBottom).value > 150f && activityCtaBottom.value > 650f,
        )
    }

    private fun bottomNavTab(label: String) = compose.onNode(
        hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab),
    )

    @Test
    fun `changing liva variant and theme in appearance screen preserves active session draft budget and grants and updates bars`() {
        val repo = app.graph.repository
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
        waitFor { repo.state.value?.activeSession != null }
        val sessionId = repo.state.value!!.activeSession!!.id

        compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()
        compose.onNodeWithText("Good morning").performScrollTo().performClick()
        compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.answers.size == 1 }
        compose.onNodeWithText("Ver explicação").performScrollTo().performClick()
        compose.onNodeWithText(PrototypeSampleCatalog.defaultLesson.items.first().explanation)
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Próxima questão").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.feedbackAcknowledgedCount == 1 }

        compose.onNodeWithText("Sua resposta").performScrollTo().performTextInput("I am fine")
        compose.onNodeWithContentDescription("Opções da lição").performClick()
        compose.onNodeWithText("Sair da lição").performClick()
        waitFor { repo.state.value!!.activeSession?.currentDraft?.answer == StudyAnswer.Text("I am fine") }

        compose.onNodeWithContentDescription("Abrir perfil").performClick()
        compose.onNodeWithText("Liva").performScrollTo().performClick()
        compose.onNodeWithText("Aparência").assertIsDisplayed()
        compose.onNodeWithText("Baralhos").assertDoesNotExist()

        compose.onNodeWithText("Liva 2D").performScrollTo().performClick()
        compose.onNodeWithText("Escuro").performScrollTo().performClick()
        compose.waitForIdle()
        compose.runOnIdle {
            val controller = WindowCompat.getInsetsController(compose.activity.window, compose.activity.window.decorView)
            assertFalse(controller.isAppearanceLightStatusBars)
        }

        compose.onNodeWithText("Claro").performScrollTo().performClick()
        compose.waitForIdle()
        compose.runOnIdle {
            val controller = WindowCompat.getInsetsController(compose.activity.window, compose.activity.window.decorView)
            assertTrue(controller.isAppearanceLightStatusBars)
        }
        compose.onNodeWithText("Liva 3D").performScrollTo().performClick()

        assertEquals(LivaVariant.THREE_D, app.graph.appearanceStore.preferences.value.livaVariant)
        assertEquals(ThemePreference.LIGHT, app.graph.appearanceStore.preferences.value.theme)

        compose.onNodeWithContentDescription("Voltar").performClick()
        compose.onNodeWithText("Você").assertIsDisplayed()

        val state = repo.state.value!!
        assertEquals(sessionId, state.activeSession?.id)
        assertEquals(StudyAnswer.Text("I am fine"), state.activeSession?.currentDraft?.answer)
        assertEquals(60_000L, state.budget.remainingMs)
        assertEquals(0, state.budget.rewardCount)
        assertTrue(state.bonusGrants.isEmpty())

        compose.onNodeWithText("Hoje").performClick()
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("I am fine").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `shared preferences store persists theme and variant and falls back safely on unknown or wrong type`() {
        val prefsName = "appearance_unit_${UUID.randomUUID()}"
        val prefs = app.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        try {
            val writer = AndroidAppearancePreferencesStore(prefs)
            assertEquals(AppearancePreferences(ThemePreference.SYSTEM, LivaVariant.THREE_D), writer.preferences.value)

            writer.setTheme(ThemePreference.DARK)
            writer.setLivaVariant(LivaVariant.TWO_D)

            val restored = AndroidAppearancePreferencesStore(prefs)
            assertEquals(AppearancePreferences(ThemePreference.DARK, LivaVariant.TWO_D), restored.preferences.value)

            prefs.edit()
                .putString(AndroidAppearancePreferencesStore.KEY_THEME, "sepia_unknown")
                .putString(AndroidAppearancePreferencesStore.KEY_LIVA_VARIANT, "4d_unknown")
                .commit()

            val fallbackUnknown = AndroidAppearancePreferencesStore(prefs)
            assertEquals(AppearancePreferences(ThemePreference.SYSTEM, LivaVariant.THREE_D), fallbackUnknown.preferences.value)

            prefs.edit()
                .putInt(AndroidAppearancePreferencesStore.KEY_THEME, 42)
                .putBoolean(AndroidAppearancePreferencesStore.KEY_LIVA_VARIANT, true)
                .commit()

            val fallbackWrongType = AndroidAppearancePreferencesStore(prefs)
            assertEquals(AppearancePreferences(ThemePreference.SYSTEM, LivaVariant.THREE_D), fallbackWrongType.preferences.value)
        } finally {
            prefs.edit().clear().commit()
        }
    }

    @Test
    fun `review shortcut opens sample review with zero pending without resetting or auto granting`() {
        val repo = app.graph.repository
        compose.onNodeWithText("Revisar").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("0").performScrollTo().assertIsDisplayed()

        compose.onNodeWithText("Revisar").performScrollTo().performClick()
        compose.onNodeWithText("Como quer estudar?").assertIsDisplayed()
        assertNull(repo.state.value!!.activeSession)
        assertEquals(60_000L, repo.state.value!!.budget.remainingMs)
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())

        compose.onNodeWithText("Só estudar").performScrollTo().performClick()
        waitFor { repo.state.value?.activeSession != null }

        val started = repo.state.value!!.activeSession!!
        assertEquals("REVIEW", started.sourceKind)
        assertFalse(started.countForBalance)
        assertEquals(5, started.items.size)
        assertEquals(60_000L, repo.state.value!!.budget.remainingMs)
        assertTrue(repo.state.value!!.bonusGrants.isEmpty())
        assertTrue(repo.state.value!!.completions.isEmpty())
        assertEquals(Profile.DEMO, repo.state.value!!.budget.profile)
    }

    @Test
    fun `decks screen review action opens sample review without resetting demo budget`() {
        val repo = app.graph.repository
        compose.onNodeWithText("Baralhos").performClick()
        compose.onNodeWithText("Revisar amostra em inglês").performScrollTo().performClick()
        compose.onNodeWithText("Como quer estudar?").assertIsDisplayed()
        assertNull(repo.state.value!!.activeSession)
        assertEquals(60_000L, repo.state.value!!.budget.remainingMs)
        assertEquals(Profile.DEMO, repo.state.value!!.budget.profile)
    }

    @Test
    fun `sample goal stays zero after review or failed lesson and matches profile once lesson passes`() {
        val repo = app.graph.repository

        // 1. Passing a Review session (5/5) must keep goal 0/1 in Hoje and Perfil
        val beforeReviewId = repo.state.value?.activeSession?.id
        compose.onNodeWithText("Revisar").performScrollTo().performClick()
        compose.onNodeWithText("Só estudar").performScrollTo().performClick()
        waitForNewActiveSession(previousSessionId = beforeReviewId, expectedSourceKind = "REVIEW")
        completeActiveSessionViaUi(correct = true)
        compose.onNodeWithText("5/5").assertIsDisplayed()
        compose.onNodeWithText("Voltar para Hoje").performScrollTo().performClick()

        compose.onNodeWithText("Meta da amostra").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Lição da amostra · Inglês A1").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("0/1").performScrollTo().assertIsDisplayed()
        bottomNavTab("Perfil").performClick()
        compose.onNodeWithText("0/1 lição · fixa nesta amostra").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("0 de 1 lição").performScrollTo().assertIsDisplayed()

        // 2. Completing a failed Lesson (0/5) must keep goal 0/1 in Hoje and Perfil
        bottomNavTab("Hoje").performClick()
        val beforeFailedLessonId = repo.state.value?.activeSession?.id
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Só estudar").performScrollTo().performClick()
        waitForNewActiveSession(previousSessionId = beforeFailedLessonId, expectedSourceKind = "LESSON")
        compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()
        completeActiveSessionViaUi(correct = false)
        compose.onNodeWithText("0/5").assertIsDisplayed()
        compose.onNodeWithText("Voltar para Hoje").performScrollTo().performClick()

        compose.onNodeWithText("0/1").performScrollTo().assertIsDisplayed()
        bottomNavTab("Perfil").performClick()
        compose.onNodeWithText("0/1 lição · fixa nesta amostra").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("0 de 1 lição").performScrollTo().assertIsDisplayed()

        // 3. Passing the Lesson (5/5) updates both Hoje and Perfil to 1/1
        bottomNavTab("Hoje").performClick()
        val beforePassingLessonId = repo.state.value?.activeSession?.id
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
        waitForNewActiveSession(previousSessionId = beforePassingLessonId, expectedSourceKind = "LESSON")
        compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()
        completeActiveSessionViaUi(correct = true)
        compose.onNodeWithText("5/5").assertIsDisplayed()
        compose.onNodeWithText("Voltar para Hoje").performScrollTo().performClick()

        compose.onNodeWithText("1/1").performScrollTo().assertIsDisplayed()
        bottomNavTab("Perfil").performClick()
        compose.onNodeWithText("1/1 lição · fixa nesta amostra").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("1 de 1 lição").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `active review draft does not leak into home lesson hero and review shortcut resumes same session`() {
        val repo = app.graph.repository

        // Start Review and answer first 2 items, then type draft on 3rd item and return Home
        compose.onNodeWithText("Revisar").performScrollTo().performClick()
        compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
        waitForNewActiveSession(previousSessionId = null, expectedSourceKind = "REVIEW")
        val reviewSessionId = repo.state.value!!.activeSession!!.id

        // Item 0 (proto:en:a1:05:v1, TEXT)
        compose.onNodeWithText("Sua resposta").performScrollTo().performTextInput("How are you?")
        compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.answers.size == 1 }
        compose.onNodeWithText("Próxima questão").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.feedbackAcknowledgedCount == 1 }

        // Item 1 (proto:en:a1:04:v1, CHOICE)
        compose.onNodeWithText("Hi").performScrollTo().performClick()
        compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.answers.size == 2 }
        compose.onNodeWithText("Próxima questão").performScrollTo().performClick()
        waitFor { repo.state.value!!.activeSession!!.feedbackAcknowledgedCount == 2 }

        // Item 2 (proto:en:a1:03:v1, GAP) -> type draft and exit to Home
        compose.onNodeWithText("Sua resposta").performScrollTo().performTextInput("mee")
        compose.onNodeWithContentDescription("Opções da lição").performClick()
        compose.onNodeWithText("Sair da lição").performClick()
        waitFor { repo.state.value!!.activeSession?.currentDraft?.answer == StudyAnswer.Text("mee") }
        compose.waitForIdle()

        // Home hero belongs exclusively to Lesson 1: must NOT show Review or Review draft
        compose.onNodeWithText("Cumprimentos iniciais").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Lição 1").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Revisão", substring = true).assertDoesNotExist()
        compose.onNodeWithText("mee", substring = true).assertDoesNotExist()
        compose.onNodeWithText("2/5 respondidas", substring = true).assertDoesNotExist()

        // Opening Continuar lição routes to Lesson choice without altering active Review or granting
        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Como quer estudar?").assertIsDisplayed()
        compose.onNodeWithText("Lição 1").assertIsDisplayed()
        compose.onNodeWithContentDescription("Voltar").performClick()

        // Resuming via Revisar returns directly to the exact Review session with draft and 2/5 preserved
        compose.onNodeWithText("Revisar").performScrollTo().performClick()
        compose.onNodeWithText("Como quer estudar?").assertDoesNotExist()
        compose.onNodeWithText("mee").performScrollTo().assertIsDisplayed()

        val resumed = repo.state.value!!
        assertEquals(reviewSessionId, resumed.activeSession?.id)
        assertEquals("REVIEW", resumed.activeSession?.sourceKind)
        assertEquals(2, resumed.activeSession?.answers?.size)
        assertEquals(StudyAnswer.Text("mee"), resumed.activeSession?.currentDraft?.answer)
        assertTrue(resumed.bonusGrants.isEmpty())
        assertEquals(60_000L, resumed.budget.remainingMs)
    }

    private fun waitForNewActiveSession(
        previousSessionId: String?,
        expectedSourceKind: String,
    ) {
        val repo = app.graph.repository
        waitFor {
            val active = repo.state.value?.activeSession
            active != null &&
                active.id != previousSessionId &&
                active.sourceKind == expectedSourceKind &&
                !active.isCompleted
        }
        compose.waitForIdle()
    }

    private fun completeActiveSessionViaUi(correct: Boolean) {
        val repo = app.graph.repository
        val items = repo.state.value!!.activeSession!!.items
        items.forEachIndexed { index, item ->
            if (item.options.isNotEmpty()) {
                val chosenIndex = if (correct) item.correctIndex else (item.correctIndex + 1) % item.options.size
                compose.onNodeWithText(item.options[chosenIndex]).performScrollTo().performClick()
            } else {
                val input = if (correct) item.accepted.first() else "wrong_answer_zz"
                compose.onNodeWithText("Sua resposta").performScrollTo().performTextInput(input)
            }
            compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
            waitFor { repo.state.value!!.activeSession!!.answers.size == index + 1 }
            val nextLabel = if (index == items.lastIndex) "Ver resultado" else "Próxima questão"
            compose.onNodeWithText(nextLabel).performScrollTo().performClick()
            waitFor { repo.state.value!!.activeSession!!.feedbackAcknowledgedCount == index + 1 }
        }
    }

    private fun waitFor(condition: () -> Boolean) {
        compose.waitUntil(10_000) {
            shadowOf(Looper.getMainLooper()).idle()
            condition()
        }
    }
}
