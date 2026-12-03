package br.com.pausa.ui

import android.Manifest
import android.os.Bundle
import android.os.Looper
import android.speech.SpeechRecognizer
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.pausa.MainActivity
import br.com.pausa.PausaApplication
import br.com.pausa.core.*
import br.com.pausa.data.*
import kotlinx.coroutines.cancel
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode
import org.robolectric.shadows.ShadowSpeechRecognizer

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="pt-rBR-w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class VoiceUiTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private val item=StudyItem("course:voice:1",ExerciseKind.SPEAK,"Repita a frase em inglês.","I am fine, thank you.",
        listOf("I am fine, thank you."),explanation="Uma resposta cordial.",speakText="I am fine, thank you.")
    private var answer:StudyAnswer?=null
    private var replacements=0
    @After fun close() {
        val graph=(compose.activity.application as PausaApplication).graph
        graph.scope.cancel();graph.database.close()
    }
    private fun showSpeech(available:Boolean,granted:Boolean) {
        val graph=(compose.activity.application as PausaApplication).graph
        compose.waitUntil(10000) {shadowOf(Looper.getMainLooper()).idle();graph.repository.snapshot.value!=null}
        ShadowSpeechRecognizer.setIsOnDeviceRecognitionAvailable(available)
        if(granted) shadowOf(compose.activity.application).grantPermissions(Manifest.permission.RECORD_AUDIO)
        else shadowOf(compose.activity.application).denyPermissions(Manifest.permission.RECORD_AUDIO)
        compose.runOnIdle {
            compose.activity.setContent {
                var current by remember {mutableStateOf(item)}
                AcclivitasTheme(soundEffects=false) {
                    StudyScreen(AttemptEntity("voice","DEMO","g",listOf(item.id),rewardEligible=false,createdAt=0,
                        source="LESSON",itemsJson=StudyCodec.items(listOf(current))),false,
                        onAnswer={_,value->answer=value},onDone={},onConclude={},onRetry={},
                        onReplaceSpeech={replacements++;current=StudyRules.withoutSpeech(current)})
                }
            }
        }
    }
    @Test fun `record button starts local microphone and transcription waits for confirmation`() {
        showSpeech(available=true,granted=true)
        assertNull(ShadowSpeechRecognizer.getLatestSpeechRecognizer())
        compose.runOnIdle { captureNative(compose.activity, "fala-controles") }
        compose.onNodeWithText("Gravar frase no aparelho").performScrollTo().performClick()
        compose.runOnIdle {
            shadowOf(Looper.getMainLooper()).idle()
            shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer()).triggerSupportResult(
                android.speech.RecognitionSupport.Builder().addInstalledOnDeviceLanguage("en-US").build())
            shadowOf(Looper.getMainLooper()).idle()
            val recognizer=shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer())
            assertEquals("en-US",recognizer.lastRecognizerIntent.getStringExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE))
            recognizer.triggerOnResults(Bundle().apply {putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION,arrayListOf("I'm fine thank you"))})
        }
        compose.onNodeWithText("Frase reconhecida • confira antes de confirmar").performScrollTo().assertIsDisplayed()
        assertNull(answer)
        compose.onNodeWithTag("liva_think").assertExists()
        compose.runOnIdle { captureNative(compose.activity, "fala-transcricao") }
        compose.onNodeWithText("Gravar novamente").performScrollTo().performClick()
        compose.onNodeWithText("Conferir resposta").assertIsNotEnabled()
        compose.runOnIdle {
            val recognizer = shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer())
            recognizer.triggerSupportResult(android.speech.RecognitionSupport.Builder().addInstalledOnDeviceLanguage("en-US").build())
            shadowOf(Looper.getMainLooper()).idle()
            recognizer.triggerOnReadyForSpeech(Bundle())
        }
        compose.onNodeWithTag("liva_speak").assertExists()
        compose.runOnIdle {
            val recognizer = shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer())
            recognizer.triggerOnEndOfSpeech()
            recognizer.triggerOnResults(Bundle().apply {
                putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf("I'm fine thank you"))
            })
        }
        compose.onNodeWithText("Frase reconhecida • confira antes de confirmar").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Conferir resposta").performClick()
        assertEquals(StudyAnswer.Spoken("I'm fine thank you"),answer)
        assertEquals(0,replacements)
    }
    @Test fun `missing microphone permission replaces task before any answer is graded`() {
        showSpeech(available=true,granted=false)
        compose.onNodeWithText("Complete a frase sem microfone: I am fine, thank ____.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Gravar frase no aparelho").assertDoesNotExist()
        compose.onNodeWithText("Conferir resposta").assertIsNotEnabled()
        assertEquals(1,replacements);assertNull(answer)
        compose.runOnIdle {captureNative(compose.activity,"fala-substituida")}
    }
    @Test fun `user who cannot speak can replace task even with an available microphone`() {
        showSpeech(available=true,granted=true)
        compose.onNodeWithText("Não posso falar agora · trocar atividade").performScrollTo().performClick()
        compose.onNodeWithText("Complete a frase sem microfone: I am fine, thank ____.").performScrollTo().assertIsDisplayed()
        assertEquals(1,replacements);assertNull(answer)
    }
}
