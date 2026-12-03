package br.com.acclivitas.prototype.shared.media

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Never instantiates the default recognizer, which can use a remote service. Audio is not saved. */
class AndroidSpeechGateway(context: Context) : SpeechGateway {
    private val context = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var pending: CancellableContinuation<RecognitionResult>? = null

    override suspend fun availability(locale: String): VoiceSupport = withContext(Dispatchers.Main.immediate) {
        when {
            Build.VERSION.SDK_INT < 31 -> VoiceSupport(VoiceAvailability.UNAVAILABLE, "Reconhecimento garantidamente local requer Android 12 ou superior.")
            !runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false) ->
                VoiceSupport(VoiceAvailability.UNAVAILABLE, "Serviço de reconhecimento local indisponível.")
            context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED ->
                VoiceSupport(VoiceAvailability.PERMISSION_REQUIRED, "Autorize o microfone para gravar no aparelho.")
            else -> VoiceSupport(VoiceAvailability.AVAILABLE)
        }
    }

    override suspend fun recognize(locale: String): RecognitionResult = withContext(Dispatchers.Main.immediate) {
        val support = availability(locale)
        if (support.status != VoiceAvailability.AVAILABLE) return@withContext RecognitionResult.Unavailable(support.message ?: "Microfone local indisponível.")
        if (pending != null) return@withContext RecognitionResult.Unavailable("Já há uma gravação em andamento.")
        withTimeoutOrNull<RecognitionResult>(30_000) {
            suspendCancellableCoroutine<RecognitionResult> { continuation ->
                val service = try { SpeechRecognizer.createOnDeviceSpeechRecognizer(context) }
                catch (_: RuntimeException) { continuation.resume(RecognitionResult.Unavailable("Não foi possível iniciar a gravação local.")); return@suspendCancellableCoroutine }
                recognizer = service
                pending = continuation
                var selectedLocale = locale
                fun finish(result: RecognitionResult) {
                    if (pending !== continuation) return
                    pending = null
                    recognizer = null
                    runCatching { service.destroy() }
                    if (continuation.isActive) continuation.resume(result)
                }
                service.setRecognitionListener(object : RecognitionListener {
                    override fun onResults(results: Bundle?) {
                        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty().trim()
                        finish(if (text.isEmpty() || text.length > 10_000) RecognitionResult.Unavailable("Nenhuma frase válida foi reconhecida.")
                            else RecognitionResult.FinalTranscript(text, selectedLocale))
                    }
                    override fun onError(error: Int) = finish(RecognitionResult.Unavailable("Não foi possível reconhecer a frase. Tente novamente ou use a alternativa escrita; isso não conta como erro."))
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
                continuation.invokeOnCancellation {
                    main.post { if (pending === continuation) { pending = null; recognizer = null; runCatching { service.cancel(); service.destroy() } } }
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
                    .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                    .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                fun start() {
                    if (pending !== continuation || !continuation.isActive) return
                    try { service.startListening(intent) }
                    catch (_: RuntimeException) { finish(RecognitionResult.Unavailable("Não foi possível iniciar o microfone local.")) }
                }
                if (Build.VERSION.SDK_INT >= 33) {
                    try {
                        service.checkRecognitionSupport(intent, context.mainExecutor, object : RecognitionSupportCallback {
                            override fun onSupportResult(support: RecognitionSupport) {
                                if (pending !== continuation) return
                                val language = Locale.forLanguageTag(locale).language
                                val installed = support.installedOnDeviceLanguages.filter { Locale.forLanguageTag(it.replace('_', '-')).language == language }
                                val selected = installed.firstOrNull { it.equals(locale, true) } ?: installed.sorted().firstOrNull()
                                if (selected == null) finish(RecognitionResult.Unavailable("Modelo local deste idioma ausente. Nenhum download foi iniciado."))
                                else { selectedLocale = selected; intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, selected); start() }
                            }
                            override fun onError(error: Int) = finish(RecognitionResult.Unavailable("Não foi possível confirmar o modelo local. Use a alternativa escrita."))
                        })
                    } catch (_: RuntimeException) { finish(RecognitionResult.Unavailable("Verificação do reconhecimento local indisponível.")) }
                } else start()
            }
        } ?: RecognitionResult.Unavailable("A gravação local demorou demais. Tente novamente ou use a alternativa escrita.")
    }

    override fun cancel() {
        main.post {
            val continuation = pending
            val service = recognizer
            pending = null
            recognizer = null
            continuation?.cancel()
            runCatching { service?.cancel(); service?.destroy() }
        }
    }
}
