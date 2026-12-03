package br.com.pausa.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.*
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlin.math.sin
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Locale
import br.com.pausa.core.StudyLanguage

internal enum class VoiceState { IDLE, PREPARING, PLAYING, RECORDING, PROCESSING, TRANSCRIPT, UNAVAILABLE }

/** Never creates the default (possibly remote) recognizer. Audio is not persisted. */
internal class LocalSpeech(private val context: android.content.Context, private val onText: (String)->Unit,
    private val onStatus: (String)->Unit, private val onState: (VoiceState)->Unit = {},
    private val language:String="en",private val localeTag:String?=null) : RecognitionListener {
    private var recognizer: SpeechRecognizer?=null
    private var accepting=false
    private fun unavailable(message: String) { onState(VoiceState.UNAVAILABLE); onStatus(message) }
    fun start() {
        close()
        onState(VoiceState.PREPARING)
        onStatus("Preparando microfone…")
        if(Build.VERSION.SDK_INT<31 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            unavailable("Reconhecimento local indisponível. Vamos trocar a atividade.");return
        }
        try {
            val service=SpeechRecognizer.createOnDeviceSpeechRecognizer(context);recognizer=service
            service.setRecognitionListener(object: RecognitionListener by this {
                override fun onResults(results: Bundle?) {if(recognizer===service) this@LocalSpeech.onResults(results)}
                override fun onError(error: Int) {if(recognizer===service) this@LocalSpeech.onError(error)}
                override fun onReadyForSpeech(params: Bundle?) {if(recognizer===service) this@LocalSpeech.onReadyForSpeech(params)}
                override fun onEndOfSpeech() {if(recognizer===service) this@LocalSpeech.onEndOfSpeech()}
            })
            val intent=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE,localeTag ?: StudyLanguage.from(language).locale)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false)
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true)
            if(Build.VERSION.SDK_INT>=33) service.checkRecognitionSupport(intent,context.mainExecutor,object: RecognitionSupportCallback {
                override fun onSupportResult(support: RecognitionSupport) {
                    if(recognizer!==service) return
                    val installed=support.installedOnDeviceLanguages.map {it.replace('_','-')}.filter {Locale.forLanguageTag(it).language==language}
                    val selected=installed.firstOrNull {it.equals(localeTag,true)} ?: installed.sorted().firstOrNull()
                    if(selected!=null) {intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE,selected);listen(service,intent)}
                    else unavailable("Modelo local de ${StudyLanguage.from(language).label.lowercase()} ausente. Vamos trocar a atividade; nenhum download será iniciado.")
                }
                override fun onError(error: Int) { if(recognizer===service) unavailable("Não foi possível confirmar o suporte local ao ${StudyLanguage.from(language).label.lowercase()}. Vamos trocar a atividade.") }
            }) else listen(service,intent)
        } catch(_: Exception) { unavailable("Não foi possível iniciar o microfone local. Vamos trocar a atividade.");close() }
    }
    private fun listen(service: SpeechRecognizer,intent: Intent) {
        accepting=true
        try { service.startListening(intent) } catch(_: Exception) { accepting=false;unavailable("Gravação indisponível. Vamos trocar a atividade.") }
    }
    fun close() { accepting=false;val old=recognizer;recognizer=null;runCatching {old?.cancel()};runCatching {old?.destroy()} }
    override fun onResults(results: Bundle?) {
        if(!accepting) return
        accepting=false
        val value=results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
        if(value.isBlank()) unavailable("Nenhuma frase reconhecida. Vamos trocar a atividade.")
        else {onState(VoiceState.TRANSCRIPT);onText(value);onStatus("Confira o que foi entendido. Você pode gravar novamente antes de confirmar.")}
    }
    override fun onError(error: Int) { if(!accepting) return;accepting=false;unavailable("Não foi possível reconhecer a frase (código $error). Vamos trocar a atividade; isso não conta como erro.") }
    override fun onReadyForSpeech(params: Bundle?) {
        if(accepting) {
            onState(VoiceState.RECORDING)
            onStatus("Ouvindo… fale em ${StudyLanguage.from(language).label.lowercase()}.")
        }
    }
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) {}
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() { onState(VoiceState.PROCESSING);onStatus("Processando no aparelho…") }
    override fun onPartialResults(partialResults: Bundle?) {}
    override fun onEvent(eventType: Int,params: Bundle?) {}
}

@Composable internal fun LocalVoice(reference: String, allowRecording: Boolean,onTranscript: (String)->Unit,onFallback: ()->Unit,onAvailability: (Boolean)->Unit = {},onState: (VoiceState)->Unit = {},language:String="en",localeTag:String?=null) {
    val context=LocalContext.current
    val owner=LocalLifecycleOwner.current
    val preferredTag=localeTag ?: StudyLanguage.from(language).locale
    val currentTranscript by rememberUpdatedState(onTranscript)
    val currentState by rememberUpdatedState(onState)
    var voiceState by remember(reference,language,localeTag) { mutableStateOf(VoiceState.IDLE) }
    var starting by remember(reference,language,localeTag) { mutableStateOf(false) }
    val updateState: (VoiceState) -> Unit = {
        starting = false
        voiceState = it
        currentState(it)
    }
    var status by remember(reference,language) { mutableStateOf("") }
    var voiceReady by remember(reference,language,localeTag) { mutableStateOf(false) }
    var voiceChecked by remember(reference,language,localeTag) {mutableStateOf(false)}
    var voiceName by remember(reference,language,localeTag) {mutableStateOf("")}
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    val speech=remember(reference,language,localeTag) { LocalSpeech(context,{currentTranscript(it)},{status=it},updateState,language,localeTag) }
    LaunchedEffect(voiceReady,voiceChecked) {if(voiceChecked) onAvailability(voiceReady)}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if(granted) speech.start() else {status="Microfone não autorizado. Vamos trocar a atividade; isso não conta como erro.";updateState(VoiceState.IDLE);onFallback()}
    }
    DisposableEffect(reference,language,localeTag) {
        var active=true
        val engine=TextToSpeech(context) { code -> Handler(Looper.getMainLooper()).post {
            if(!active) return@post
            if(code==TextToSpeech.SUCCESS) {
                val voice=tts?.voices?.filter { it.locale.language==language && !it.isNetworkConnectionRequired }?.sortedWith(compareBy({if(it.locale.toLanguageTag().equals(preferredTag,true)) 0 else 1},{it.locale.toLanguageTag()}))?.firstOrNull()
                if(voice!=null) { voiceReady=tts?.setVoice(voice)==TextToSpeech.SUCCESS;voiceName=voice.locale.getDisplayName(Locale.forLanguageTag("pt-BR")) }
            }
            voiceChecked=true
            if(!voiceReady && !allowRecording) updateState(VoiceState.UNAVAILABLE)
        } }
        tts=engine
        engine.setOnUtteranceProgressListener(object: android.speech.tts.UtteranceProgressListener() {
            override fun onStart(id: String?) {Handler(Looper.getMainLooper()).post {if(active) updateState(VoiceState.PLAYING)}}
            override fun onDone(id: String?) {Handler(Looper.getMainLooper()).post {if(active) updateState(VoiceState.IDLE)}}
            @Deprecated("Platform callback") override fun onError(id: String?) {Handler(Looper.getMainLooper()).post {if(active) {voiceReady=false;updateState(if(allowRecording) VoiceState.IDLE else VoiceState.UNAVAILABLE)}}}
        })
        val observer=LifecycleEventObserver { _,event -> if(event==Lifecycle.Event.ON_STOP) {engine.stop();speech.close();updateState(VoiceState.IDLE);status=""} }
        owner.lifecycle.addObserver(observer)
        onDispose { active=false;owner.lifecycle.removeObserver(observer);speech.close();engine.stop();engine.shutdown();tts=null }
    }
    val activeAudio = voiceState == VoiceState.PLAYING || voiceState == VoiceState.RECORDING
    val busyAudio = activeAudio || voiceState in setOf(VoiceState.PREPARING, VoiceState.PROCESSING) || starting
    if (voiceReady || allowRecording) Panel {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AudioWave(activeAudio)
            if (voiceReady) {
                Text("Voz local: $voiceName", color = Muted)
                OutlinedButton(enabled = !busyAudio, onClick = {
                    starting = true
                    if (tts?.speak(reference, TextToSpeech.QUEUE_FLUSH, null, "pausa-reference") != TextToSpeech.SUCCESS) {
                        voiceReady = false
                        updateState(if (allowRecording) VoiceState.IDLE else VoiceState.UNAVAILABLE)
                    }
                }) {
                    MotionIcon(MotionGlyph.PLAY, active = voiceState == VoiceState.PLAYING)
                    Spacer(Modifier.width(8.dp))
                    Text(if (voiceState == VoiceState.PLAYING) "Reproduzindo…" else "Ouvir referência offline")
                }
            }
            if (allowRecording) {
                Text(reference, style = MaterialTheme.typography.titleMedium)
                Button(enabled = !busyAudio, onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        speech.start()
                    } else permission.launch(Manifest.permission.RECORD_AUDIO)
                }) {
                    MotionIcon(MotionGlyph.MICROPHONE, active = voiceState == VoiceState.RECORDING)
                    Spacer(Modifier.width(8.dp))
                    Text(if (voiceState == VoiceState.TRANSCRIPT) "Gravar novamente" else "Gravar frase no aparelho")
                }
                if (status.isNotBlank()) Text(status, color = Muted)
            }
        }
    }
    if (!voiceReady) {
        Text(if (voiceChecked) "Voz offline de ${StudyLanguage.from(language).label.lowercase()} indisponível. Use a referência escrita."
            else "Preparando voz local…", color = Muted)
        if (voiceChecked && !allowRecording) Text(reference)
    }
}

@Composable
private fun AudioWave(active: Boolean) {
    val phase = if (active && !LocalReducedMotion.current) {
        val wave by rememberInfiniteTransition(label = "áudio").animateFloat(
            0f, (2 * Math.PI).toFloat(), infiniteRepeatable(tween(800, easing = LinearEasing)), label = "ondas",
        )
        wave
    } else 0f
    val color = if (active) Blue else Muted
    Canvas(Modifier.width(100.dp).height(32.dp)) {
        repeat(9) { index ->
            val x = size.width * (index + 1) / 10f
            val height = size.height * if (active) (.25f + .6f * (1 + sin(phase + index)) / 2) else .18f
            drawLine(color, Offset(x, (size.height - height) / 2), Offset(x, (size.height + height) / 2),
                strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}
