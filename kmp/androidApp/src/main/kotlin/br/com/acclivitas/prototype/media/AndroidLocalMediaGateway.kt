package br.com.acclivitas.prototype.media

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import br.com.acclivitas.prototype.shared.media.*
import java.io.File
import kotlin.coroutines.resume
import kotlinx.coroutines.*

/** Only app-owned import media. Never opens a URL or a path supplied by HTML. */
class AndroidLocalMediaGateway(context: Context) : LocalMediaGateway {
    private val root = File(context.applicationContext.filesDir, "anki-media").canonicalFile
    private val main = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var pending: CancellableContinuation<PlaybackResult>? = null

    internal fun localFile(path: String): File? {
        if (!path.matches(Regex("anki-media/[0-9a-f]{64}/[a-zA-Z0-9_.-]+"))) return null
        val file = runCatching { File(root.parentFile, path).canonicalFile }.getOrNull() ?: return null
        return file.takeIf { it.path.startsWith(root.path + File.separator) && it.isFile && it.length() in 1..64L * 1024 * 1024 }
    }

    override suspend fun image(path: String): ImageBitmap? = withContext(Dispatchers.IO) {
        val file = localFile(path) ?: return@withContext null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth !in 1..16_384 || bounds.outHeight !in 1..16_384 || bounds.outWidth.toLong() * bounds.outHeight > 64_000_000) return@withContext null
        currentCoroutineContext().ensureActive()
        var sample = 1
        while (bounds.outWidth / sample > 1024 || bounds.outHeight / sample > 1024) sample *= 2
        BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
    }

    override suspend fun playAudio(path: String): PlaybackResult = withContext(Dispatchers.Main.immediate) {
        val file = withContext(Dispatchers.IO) { localFile(path) }
            ?: return@withContext PlaybackResult.Unavailable("Arquivo de áudio ausente ou não suportado.")
        withTimeoutOrNull<PlaybackResult>(60_000) {
            suspendCancellableCoroutine { continuation ->
                stopOnMain()
                pending = continuation
                val local = MediaPlayer()
                player = local
                fun finish(result: PlaybackResult) {
                    if (player !== local) return
                    player = null
                    pending = null
                    local.release()
                    if (continuation.isActive) continuation.resume(result)
                }
                local.setOnPreparedListener { if (player === local) local.start() }
                local.setOnCompletionListener { finish(PlaybackResult.Completed) }
                local.setOnErrorListener { _, _, _ -> finish(PlaybackResult.Unavailable("Não foi possível reproduzir este áudio.")); true }
                continuation.invokeOnCancellation { main.post { if (player === local) stopOnMain() } }
                try { local.setDataSource(file.path); local.prepareAsync() }
                catch (_: Exception) { finish(PlaybackResult.Unavailable("Formato de áudio não suportado.")) }
            }
        } ?: PlaybackResult.Unavailable("O áudio foi interrompido após um minuto.")
    }

    private fun stopOnMain() {
        val old = player
        val oldPending = pending
        player = null; pending = null
        old?.release()
        if (oldPending?.isActive == true) oldPending.resume(PlaybackResult.Unavailable("Reprodução interrompida."))
    }
    override fun stop() { if (Looper.myLooper() == Looper.getMainLooper()) stopOnMain() else main.post { stopOnMain() } }
}
