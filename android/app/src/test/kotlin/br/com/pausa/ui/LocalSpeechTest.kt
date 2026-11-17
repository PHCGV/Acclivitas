package br.com.pausa.ui

import android.content.Context
import android.os.Bundle
import android.os.Looper
import android.speech.SpeechRecognizer
import androidx.test.core.app.ApplicationProvider
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSpeechRecognizer

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="pt-rBR",application=android.app.Application::class)
class LocalSpeechTest {
    private val values=mutableListOf<String>()
    private val statuses=mutableListOf<String>()
    private lateinit var local: LocalSpeech
    @Before fun setup() {
        ShadowSpeechRecognizer.setIsOnDeviceRecognitionAvailable(true)
        local=LocalSpeech(ApplicationProvider.getApplicationContext<Context>(),{values.add(it)},{statuses.add(it)})
    }
    @After fun close(){local.close()}
    private fun startSupported() {
        local.start();shadowOf(Looper.getMainLooper()).idle()
        shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer()).triggerSupportResult(
            android.speech.RecognitionSupport.Builder().addInstalledOnDeviceLanguage("en-US").build())
        shadowOf(Looper.getMainLooper()).idle()
    }
    private fun result(value: String)=Bundle().apply {putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION,arrayListOf(value))}
    @Test fun `only final transcription is emitted once and old recognizer callbacks are ignored`() {
        startSupported()
        val old=shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer())
        old.triggerOnPartialResults(result("partial"));assertTrue(values.isEmpty())
        startSupported()
        old.triggerOnResults(result("old phrase"));assertTrue(values.isEmpty())
        val active=shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer())
        active.triggerOnResults(result("I like English"));active.triggerOnResults(result("duplicate"))
        assertEquals(listOf("I like English"),values)
        assertEquals("en-US",active.lastRecognizerIntent.getStringExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE))
    }
    @Test fun `silence model and microphone errors do not emit an answer and allow retry`() {
        listOf(SpeechRecognizer.ERROR_NO_MATCH,SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS,SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE).forEach { error ->
            startSupported()
            shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer()).triggerOnError(error)
            assertTrue(values.isEmpty());assertTrue(statuses.last().contains("não conta como erro"))
        }
        startSupported()
        shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer()).triggerOnResults(result(""))
        assertTrue(values.isEmpty())
    }
    @Test fun `no local recognizer means typed fallback without a remote recognizer`() {
        ShadowSpeechRecognizer.setIsOnDeviceRecognitionAvailable(false)
        local.start()
        assertTrue(statuses.last().contains("trocar"));assertTrue(values.isEmpty())
    }
    @Test @Config(sdk=[34]) fun `missing local English model offers typed fallback without a model download`() {
        local.start();shadowOf(Looper.getMainLooper()).idle()
        val active=shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer())
        active.triggerSupportError(SpeechRecognizer.ERROR_CANNOT_CHECK_SUPPORT)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(values.isEmpty());assertTrue(statuses.last().contains("trocar"))
        assertNull(active.latestModelDownloadIntent)
    }
}
