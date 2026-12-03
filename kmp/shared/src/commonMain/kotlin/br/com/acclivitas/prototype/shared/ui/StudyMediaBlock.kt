package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.media.*
import br.com.pausa.core.StudyMedia
import kotlinx.coroutines.launch

internal val LocalStudyMedia = staticCompositionLocalOf<LocalMediaGateway> { UnavailableLocalMediaGateway }

@Composable
internal fun StudyMediaBlock(media: List<StudyMedia>, side: String) {
    val gateway = LocalStudyMedia.current
    val scope = rememberCoroutineScope()
    var message by remember(media, side) { mutableStateOf<String?>(null) }
    var playing by remember(media, side) { mutableStateOf(false) }
    DisposableEffect(media, side, gateway) { onDispose { gateway.stop() } }
    media.filter { it.side == side }.take(8).forEach { asset ->
        key(asset.path) {
            if (asset.kind == "image") {
                var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }
                var loaded by remember { mutableStateOf(false) }
                LaunchedEffect(asset.path, gateway) {
                    bitmap = gateway.image(asset.path)
                    loaded = true
                }
                val image = bitmap
                if (image != null) Image(image, "Imagem do ${if (side == "front") "enunciado" else "verso"}",
                    modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp), contentScale = ContentScale.Fit)
                else if (loaded) Text("Imagem local indisponível.", color = LocalAcclivitasTokens.current.muted)
            } else if (asset.kind == "audio") {
                OutlinedButton(onClick = {
                    if (playing) gateway.stop() else scope.launch {
                        playing = true
                        try {
                            val result = gateway.playAudio(asset.path)
                            message = (result as? PlaybackResult.Unavailable)?.message
                        } finally { playing = false }
                    }
                }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(if (playing) "Parar áudio do card" else "Ouvir áudio do card") }
            }
        }
    }
    message?.let { Text(it, color = LocalAcclivitasTokens.current.muted) }
}
