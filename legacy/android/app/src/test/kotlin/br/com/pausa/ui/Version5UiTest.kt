package br.com.pausa.ui

import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import br.com.pausa.MainActivity
import br.com.pausa.PausaApplication
import kotlinx.coroutines.cancel
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="pt-rBR-w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class Version5UiTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private val graph get()=(compose.activity.application as PausaApplication).graph
    private val model get()=ViewModelProvider(compose.activity)[PausaViewModel::class.java]
    @Before fun start() {
        waitFor {graph.repository.snapshot.value!=null}
        compose.onNodeWithText("Começar a estudar sem monitor").performScrollTo().performClick()
        waitFor {!model.busy.value && graph.repository.snapshot.value!!.settings.onboardingCompleted}
    }
    @After fun close(){graph.scope.cancel();graph.database.close()}
    @Test fun `session asks whether to earn balance and study only stays free`() {
        compose.onNodeWithText("Começar lição de inglês").performScrollTo().performClick()
        compose.onNodeWithText("Como quer estudar agora?").assertIsDisplayed()
        assertTrue(graph.repository.snapshot.value!!.attempts.isEmpty())
        compose.onNodeWithText("Só estudar").performClick()
        waitFor {graph.repository.snapshot.value!!.attempts.isNotEmpty()}
        assertFalse(graph.repository.snapshot.value!!.attempts.first().countForBalance)
    }
    @Test fun `units start folded and expand only by choice`() {
        compose.onNodeWithText("Sua unidade atual").performScrollTo().assertIsDisplayed()
        compose.runOnIdle {captureNative(compose.activity,"unidades-recolhidas")}
        compose.onAllNodesWithText("⌄ Ampliar unidade")[0].performScrollTo().performClick()
        compose.onNodeWithText("Lição 1 · Próxima atividade").performScrollTo().assertIsDisplayed()
        compose.runOnIdle {captureNative(compose.activity,"unidade-ampliada")}
        compose.onNodeWithText("⌃ Recolher unidade").performScrollTo().performClick()
        compose.onNodeWithText("Lição 1 · Próxima atividade").assertDoesNotExist()
    }
    @Test fun `gear opens settings and dark theme and sounds persist`() {
        compose.onNodeWithText("Hoje",substring=false).performClick()
        compose.onNodeWithText("Controle",substring=false).assertDoesNotExist()
        compose.onNodeWithContentDescription("Configurações do controle").performScrollTo().performClick()
        compose.onNodeWithText("Aparência e sons").performScrollTo().performClick()
        compose.onNodeWithText("Modo escuro").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Efeitos sonoros").performScrollTo().performClick()
        compose.onNodeWithText("Salvar aparência e sons").performScrollTo().performClick()
        waitFor {graph.repository.snapshot.value!!.settings.themeMode=="DARK" && !model.busy.value}
        assertFalse(graph.repository.snapshot.value!!.settings.soundEffects)
        compose.onNodeWithText("Hoje",substring=false).performClick()
        compose.runOnIdle {captureNative(compose.activity,"escuro-hoje")}
        compose.onNodeWithText("Idiomas",substring=false).performClick()
        compose.runOnIdle {captureNative(compose.activity,"escuro-trilha")}
        compose.activityRule.scenario.recreate()
        assertEquals("DARK",graph.repository.snapshot.value!!.settings.themeMode)
    }
    private fun waitFor(condition:()->Boolean){compose.waitUntil(10000){shadowOf(Looper.getMainLooper()).idle();condition()}}
}
