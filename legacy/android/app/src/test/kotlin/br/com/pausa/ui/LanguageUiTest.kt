package br.com.pausa.ui

import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import br.com.pausa.MainActivity
import br.com.pausa.PausaApplication
import br.com.pausa.data.LessonCompletionEntity
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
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
class LanguageUiTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private val graph get()=(compose.activity.application as PausaApplication).graph
    private val model get()=ViewModelProvider(compose.activity)[PausaViewModel::class.java]
    @Before fun start() {waitFor {graph.repository.snapshot.value!=null}}
    @After fun close() {graph.scope.cancel();graph.database.close()}

    @Test fun `onboarding and Idiomas can select all five courses`() {
        compose.onNodeWithText("Francês", substring = false).performScrollTo().performClick()
        waitFor { !model.busy.value && graph.repository.snapshot.value!!.language == "fr" }
        compose.onNodeWithText("Começar a estudar sem monitor").performScrollTo().performClick()
        waitFor { !model.busy.value }

        val languages = mapOf("Alemão" to "de", "Italiano" to "it", "Espanhol" to "es", "Inglês" to "en", "Francês" to "fr")
        for ((label, code) in languages) {
            compose.onNodeWithText(label, substring = false).performScrollTo().performClick()
            waitFor { !model.busy.value && graph.repository.snapshot.value!!.language == code }
        }
        compose.onNodeWithText("Conteúdo autoral · revisão humana de idioma pendente")
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Começar lição de francês").performScrollTo().assertIsDisplayed()
    }

    @Test fun `Spanish selection exposes four levels persists and English offers four with a separate legacy track`() {
        compose.onNodeWithText("Espanhol",substring=false).performScrollTo().performClick()
        waitFor {!model.busy.value && graph.repository.snapshot.value!!.language=="es"}
        compose.onNodeWithContentDescription("Começar em B2").performScrollTo().performClick()
        waitFor {!model.busy.value && graph.repository.snapshot.value!!.courseState.level=="B2"}
        compose.onNodeWithText("Começar a estudar sem monitor").performScrollTo().performClick()
        waitFor {!model.busy.value}
        compose.onNodeWithText("0/120 etapas concluídas em B2").performScrollTo().assertIsDisplayed()
        compose.runOnIdle {captureNative(compose.activity,"espanhol-b2")}
        compose.activityRule.scenario.recreate()
        assertEquals("es",graph.repository.snapshot.value!!.language)
        compose.onNodeWithText("Inglês",substring=false).performScrollTo().performClick()
        waitFor {!model.busy.value && graph.repository.snapshot.value!!.language=="en"}
        compose.onNodeWithContentDescription("Começar em B2").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Curso anterior — A1/A2").performScrollTo().performClick()
        waitFor {!model.busy.value && graph.repository.snapshot.value!!.courseId==br.com.pausa.core.StudyCourse.ENGLISH_LEGACY.id}
        compose.onNodeWithContentDescription("Começar em B2").assertDoesNotExist()
        compose.onNodeWithText("0/60 etapas concluídas em A1").performScrollTo().assertIsDisplayed()
    }

    @Test fun `Spanish application saves a rubric without awarding time`() {
        val task=graph.course.applications.first()
        val appGraph=graph
        appGraph.scope.launch(Dispatchers.IO) {
            appGraph.database.dao().saveCompletion(LessonCompletionEntity("DEMO","${task.unitId}:4",System.currentTimeMillis()))
            appGraph.repository.refresh()
        }
        waitFor {graph.repository.snapshot.value!!.completions.any {it.lessonId=="${task.unitId}:4"}}
        compose.onNodeWithText("Espanhol",substring=false).performScrollTo().performClick()
        waitFor {!model.busy.value && graph.repository.snapshot.value!!.language=="es"}
        compose.onNodeWithText("Começar a estudar sem monitor").performScrollTo().performClick()
        waitFor {!model.busy.value}
        compose.onNode(hasText(task.title,substring=false) and hasClickAction()).performScrollTo().performClick()
        compose.onNodeWithText("Aplicar o que aprendi · sem bônus").performScrollTo().performClick()
        waitFor {!model.busy.value && graph.repository.snapshot.value!!.applications.isNotEmpty()}
        compose.onNodeWithText("Sua produção escrita").performScrollTo().performTextInput("Hola, me llamo Ana. Encantada. Hasta luego.")
        repeat(4) {i->compose.onAllNodesWithText("Atendido",substring=false)[i].performScrollTo().performClick()}
        compose.runOnIdle {captureNative(compose.activity,"espanhol-producao")}
        val budget=graph.repository.snapshot.value!!.current
        compose.onNodeWithText("Concluir autoavaliação").performScrollTo().performClick()
        waitFor {!model.busy.value && graph.repository.snapshot.value!!.applications.single().completedAt!=null}
        assertEquals(budget,graph.repository.snapshot.value!!.current)
        assertTrue(graph.repository.snapshot.value!!.attempts.isEmpty())
    }
    private fun waitFor(condition:()->Boolean) {compose.waitUntil(15000) {shadowOf(Looper.getMainLooper()).idle();condition()}}
}
