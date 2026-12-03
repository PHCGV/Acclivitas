package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.media.*
import br.com.acclivitas.prototype.shared.presentation.LivaMotionRuntime
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

internal val LocalSpeechGateway = staticCompositionLocalOf<SpeechGateway> { UnavailableSpeechGateway }
internal val LocalTtsGateway = staticCompositionLocalOf<TtsGateway> { UnavailableTtsGateway }
internal data class VoiceActions(val requestPermission: (() -> Unit)? = null, val permissionRevision: Int = 0)
internal val LocalVoiceActions = staticCompositionLocalOf { VoiceActions() }

@Composable
internal fun LocalVoiceControls(
    item: StudyItem, busy: Boolean, onStartRecognition: () -> Unit,
    onTranscript: (String) -> Unit, onWrittenAlternative: () -> Unit,
    alternativeLabel: String = "Usar alternativa escrita",
) {
    val speech = LocalSpeechGateway.current
    val tts = LocalTtsGateway.current
    val actions = LocalVoiceActions.current
    val motion by LivaMotionRuntime.state.collectAsState()
    val scope = rememberCoroutineScope()
    val locale = item.locale ?: br.com.pausa.core.StudyLanguage.entries.firstOrNull { it.code == item.language }?.locale.orEmpty()
    var speechSupport by remember(item.id) { mutableStateOf(VoiceSupport(VoiceAvailability.UNAVAILABLE)) }
    var ttsSupport by remember(item.id) { mutableStateOf(VoiceSupport(VoiceAvailability.UNAVAILABLE)) }
    var status by remember(item.id) { mutableStateOf<String?>(null) }
    var operating by remember(item.id) { mutableStateOf(false) }
    var job by remember(item.id) { mutableStateOf<Job?>(null) }

    LaunchedEffect(locale, actions.permissionRevision, motion.foreground) {
        if (!motion.foreground) { job?.cancel(); speech.cancel(); tts.stop(); return@LaunchedEffect }
        try {
            speechSupport = speech.availability(locale)
            ttsSupport = tts.availability(locale)
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { status = "Recursos locais indisponíveis. Use a alternativa escrita." }
    }
    DisposableEffect(item.id, item.kind) {
        onDispose { job?.cancel(); speech.cancel(); tts.stop() }
    }
    fun runMedia(record: Boolean) {
        if (operating) return
        operating = true
        status = if (record) "Ouvindo no aparelho…" else "Reproduzindo voz local…"
        if (record) onStartRecognition()
        job = scope.launch {
            try {
                if (record) {
                    val result = speech.recognize(locale)
                    currentCoroutineContext().ensureActive()
                    when (result) {
                        is RecognitionResult.FinalTranscript -> { onTranscript(result.text); status = "Confira a transcrição antes de confirmar. Ela não mede pronúncia ou fluência." }
                        is RecognitionResult.Unavailable -> status = result.message
                    }
                } else {
                    val result = tts.speak(item.speakText ?: item.reference, locale)
                    currentCoroutineContext().ensureActive()
                    status = (result as? PlaybackResult.Unavailable)?.message
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { status = "Recurso local indisponível. Use a alternativa escrita." }
            finally { operating = false }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (ttsSupport.status == VoiceAvailability.AVAILABLE) {
            OutlinedButton(onClick = { runMedia(false) }, enabled = !operating && !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Ouvir no aparelho") }
        } else Text(ttsSupport.message ?: "Verificando voz local…", style = MaterialTheme.typography.bodySmall)
        if (item.kind == ExerciseKind.SPEAK) {
            if (speechSupport.status == VoiceAvailability.PERMISSION_REQUIRED && actions.requestPermission != null) {
                Button(onClick = actions.requestPermission, enabled = !busy && !operating,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Permitir microfone") }
            } else Button(onClick = { runMedia(true) },
                enabled = speechSupport.status == VoiceAvailability.AVAILABLE && !busy && !operating,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Gravar no aparelho") }
        }
        status?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        if (operating) OutlinedButton(onClick = { job?.cancel(); speech.cancel(); tts.stop(); status = "Interrompido." },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Parar") }
        OutlinedButton(onClick = onWrittenAlternative, enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(alternativeLabel) }
    }
}
