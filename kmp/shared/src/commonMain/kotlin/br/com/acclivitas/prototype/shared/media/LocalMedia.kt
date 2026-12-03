package br.com.acclivitas.prototype.shared.media

import androidx.compose.ui.graphics.ImageBitmap

interface LocalMediaGateway {
    suspend fun image(path: String): ImageBitmap?
    suspend fun playAudio(path: String): PlaybackResult
    fun stop()
    fun close() = stop()
}

object UnavailableLocalMediaGateway : LocalMediaGateway {
    override suspend fun image(path: String): ImageBitmap? = null
    override suspend fun playAudio(path: String) = PlaybackResult.Unavailable("Áudio local indisponível neste dispositivo.")
    override fun stop() {}
}
