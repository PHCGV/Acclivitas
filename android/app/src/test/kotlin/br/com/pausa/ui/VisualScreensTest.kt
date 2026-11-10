package br.com.pausa.ui

import android.graphics.Bitmap
import android.os.Looper
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.pausa.MainActivity
import br.com.pausa.PausaApplication
import kotlinx.coroutines.cancel
import androidx.lifecycle.ViewModelProvider
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="pt-rBR-w411dp-h891dp")
@SQLiteMode(SQLiteMode.Mode.LEGACY)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VisualScreensTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @After fun close() {val graph=(compose.activity.application as PausaApplication).graph;graph.scope.cancel();graph.database.close()}
    @Test fun `main course library and guided activation render at phone size`() {
        val repo=(compose.activity.application as PausaApplication).graph.repository
        compose.waitUntil(10000) {shadowOf(Looper.getMainLooper()).idle();repo.snapshot.value!=null}
        capture("boas-vindas")
        compose.onNodeWithText("Começar a estudar sem monitor").performScrollTo().performClick()
        compose.onNodeWithText("Hoje",substring=false).performClick()
        val model=ViewModelProvider(compose.activity)[PausaViewModel::class.java]
        waitFor {!model.busy.value}
        capture("hoje")
        compose.onNodeWithText("Idiomas",substring=false).performClick()
        compose.onNodeWithContentDescription("Começar em A1").assertIsDisplayed();capture("trilha")
        compose.onNodeWithText("Baralhos",substring=false).performClick()
        compose.onNodeWithText("Importar arquivo Anki (.apkg)").assertIsDisplayed();capture("baralhos")
        compose.onNodeWithText("Hoje",substring=false).performClick()
        compose.onNodeWithText("Configurar o Acclivitas").performScrollTo().performClick()
        compose.onNodeWithText("Entendi • escolher aplicativos").performScrollTo().assertIsDisplayed();capture("ativacao")
    }
    @Test fun `profile Anki preview question correction and result render natively`() {
        val graph=(compose.activity.application as PausaApplication).graph
        val repo=graph.repository
        val model=ViewModelProvider(compose.activity)[PausaViewModel::class.java]
        waitFor {repo.snapshot.value!=null}
        compose.onNodeWithText("Começar a estudar sem monitor").performScrollTo().performClick()
        waitFor {repo.snapshot.value!!.settings.onboardingCompleted && !model.busy.value}
        compose.onNodeWithText("Perfil",substring=false).performClick();capture("perfil")
        compose.onNodeWithText("Baralhos",substring=false).performClick()
        compose.runOnIdle {model.importFile(android.net.Uri.fromFile(File("../../samples/pausa-ingles-demonstracao.apkg").absoluteFile))}
        waitFor {model.importStatus.value.preview!=null || model.importStatus.value.error!=null}
        check(model.importStatus.value.error==null) {model.importStatus.value.error!!}
        compose.waitUntil(10000) {compose.onAllNodes(hasText("Prévia:",substring=true)).fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Mídia local indisponível.").assertDoesNotExist()
        compose.waitUntil(10000) {compose.onAllNodes(hasContentDescription("Imagem do card")).fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Importar baralho").assertIsDisplayed();capture("previa-anki")
        compose.onNodeWithText("Cancelar importação").performScrollTo().performClick()
        compose.onNodeWithText("Idiomas",substring=false).performClick()
        compose.onNodeWithText("Curso anterior — A1/A2").performScrollTo().performClick()
        waitFor {!model.busy.value && repo.snapshot.value!!.courseId==br.com.pausa.core.StudyCourse.ENGLISH_LEGACY.id}
        compose.onNodeWithText("Começar lição de inglês").performScrollTo().performClick()
        compose.onNodeWithText("Como quer estudar agora?").assertIsDisplayed()
        compose.runOnIdle {captureNative(compose.activity,"escolha-de-sessao",dialog=true)}
        compose.onNodeWithText("Só estudar").performClick()
        waitFor {repo.snapshot.value!!.attempts.isNotEmpty() && !model.busy.value}
        val attempt=repo.snapshot.value!!.attempts.first()
        capture("questao")
        repo.bank.resolve(attempt.questionIds).forEachIndexed {index,q->
            val answer=if(index==1) (q.answerIndex+1)%q.options.size else q.answerIndex
            compose.onNodeWithText(q.options[answer],substring=false).performScrollTo().performClick()
            compose.onNodeWithText("Conferir resposta").performClick()
            waitFor {repo.snapshot.value!!.attempts.first().answers.size==index+1 && !model.busy.value}
            if(index<=1) {
                compose.onNodeWithText(if(index==0) "Você acertou!" else "Vamos aprender com esta resposta.").performScrollTo().assertIsDisplayed()
                capture(if(index==0) "correcao-acerto" else "correcao-erro")
            }
            compose.onNodeWithText(if(index==4) "Ver resultado" else "Próxima questão").performClick()
        }
        compose.onNodeWithText("4 de 5").assertIsDisplayed();capture("resultado")
        compose.onNodeWithText("Sua resposta:",substring=true).assertDoesNotExist()
        compose.onNodeWithText("Ver respostas e explicações").performScrollTo().performClick()
        compose.onAllNodesWithText("Sua resposta:",substring=true).assertCountEquals(5)
        capture("resultado-explicacoes")
    }
    private fun waitFor(condition:()->Boolean) {compose.waitUntil(10000) {shadowOf(Looper.getMainLooper()).idle();condition()}}
    private fun capture(name:String) {compose.runOnIdle {captureNative(compose.activity,name)}}
}
