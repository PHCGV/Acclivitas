package br.com.acclivitas.prototype.shared.media

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Reject remote voices and models that require installation. No download is initiated. */
fun selectOfflineVoice(voices: Set<Voice>?, locale: String): Voice? {
    val language = Locale.forLanguageTag(locale).language
    return voices.orEmpty().filter { it.locale.language == language && !it.isNetworkConnectionRequired && "notInstalled" !in it.features.orEmpty() }
        .sortedWith(compareBy({ if (it.locale.toLanguageTag().equals(locale, true)) 0 else 1 }, { it.name })).firstOrNull()
}

class AndroidTtsGateway(context: Context) : TtsGateway {
    private val context = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val mutex = Mutex()
    private var engine: TextToSpeech? = null
    private var initialized: CompletableDeferred<Boolean>? = null
    private var pending: CancellableContinuation<PlaybackResult>? = null

    private suspend fun ready(): TextToSpeech? {
        if (engine == null) {
            val signal = CompletableDeferred<Boolean>()
            initialized = signal
            engine = TextToSpeech(context) { signal.complete(it == TextToSpeech.SUCCESS) }
        }
        return engine.takeIf { withTimeoutOrNull(5_000) { initialized!!.await() } == true }
    }

    override suspend fun availability(locale: String): VoiceSupport = withContext(Dispatchers.Main.immediate) {
        val tts = ready()
        if (tts != null && selectOfflineVoice(tts.voices, locale) != null) VoiceSupport(VoiceAvailability.AVAILABLE)
        else VoiceSupport(VoiceAvailability.UNAVAILABLE, "Voz local deste idioma ausente. Use a alternativa escrita.")
    }

    override suspend fun speak(text: String, locale: String): PlaybackResult = withContext(Dispatchers.Main.immediate) {
        require(text.isNotBlank() && text.length <= 10_000)
        mutex.withLock {
            val tts = ready() ?: return@withLock PlaybackResult.Unavailable("Serviço de voz local indisponível.")
            val voice = selectOfflineVoice(tts.voices, locale) ?: return@withLock PlaybackResult.Unavailable("Voz local deste idioma ausente.")
            if (tts.setVoice(voice) != TextToSpeech.SUCCESS) return@withLock PlaybackResult.Unavailable("Voz local indisponível.")
            withTimeoutOrNull<PlaybackResult>(60_000) {
                suspendCancellableCoroutine<PlaybackResult> { continuation ->
                    val id = UUID.randomUUID().toString()
                    pending = continuation
                    fun finish(result: PlaybackResult) {
                        main.post { if (pending === continuation) { pending = null; if (continuation.isActive) continuation.resume(result) } }
                    }
                    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) { if (utteranceId == id) finish(PlaybackResult.Completed) }
                        @Deprecated("Platform callback")
                        override fun onError(utteranceId: String?) { if (utteranceId == id) finish(PlaybackResult.Unavailable("Não foi possível reproduzir a voz local.")) }
                    })
                    continuation.invokeOnCancellation { main.post { if (pending === continuation) { pending = null; tts.stop() } } }
                    if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) {
                        finish(PlaybackResult.Unavailable("Não foi possível reproduzir a voz local."))
                    }
                }
            } ?: PlaybackResult.Unavailable("A reprodução local demorou demais. Use a alternativa escrita.")
        }
    }

    override fun stop() {
        main.post { val previous = pending; pending = null; previous?.cancel(); engine?.stop() }
    }

    override fun close() {
        main.post { val previous = pending; pending = null; previous?.cancel(); engine?.stop(); engine?.shutdown(); engine = null; initialized = null }
    }
}
