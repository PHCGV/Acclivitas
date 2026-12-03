package br.com.acclivitas.prototype

import android.os.Looper
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [34],
    qualifiers = "pt-rBR-w360dp-h800dp-night",
    application = TestApplication::class,
)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class AcclivitasDarkFontScaleUiTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val app: TestApplication
        get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setLargeFontScale() {
        RuntimeEnvironment.setFontScale(2.0f)
    }

    @After
    fun resetEnvironmentAndCloseResources() {
        RuntimeEnvironment.setFontScale(1.0f)
        app.graph.close()
        app.testDbFile.delete()
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun `home languages decks profile appearance and study render in dark theme at 200 percent font scale and capture clean top screenshots`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            compose.waitUntil(10_000) {
                shadowOf(Looper.getMainLooper()).idle()
                app.graph.repository.state.value != null || app.graph.startupError.value != null
            }
            check(app.graph.startupError.value == null) { app.graph.startupError.value!! }

            compose.onNodeWithText("Acclivitas").assertIsDisplayed()
            compose.waitForIdle()
            scenario.onActivity { activity ->
                captureNativeScreenshot(activity, "home-escuro-font200")
            }

            compose.onNodeWithText("Continuar lição").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Gerenciar redes").performScrollTo().assertIsDisplayed()

            compose.onNodeWithText("Idiomas").performClick()
            compose.onNodeWithText("Inglês · A1").assertIsDisplayed()
            compose.waitForIdle()
            scenario.onActivity { activity ->
                captureNativeScreenshot(activity, "idiomas-escuro-font200")
            }

            val titleNode = compose.onNodeWithText("Cumprimentos iniciais")
            titleNode.performScrollTo().assertIsDisplayed()
            val titleLayouts = mutableListOf<TextLayoutResult>()
            titleNode.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
                action(titleLayouts)
            }
            val titleLayout = titleLayouts.single()
            assertEquals(
                "Expected full word 'Cumprimentos' on a single line at 200% font scale",
                titleLayout.getLineForOffset(0),
                titleLayout.getLineForOffset("Cumprimentos".lastIndex),
            )
            compose.onNodeWithText("Continuar lição").performScrollTo().assertIsDisplayed()

            compose.onNodeWithText("Baralhos").performClick()
            compose.onNodeWithText("Seu primeiro baralho").assertIsDisplayed()
            compose.waitForIdle()
            scenario.onActivity { activity ->
                captureNativeScreenshot(activity, "baralhos-escuro-font200")
            }

            compose.onNodeWithText("Perfil").performClick()
            compose.onNodeWithText("Você").assertIsDisplayed()
            compose.waitForIdle()
            scenario.onActivity { activity ->
                captureNativeScreenshot(activity, "perfil-escuro-font200")
            }

            compose.onNodeWithText("Liva").performScrollTo().performClick()
            compose.onNodeWithText("Aparência").assertIsDisplayed()
            compose.waitForIdle()
            scenario.onActivity { activity ->
                captureNativeScreenshot(activity, "aparencia-escuro-font200")
            }
            compose.onNodeWithContentDescription("Voltar").performClick()

            compose.onNodeWithText("Hoje").performClick()
            compose.onNodeWithText("Continuar lição").performScrollTo().performClick()
            compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
            compose.waitUntil(10_000) {
                shadowOf(Looper.getMainLooper()).idle()
                app.graph.repository.state.value?.activeSession != null
            }
            compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()
            compose.onNodeWithText("Good morning").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Conferir resposta").performScrollTo().assertIsDisplayed()
            compose.waitForIdle()
            scenario.onActivity { activity ->
                captureNativeScreenshot(activity, "atividade-escuro-font200")
            }
        }
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun `home renders in dark theme at normal font scale and captures clean top screenshot`() {
        RuntimeEnvironment.setFontScale(1.0f)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            compose.waitUntil(10_000) {
                shadowOf(Looper.getMainLooper()).idle()
                app.graph.repository.state.value != null || app.graph.startupError.value != null
            }
            check(app.graph.startupError.value == null) { app.graph.startupError.value!! }

            compose.onNodeWithText("Acclivitas").assertIsDisplayed()
            compose.waitForIdle()
            scenario.onActivity { activity ->
                captureNativeScreenshot(activity, "home-escuro-360")
            }

            compose.onNodeWithText("Seu tempo hoje").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Revisar").performScrollTo().assertIsDisplayed()
        }
    }
}
