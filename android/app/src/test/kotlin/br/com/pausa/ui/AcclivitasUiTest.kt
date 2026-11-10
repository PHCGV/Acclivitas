package br.com.pausa.ui

import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.pausa.MainActivity
import br.com.pausa.PausaApplication
import kotlinx.coroutines.cancel
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="pt-rBR-w411dp-h891dp")
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class AcclivitasUiTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private val graph get()=(compose.activity.application as PausaApplication).graph
    @Before fun start() {
        waitFor {graph.repository.snapshot.value!=null}
        compose.onNodeWithTag("liva_wave").assertExists()
        compose.onNodeWithText("Começar a estudar sem monitor").performScrollTo().performClick()
        waitFor {graph.repository.snapshot.value!!.settings.onboardingCompleted}
    }
    @After fun close() {graph.scope.cancel();graph.database.close()}
    @Test fun `profile customization survives recreation and is separate from time modes`() {
        compose.onNodeWithText("Perfil",substring=false).performClick()
        compose.onNodeWithText("Personalizar avatar e nome").performScrollTo().performClick()
        compose.onNodeWithText("Seu nome neste aparelho").performScrollTo().performTextInput("Marina")
        compose.onNodeWithText("Atenta").performScrollTo().performClick()
        compose.onNodeWithText("Salvar personalização").performScrollTo().performClick()
        waitFor {graph.repository.snapshot.value!!.settings.displayName=="Marina"}
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("‹ Voltar ao perfil").performScrollTo().performClick()
        compose.onNodeWithText("Marina",substring=false).assertIsDisplayed()
        compose.onNodeWithText("Modos e horários").performScrollTo().performClick()
        try {compose.onNodeWithText("Modo de controle de tempo").performScrollTo().assertIsDisplayed()}
        catch(error:AssertionError) {throw AssertionError(compose.onRoot().printToString(),error)}
        assertEquals("think",graph.repository.snapshot.value!!.settings.avatar)
    }
    @Test fun `learning preferences are persisted without disabling written study`() {
        compose.onNodeWithText("Perfil",substring=false).performClick()
        compose.onNodeWithText("Preferências de aprendizagem").performScrollTo().performClick()
        listOf("Oferecer atividades de escuta","Oferecer repetição com transcrição","Reduzir animações no aplicativo").forEach {
            compose.onNodeWithContentDescription(it).performScrollTo().performClick()
        }
        compose.onNodeWithText("Salvar preferências").performScrollTo().performClick()
        waitFor {graph.repository.snapshot.value!!.settings.reduceMotion}
        val settings=graph.repository.snapshot.value!!.settings
        assertFalse(settings.offerListening);assertFalse(settings.offerSpeaking)
        compose.onNodeWithText("Idiomas",substring=false).performClick()
        compose.onNodeWithText("Começar lição de inglês").performScrollTo().assertIsEnabled()
    }
    private fun waitFor(condition:()->Boolean) {compose.waitUntil(10000) {shadowOf(Looper.getMainLooper()).idle();condition()}}
}
