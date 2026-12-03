package br.com.acclivitas.prototype

import android.os.Looper
import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
    qualifiers = "pt-rBR-w360dp-h800dp",
    application = TestApplication::class,
)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class AcclivitasParityCaptures360UiTest {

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
    fun `captures 360dp shell screens in 3D and 2D management and reduced motion`() {
        compose.onNodeWithText("Acclivitas").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "home-3d-360") }

        compose.onNodeWithText("Idiomas").performClick()
        compose.onNodeWithText("Inglês · A1").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "idiomas-360") }

        compose.onNodeWithText("Baralhos").performClick()
        compose.onNodeWithText("Seu primeiro baralho").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "baralhos-360") }

        compose.onNodeWithText("Perfil").performClick()
        compose.onNodeWithText("Você").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "perfil-360") }

        compose.onNodeWithText("Liva").performScrollTo().performClick()
        compose.onNodeWithText("Liva 2D").performScrollTo().performClick()
        compose.waitUntil(5_000) {
            app.graph.appearanceStore.preferences.value.livaVariant == LivaVariant.TWO_D
        }
        compose.onNodeWithContentDescription("Voltar").performClick()
        compose.onNodeWithText("Hoje").performClick()
        compose.onNodeWithText("Acclivitas").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "home-2d-360") }

        val resolver = compose.activity.contentResolver
        val previousScale = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        try {
            Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
            compose.waitForIdle()
            compose.runOnIdle { captureNativeScreenshot(compose.activity, "home-reduced-motion-360") }
        } finally {
            Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, previousScale)
        }

        compose.onNodeWithText("Gerenciar redes").performScrollTo().performClick()
        compose.onNodeWithText("Saldo de redes").assertIsDisplayed()
        compose.runOnIdle { captureNativeScreenshot(compose.activity, "gestao-360") }
    }
}
