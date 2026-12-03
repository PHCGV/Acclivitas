package br.com.pausa.ui

import android.os.Looper
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import br.com.pausa.MainActivity
import br.com.pausa.PausaApplication
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="pt-rBR-w360dp-h800dp")
@SQLiteMode(SQLiteMode.Mode.LEGACY)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LargeTextFlowTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @After fun close() {val graph=(compose.activity.application as PausaApplication).graph;graph.scope.cancel();graph.database.close()}
    @Test fun `main navigation and study remain operable on a small phone with enlarged text`() {
        val repo=(compose.activity.application as PausaApplication).graph.repository
        compose.waitUntil(10000) {shadowOf(Looper.getMainLooper()).idle();repo.snapshot.value!=null}
        lateinit var model:PausaViewModel
        compose.runOnIdle {
            model=ViewModelProvider(compose.activity)[PausaViewModel::class.java]
            compose.activity.setContent {CompositionLocalProvider(LocalDensity provides Density(1f,2f)) {
                PausaApp(model,MutableStateFlow(0),MutableStateFlow(null))
            }}
        }
        compose.onNodeWithText("Controle",substring=false).assertDoesNotExist()
        compose.onNodeWithText("Começar a estudar sem monitor").performScrollTo().performClick()
        compose.waitUntil(10000) {shadowOf(Looper.getMainLooper()).idle();repo.snapshot.value!!.settings.onboardingCompleted && !model.busy.value}
        compose.onNodeWithText("Hoje",substring=false).performClick()
        val control=compose.onNodeWithContentDescription("Configurações do controle").performScrollTo().fetchSemanticsNode().boundsInRoot
        assertTrue("A engrenagem precisa ficar dentro da tela: $control",control.right<=360f)
        compose.onNodeWithText("Continuar lição").performScrollTo().assertIsDisplayed()
        compose.runOnIdle {captureNative(compose.activity,"texto200-hoje")}
        compose.onNodeWithText("Perfil",substring=false).performClick()
        compose.onNodeWithText("Modos e horários").performScrollTo().assertIsDisplayed()
        compose.runOnIdle {captureNative(compose.activity,"texto200-perfil")}
        compose.onNodeWithText("Baralhos",substring=false).performClick()
        compose.onNodeWithText("Importar arquivo Anki (.apkg)").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Idiomas",substring=false).performClick()
        compose.onNodeWithText("Começar lição de inglês").performScrollTo().performClick()
        compose.onNodeWithText("Só estudar").performScrollTo().assertIsDisplayed().performClick()
        compose.waitUntil(10000) {shadowOf(Looper.getMainLooper()).idle();repo.snapshot.value!!.attempts.isNotEmpty()}
        try {compose.onNodeWithText("Conferir resposta").assertIsNotEnabled();compose.runOnIdle {captureNative(compose.activity,"texto200-questao")}}
        catch(error:AssertionError) {throw AssertionError(compose.onRoot().printToString(),error)}
    }
}
