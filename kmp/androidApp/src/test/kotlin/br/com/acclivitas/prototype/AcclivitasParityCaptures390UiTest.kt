package br.com.acclivitas.prototype

import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import br.com.acclivitas.prototype.shared.presentation.LivaVariant
import org.junit.After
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
    qualifiers = "pt-rBR-w390dp-h844dp",
    application = TestApplication::class,
)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class AcclivitasParityCaptures390UiTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app: TestApplication
        get() = compose.activity.application as TestApplication

    @Before
    fun awaitGraphReady() {
        compose.waitUntil(10_000) {
            shadowOf(Looper.getMainLooper()).idle()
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
    fun `captures 390dp shell screens in 3D and 2D appearance plus Redes and subpanels`() {
        compose.onNodeWithText("Acclivitas").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "home-3d-390") }

        compose.onNodeWithText("Idiomas").performClick()
        compose.onNodeWithText("Inglês · A1").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "idiomas-390") }

        compose.onNodeWithText("Baralhos").performClick()
        compose.onNodeWithText("Seu primeiro baralho").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "baralhos-390") }

        compose.onNodeWithText("Perfil").performClick()
        compose.onNodeWithText("Você").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "perfil-390") }

        compose.onNodeWithText("Liva").performScrollTo().performClick()
        compose.onNodeWithText("Aparência").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "aparencia-390") }

        compose.onNodeWithText("Liva 2D").performScrollTo().performClick()
        compose.waitUntil(5_000) {
            app.graph.appearanceStore.preferences.value.livaVariant == LivaVariant.TWO_D
        }
        compose.onNodeWithContentDescription("Voltar").performClick()
        compose.onNodeWithText("Hoje").performClick()
        compose.onNodeWithText("Acclivitas").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "home-2d-390") }

        compose.onNodeWithText("Gerenciar redes").performScrollTo().performClick()
        compose.onNodeWithText("Saldo de redes").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "gestao-390") }

        compose.onNodeWithText("Aplicativos").performScrollTo().performClick()
        compose.onNodeWithText("Aplicativos simulados").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "redes-aplicativos-390") }
        compose.onNodeWithContentDescription("Voltar").performClick()

        compose.onNodeWithText("Horário de foco").performScrollTo().performClick()
        compose.onNodeWithText("Salvar horário de foco").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "redes-foco-390") }
        compose.onNodeWithContentDescription("Voltar").performClick()

        compose.onNodeWithText("Diagnóstico").performScrollTo().performClick()
        compose.onNodeWithText("Controle simulado (SIMULATED)").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "redes-diagnostico-390") }
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun `captures 390dp study flow screens choice preparation activity feedback and result`() {
        val repo = app.graph.repository

        compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
        compose.onNodeWithText("Como quer estudar?").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "escolha-390") }

        compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
        compose.waitUntil(10_000) {
            shadowOf(Looper.getMainLooper()).idle()
            repo.state.value?.activeSession != null
        }

        compose.onNodeWithText("Cumprimentos iniciais").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "preparacao-390") }

        compose.onNodeWithText("Ir para a atividade").performClick()
        compose.onNodeWithText("Good morning").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "atividade-390") }

        val sampleInputs = listOf(
            "Good morning" to false,
            "I'm fine, thank you!" to true,
            "meet" to true,
            "Hi" to false,
            "How are you?" to true,
        )

        sampleInputs.forEachIndexed { index, (input, isText) ->
            if (isText) {
                compose.onNodeWithText("Sua resposta").performScrollTo().performTextInput(input)
            } else {
                compose.onNodeWithText(input).performScrollTo().performClick()
            }
            compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
            compose.waitUntil(10_000) {
                shadowOf(Looper.getMainLooper()).idle()
                repo.state.value!!.activeSession!!.answers.size == index + 1
            }

            if (index == 0) {
                compose.onNodeWithText("Correto").performScrollTo().assertIsDisplayed()
                compose.runOnIdle { captureNativeScreenshot(compose.activity, "feedback-390") }
            }

            val nextLabel = if (index == sampleInputs.lastIndex) "Ver resultado" else "Próxima questão"
            compose.onNodeWithText(nextLabel).performScrollTo().performClick()
            compose.waitUntil(10_000) {
                shadowOf(Looper.getMainLooper()).idle()
                repo.state.value!!.activeSession!!.feedbackAcknowledgedCount == index + 1
            }
        }

        compose.onNodeWithText("5/5").assertIsDisplayed()
        compose.onNodeWithText("Voltar para Hoje").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "resultado-390") }
    }
}
