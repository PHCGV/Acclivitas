package br.com.pausa.ui

import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import br.com.pausa.MainActivity
import br.com.pausa.PausaApplication
import kotlinx.coroutines.cancel
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="pt-rBR-w411dp-h891dp")
@SQLiteMode(SQLiteMode.Mode.LEGACY)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Version8UiTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private val graph get()=(compose.activity.application as PausaApplication).graph
    @After fun close(){graph.scope.cancel();graph.database.close()}
    @Test fun `approved welcome continues to real language course and first conversation`() {
        val model=ViewModelProvider(compose.activity)[PausaViewModel::class.java]
        compose.waitUntil(10000){shadowOf(Looper.getMainLooper()).idle();graph.repository.snapshot.value!=null}
        compose.onNodeWithText("Uma pausa.\nUm novo começo.").assertExists()
        compose.runOnIdle {captureNative(compose.activity,"v8-boas-vindas")}
        compose.onNodeWithText("Começar a estudar sem monitor").performScrollTo().performClick()
        compose.waitUntil(10000){shadowOf(Looper.getMainLooper()).idle();!model.busy.value&&graph.repository.snapshot.value!!.settings.onboardingCompleted}
        compose.onNodeWithText("Seu mundo,\nmais perto.").assertExists()
        compose.runOnIdle {captureNative(compose.activity,"v8-idiomas")}
        compose.onNodeWithText("Começar lição de inglês").assertIsDisplayed().performClick()
        compose.onNodeWithText("Só estudar").performClick()
        compose.waitUntil(10000){shadowOf(Looper.getMainLooper()).idle();!model.busy.value&&graph.repository.snapshot.value!!.attempts.isNotEmpty()}
        compose.onNodeWithTag("conversation-question").assertExists()
        compose.onNodeWithText("Conferir resposta").assertIsNotEnabled()
        compose.runOnIdle {captureNative(compose.activity,"v8-atividade")}
        val attempt=graph.repository.snapshot.value!!.attempts.first()
        val item=br.com.pausa.data.StudyCodec.readItems(requireNotNull(attempt.itemsJson)).first()
        compose.onNodeWithText(item.options[item.correctIndex],substring=false).performScrollTo().performClick()
        compose.onNodeWithText("Conferir resposta").performClick()
        compose.waitUntil(10000){shadowOf(Looper.getMainLooper()).idle();!model.busy.value&&graph.repository.snapshot.value!!.attempts.first().answers.size==1}
        compose.onNodeWithText("Você acertou!").assertExists()
        compose.onNodeWithText("Próxima questão").assertIsDisplayed()
        compose.runOnIdle {captureNative(compose.activity,"v8-correcao")}
    }
}
