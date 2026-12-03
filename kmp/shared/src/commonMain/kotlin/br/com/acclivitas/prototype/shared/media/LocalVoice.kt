package br.com.acclivitas.prototype.shared.media

enum class VoiceAvailability { AVAILABLE, PERMISSION_REQUIRED, UNAVAILABLE }
data class VoiceSupport(val status: VoiceAvailability, val message: String? = null)

sealed interface RecognitionResult {
    data class FinalTranscript(val text: String, val locale: String) : RecognitionResult
    data class Unavailable(val message: String) : RecognitionResult
}

sealed interface PlaybackResult {
    data object Completed : PlaybackResult
    data class Unavailable(val message: String) : PlaybackResult
}

interface SpeechGateway {
    suspend fun availability(locale: String): VoiceSupport
    suspend fun recognize(locale: String): RecognitionResult
    fun cancel()
    fun close() = cancel()
}

interface TtsGateway {
    suspend fun availability(locale: String): VoiceSupport
    suspend fun speak(text: String, locale: String): PlaybackResult
    fun stop()
    fun close() = stop()
}

object UnavailableSpeechGateway : SpeechGateway {
    override suspend fun availability(locale: String) = VoiceSupport(VoiceAvailability.UNAVAILABLE, "Reconhecimento local indisponível neste ambiente.")
    override suspend fun recognize(locale: String) = RecognitionResult.Unavailable("Use a alternativa escrita; nenhuma fala foi reconhecida.")
    override fun cancel() {}
}

object UnavailableTtsGateway : TtsGateway {
    override suspend fun availability(locale: String) = VoiceSupport(VoiceAvailability.UNAVAILABLE, "Voz local indisponível neste ambiente.")
    override suspend fun speak(text: String, locale: String) = PlaybackResult.Unavailable("Use a alternativa escrita.")
    override fun stop() {}
}
