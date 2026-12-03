package br.com.pausa.ui

import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.pausa.MainActivity
import br.com.pausa.PausaApplication
import br.com.pausa.core.Profile
import br.com.pausa.core.StudyCourse
import br.com.pausa.data.AvatarAccessory
import br.com.pausa.data.AvatarColor
import br.com.pausa.data.AvatarHand
import br.com.pausa.data.AvatarStyle
import br.com.pausa.data.LessonCompletionEntity
import br.com.pausa.data.avatarStyle
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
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
        compose.onNodeWithText("Pensando").performScrollTo().performClick()
        compose.onNodeWithText("Violeta").performScrollTo().performClick()
        compose.onNodeWithText("Pulseira").performScrollTo().performClick()
        compose.onNodeWithText("Mão esquerda").performScrollTo().performClick()
        compose.onNodeWithText("Salvar personalização").performScrollTo().performClick()
        waitFor {graph.repository.snapshot.value!!.settings.displayName=="Marina"}
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("‹ Voltar ao perfil").performScrollTo().performClick()
        compose.onNodeWithText("Marina",substring=false).assertIsDisplayed()
        compose.onNodeWithText("Modos e horários").performScrollTo().performClick()
        try {compose.onNodeWithText("Modo de controle de tempo").performScrollTo().assertIsDisplayed()}
        catch(error:AssertionError) {throw AssertionError(compose.onRoot().printToString(),error)}
        val style = AvatarStyle("think",AvatarColor.VIOLET,AvatarAccessory.BRACELET,AvatarHand.LEFT)
        assertEquals(style,graph.repository.snapshot.value!!.settings.avatarStyle)
        compose.onNodeWithText("Perfil",substring=false).performClick()
        compose.onNodeWithText("Personalizar avatar e nome").performScrollTo().performClick()
        compose.onNodeWithText("Mão direita").performScrollTo().performClick()
        compose.onNodeWithText("‹ Voltar ao perfil").performScrollTo().performClick()
        assertEquals(style,graph.repository.snapshot.value!!.settings.avatarStyle)
    }

    @Test fun `profile counts checkpoints by level course and mode`() {
        val english = graph.course.lessons("A1","en",StudyCourse.ENGLISH.id)
        val spanish = graph.course.lessons("A2","es",StudyCourse.SPANISH.id)
        val spanishTotal = spanish.count { it.checkpoint }
        val check = english.first { it.checkpoint }
        runBlocking {
            graph.database.dao().saveCompletion(LessonCompletionEntity("DEMO",english.first().id,1000))
            graph.database.dao().saveCompletion(LessonCompletionEntity("DEMO",check.id,1000))
            graph.database.dao().saveCompletion(LessonCompletionEntity("NORMAL",spanish.first { it.checkpoint }.id,1000))
            graph.repository.refresh()
        }
        compose.onNodeWithText("Perfil",substring=false).performClick()
        compose.onNodeWithText("Inglês",substring=false).performScrollTo().performClick()
        val englishTotal = english.count { it.checkpoint }
        compose.onNodeWithText("A1 · 1 de $englishTotal unidades").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Inglês",substring=false).performScrollTo().performClick()
        compose.onNodeWithText("Espanhol",substring=false).performScrollTo().performClick()
        compose.onNodeWithText("A2 · 0 de $spanishTotal unidades").assertExists()
        runBlocking { graph.repository.switchProfile(Profile.NORMAL) }
        compose.onNodeWithText("A2 · 1 de $spanishTotal unidades").performScrollTo().assertIsDisplayed()
    }

    @Test fun `installed icons can load with a fallback for an unavailable package`() {
        val context = compose.activity
        assertNotNull(readAppIcon(context.packageManager, context.packageName))
        assertNull(readAppIcon(context.packageManager, "br.com.pausa.missing.icon"))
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
