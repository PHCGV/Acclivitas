package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import br.com.acclivitas.prototype.shared.presentation.LivaMotionRuntime
import br.com.acclivitas.prototype.shared.presentation.LivaPlayback
import br.com.acclivitas.prototype.shared.presentation.LivaVariant
import br.com.acclivitas.prototype.shared.resources.Res
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.painterResource

@Serializable
private data class LivaClip(val id: String, val variant: String, val frames: Int, val loop: Boolean)
@Serializable
private data class LivaManifest(val fps: Int, val clips: List<LivaClip>)

/** At most three decoded 320px frames per visible player; no whole-clip allocation. */
@OptIn(ExperimentalResourceApi::class)
private class LivaFrameCache {
    private val decoded = linkedMapOf<String, ImageBitmap>()
    suspend fun get(path: String): ImageBitmap = decoded[path] ?: withContext(Dispatchers.Default) {
        Res.readBytes(path).decodeToImageBitmap()
    }.also {
        decoded[path] = it
        while (decoded.size > 3) decoded.remove(decoded.keys.first())
    }
}

@OptIn(ExperimentalResourceApi::class)
@Composable
internal fun AnimatedLivaArtwork(
    pose: LivaPose, modifier: Modifier, variant: LivaVariant, description: String?, eventKey: Any,
) {
    val motion by LivaMotionRuntime.state.collectAsState()
    var visible by remember { mutableStateOf(false) }
    var bitmap by remember(pose, eventKey) { mutableStateOf<ImageBitmap?>(null) }
    var manifest by remember { mutableStateOf<LivaManifest?>(null) }
    val cache = remember(pose, variant) { LivaFrameCache() }
    val clip = manifest?.clips?.firstOrNull { it.id == pose.id && it.variant == variant.persistedValue }
    val playback = remember(pose, eventKey, manifest) {
        clip?.let { LivaPlayback(it.frames, manifest!!.fps, it.loop) }
    }
    val allowed = motion.permitsAnimation(visible)

    LaunchedEffect(Unit) {
        try {
            val loaded = Json { ignoreUnknownKeys = true }.decodeFromString<LivaManifest>(
                Res.readBytes("files/liva/manifest.json").decodeToString())
            require(loaded.fps == 20 && loaded.clips.size == 34 && loaded.clips.all { it.loop == (it.id == "idle") })
            manifest = loaded
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { /* Keep the approved static image when the clip is unavailable. */ }
    }

    LaunchedEffect(allowed, variant, pose, eventKey, playback) {
        bitmap = null
        val player = playback ?: return@LaunchedEffect
        val spec = clip ?: return@LaunchedEffect
        if (!allowed) { player.frame(0, variant.persistedValue, false); return@LaunchedEffect }
        try {
            val started = withFrameNanos { it }
            var previous = -1
            while (true) {
                val elapsed = withFrameNanos { (it - started).coerceAtLeast(0L) / 1_000_000L }
                val frame = player.frame(elapsed, variant.persistedValue, true) ?: break
                if (previous != frame) {
                    bitmap = cache.get("files/liva/${variant.persistedValue}/${spec.id}/${frame.toString().padStart(3, '0')}.png")
                    previous = frame
                }
            }
            bitmap = null
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { bitmap = null }
    }

    val measured = modifier.onGloballyPositioned { coordinates ->
        val bounds = coordinates.boundsInWindow()
        visible = bounds.width > 0 && bounds.height > 0
    }
    val frame = bitmap
    if (frame != null && allowed) Image(frame, description, measured, contentScale = ContentScale.Fit)
    else Image(painterResource(pose.drawableResource(variant)), description, measured, contentScale = ContentScale.Fit)
}
