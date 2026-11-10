package br.com.pausa.ui

import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import br.com.pausa.MainActivity
import br.com.pausa.PausaApplication
import br.com.pausa.core.*
import br.com.pausa.data.*
import kotlinx.coroutines.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="pt-rBR-w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class EnglishUiTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private val graph get()=(compose.activity.application as PausaApplication).graph
    private val model get()=ViewModelProvider(compose.activity)[PausaViewModel::class.java]
    @Before fun start() {waitFor {graph.repository.snapshot.value!=null}}
    @After fun close() {graph.scope.cancel();graph.database.close()}

    @Test fun `new B1 lesson records help and written alternatives through completion and keeps legacy separate`() {
        val appGraph=graph
        val job=appGraph.scope.launch(Dispatchers.IO) {appGraph.repository.setPreferences("DAILY",true,false,false)}
        waitFor {job.isCompleted}
        compose.onNodeWithContentDescription("Começar em B1").performScrollTo().performClick()
        waitFor {!model.busy.value && graph.repository.snapshot.value!!.courseState.level=="B1"}
        compose.onNodeWithText("Começar a estudar sem monitor").performScrollTo().performClick()
        waitFor {!model.busy.value}
        compose.onNodeWithText("0/120 etapas concluídas em B1").performScrollTo().assertIsDisplayed()
        compose.runOnIdle {captureNative(compose.activity,"ingles-b1")}
        compose.onNodeWithText("Começar lição de inglês").performScrollTo().performClick()
        compose.onNodeWithText("Só estudar").performClick()
        waitFor {!model.busy.value && graph.repository.snapshot.value!!.attempts.isNotEmpty()}
        val attempt=graph.repository.snapshot.value!!.attempts.first()
        assertEquals(StudyCourse.ENGLISH.id,attempt.courseId)
        val items=StudyCodec.readItems(attempt.itemsJson!!)
        assertFalse(items.any {it.kind in setOf(ExerciseKind.SPEAK,ExerciseKind.LISTEN)})
        items.forEachIndexed {index,item ->
            if(index==0) {
                compose.onNodeWithText("Ajuda em português").performScrollTo().performClick()
                waitFor {!model.busy.value && graph.repository.snapshot.value!!.attempts.first().helpedItemIds.contains(item.id)}
                compose.onNodeWithText(item.helpPt!!).performScrollTo().assertIsDisplayed()
                compose.runOnIdle {captureNative(compose.activity,"ingles-ajuda")}
            }
            if(item.kind==ExerciseKind.CHOICE) compose.onNodeWithText(item.options[item.correctIndex],substring=false).performScrollTo().performClick()
            else compose.onNodeWithText("Sua resposta",substring=false).performScrollTo().performTextInput(item.accepted.first())
            compose.onNodeWithText("Conferir resposta").performClick()
            waitFor {!model.busy.value && graph.repository.snapshot.value!!.attempts.first().answers.size==index+1}
            compose.onNodeWithText("Você acertou!").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText(if(index==4) "Ver resultado" else "Próxima questão").performClick()
        }
        compose.onNodeWithText("5 de 5").assertIsDisplayed()
        assertEquals(0,graph.repository.snapshot.value!!.current.rewardCount)
        assertEquals(1,graph.repository.snapshot.value!!.completions.size)
        compose.onNodeWithText("Voltar ao meu saldo").performScrollTo().performClick()
        compose.onNodeWithText("Idiomas",substring=false).performClick()
        compose.onNodeWithText("Curso anterior — A1/A2").performScrollTo().performClick()
        waitFor {!model.busy.value && graph.repository.snapshot.value!!.courseId==StudyCourse.ENGLISH_LEGACY.id}
        compose.onNodeWithText("0/60 etapas concluídas em A1").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Começar em B1").assertDoesNotExist()
        compose.runOnIdle {captureNative(compose.activity,"ingles-anterior")}
    }
    @Test fun `B2 objective sources and optional English production remain identifiable`() {
        val task=graph.course.applications.first {it.courseId==StudyCourse.ENGLISH.id && it.level=="B2"}
        val appGraph=graph
        val job=appGraph.scope.launch(Dispatchers.IO) {
            appGraph.database.dao().saveCompletion(LessonCompletionEntity("DEMO","${task.unitId}:4",1000))
            appGraph.repository.refresh()
        }
        waitFor {job.isCompleted}
        compose.onNodeWithContentDescription("Começar em B2").performScrollTo().performClick()
        waitFor {!model.busy.value && graph.repository.snapshot.value!!.courseState.level=="B2"}
        compose.onNodeWithText("Começar a estudar sem monitor").performScrollTo().performClick()
        waitFor {!model.busy.value}
        compose.onNode(hasText(task.title,substring=false) and hasClickAction()).performScrollTo().performClick()
        compose.onNodeWithText("Conteúdo autoral · revisão pedagógica pendente").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Referências e critérios do objetivo").performScrollTo().performClick()
        compose.onNodeWithText(task.references.first(),substring=false).performScrollTo().assertIsDisplayed()
        compose.runOnIdle {captureNative(compose.activity,"ingles-b2-fontes")}
        compose.onNodeWithText("Aplicar o que aprendi · sem bônus").performScrollTo().performClick()
        waitFor {!model.busy.value && graph.repository.snapshot.value!!.applications.isNotEmpty()}
        compose.onNodeWithText("Inglês · B2 · produção aberta",ignoreCase=true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Sua produção escrita").performScrollTo().performTextInput(task.example)
        repeat(4) {i->compose.onAllNodesWithText("Atendido",substring=false)[i].performScrollTo().performClick()}
        compose.onNodeWithText("Inglês · B2 · produção aberta",ignoreCase=true).performScrollTo()
        compose.runOnIdle {captureNative(compose.activity,"ingles-b2-producao")}
        val budget=graph.repository.snapshot.value!!.current
        compose.onNodeWithText("Concluir autoavaliação").performScrollTo().performClick()
        waitFor {!model.busy.value && graph.repository.snapshot.value!!.applications.single().completedAt!=null}
        assertEquals(budget,graph.repository.snapshot.value!!.current)
        assertEquals(StudyCourse.ENGLISH.id,graph.repository.snapshot.value!!.applications.single().courseId)
        assertTrue(graph.repository.snapshot.value!!.attempts.isEmpty())
    }
    private fun waitFor(condition:()->Boolean) {compose.waitUntil(15000) {shadowOf(Looper.getMainLooper()).idle();condition()}}
}
