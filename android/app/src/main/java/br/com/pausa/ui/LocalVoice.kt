package br.com.pausa.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.*
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Locale
import br.com.pausa.R

internal enum class VoiceState { IDLE, PLAYING, RECORDING, PROCESSING, TRANSCRIPT, UNAVAILABLE }

/** Never creates the default (possibly remote) recognizer. Audio is not persisted. */
internal class LocalSpeech(private val context: android.content.Context, private val onText: (String)->Unit,
    private val onStatus: (String)->Unit, private val onState: (VoiceState)->Unit = {},
    private val language:String="en",private val localeTag:String?=null,
    private val resources: Resources = context.resources) : RecognitionListener {
    private fun text(id: Int, vararg args: Any): String = resources.getString(id, *args)
    private var recognizer: SpeechRecognizer?=null
    private var accepting=false
    private fun unavailable(message: String) { onState(VoiceState.UNAVAILABLE); onStatus(message) }
    fun start() {
        close()
        if(Build.VERSION.SDK_INT<31 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            unavailable(text(R.string.voice_unavailable));return
        }
        try {
            val service=SpeechRecognizer.createOnDeviceSpeechRecognizer(context);recognizer=service
            service.setRecognitionListener(object: RecognitionListener by this {
                override fun onResults(results: Bundle?) {if(recognizer===service) this@LocalSpeech.onResults(results)}
                override fun onError(error: Int) {if(recognizer===service) this@LocalSpeech.onError(error)}
                override fun onEndOfSpeech() {if(recognizer===service) this@LocalSpeech.onEndOfSpeech()}
            })
            val intent=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE,localeTag ?: defaultVoiceLocale(language))
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false)
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true)
            if(Build.VERSION.SDK_INT>=33) service.checkRecognitionSupport(intent,context.mainExecutor,object: RecognitionSupportCallback {
                override fun onSupportResult(support: RecognitionSupport) {
                    if(recognizer!==service) return
                    val installed=support.installedOnDeviceLanguages.map {it.replace('_','-')}.filter {Locale.forLanguageTag(it).language==language}
                    val selected=installed.firstOrNull {it.equals(localeTag,true)} ?: installed.sorted().firstOrNull()
                    if(selected!=null) {intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE,selected);listen(service,intent)}
                    else unavailable(text(R.string.voice_model_missing))
                }
                override fun onError(error: Int) { if(recognizer===service) unavailable(text(R.string.voice_support_unknown)) }
            }) else listen(service,intent)
        } catch(_: Exception) { unavailable(text(R.string.voice_mic_start_failed));close() }
    }
    private fun listen(service: SpeechRecognizer,intent: Intent) {
        accepting=true;onStatus(text(R.string.voice_listening))
        try { onState(VoiceState.RECORDING);service.startListening(intent) } catch(_: Exception) { accepting=false;unavailable(text(R.string.voice_recording_unavailable)) }
    }
    fun close() { accepting=false;val old=recognizer;recognizer=null;runCatching {old?.cancel()};runCatching {old?.destroy()} }
    override fun onResults(results: Bundle?) {
        if(!accepting) return
        accepting=false
        val value=results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
        if(value.isBlank()) unavailable(text(R.string.voice_no_recognition))
        else {onState(VoiceState.TRANSCRIPT);onText(value);onStatus(text(R.string.voice_review_transcript))}
    }
    override fun onError(error: Int) { if(!accepting) return;accepting=false;unavailable(text(R.string.voice_recognition_error, error)) }
    override fun onReadyForSpeech(params: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) {}
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() { onState(VoiceState.PROCESSING);onStatus(text(R.string.voice_processing)) }
    override fun onPartialResults(partialResults: Bundle?) {}
    override fun onEvent(eventType: Int,params: Bundle?) {}
}

@Composable internal fun LocalVoice(reference: String, allowRecording: Boolean,onTranscript: (String)->Unit,onFallback: ()->Unit,onAvailability: (Boolean)->Unit = {},onState: (VoiceState)->Unit = {},language:String="en",localeTag:String?=null) {
    val context=LocalContext.current
    val owner=LocalLifecycleOwner.current
    val resources = appResources()
    val voiceLocale = Locale.forLanguageTag(LocalMainLanguage.current.tag)
    val languageName = studyLanguageName(language)
    val noMicrophone = appString(R.string.voice_permission_denied)
    val preferredTag=localeTag ?: defaultVoiceLocale(language)
    val currentTranscript by rememberUpdatedState(onTranscript)
    val currentState by rememberUpdatedState(onState)
    var status by remember(reference,language) { mutableStateOf("") }
    var voiceReady by remember(language,localeTag) { mutableStateOf(false) }
    var voiceChecked by remember(language,localeTag) {mutableStateOf(false)}
    var voiceName by remember(language,localeTag) {mutableStateOf("")}
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    val speech=remember(language,localeTag,resources) { LocalSpeech(context,{currentTranscript(it)},{status=it},{currentState(it)},language,localeTag,resources) }
    LaunchedEffect(voiceReady,voiceChecked) {if(voiceChecked) onAvailability(voiceReady)}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if(granted) {currentState(VoiceState.RECORDING);speech.start()} else {status=noMicrophone;onFallback();currentState(VoiceState.UNAVAILABLE)}
    }
    DisposableEffect(language,localeTag,resources) {
        var active=true
        val engine=TextToSpeech(context) { code -> Handler(Looper.getMainLooper()).post {
            if(!active) return@post
            if(code==TextToSpeech.SUCCESS) {
                val voice=tts?.voices?.filter { it.locale.language==language && !it.isNetworkConnectionRequired }?.sortedWith(compareBy({if(it.locale.toLanguageTag().equals(preferredTag,true)) 0 else 1},{it.locale.toLanguageTag()}))?.firstOrNull()
                if(voice!=null) { voiceReady=tts?.setVoice(voice)==TextToSpeech.SUCCESS;voiceName=voice.locale.getDisplayName(voiceLocale) }
            }
            voiceChecked=true
            if(!voiceReady) currentState(VoiceState.UNAVAILABLE)
        } }
        tts=engine
        engine.setOnUtteranceProgressListener(object: android.speech.tts.UtteranceProgressListener() {
            override fun onStart(id: String?) {Handler(Looper.getMainLooper()).post {if(active) currentState(VoiceState.PLAYING)}}
            override fun onDone(id: String?) {Handler(Looper.getMainLooper()).post {if(active) currentState(VoiceState.IDLE)}}
            @Deprecated("Platform callback") override fun onError(id: String?) {Handler(Looper.getMainLooper()).post {if(active) {voiceReady=false;currentState(VoiceState.UNAVAILABLE)}}}
        })
        val observer=LifecycleEventObserver { _,event -> if(event==Lifecycle.Event.ON_STOP) {engine.stop();speech.close()} }
        owner.lifecycle.addObserver(observer)
        onDispose { active=false;owner.lifecycle.removeObserver(observer);speech.close();engine.stop();engine.shutdown();tts=null }
    }
    DisposableEffect(reference,allowRecording,language,localeTag) { onDispose {speech.close();tts?.stop()} }
    if(voiceReady) OutlinedButton(onClick={currentState(VoiceState.PLAYING);tts?.speak(reference,TextToSpeech.QUEUE_FLUSH,null,"pausa-reference")}) { Text(appString(R.string.voice_play_reference)) }
    else Text(if(voiceChecked) appString(R.string.voice_offline_unavailable, languageName) else appString(R.string.voice_preparing),color=Muted)
    if(voiceReady) Text(appString(R.string.voice_name, voiceName),color=Muted)
    if(allowRecording || voiceChecked && !voiceReady) Text(reference)
    if(allowRecording) {
        OutlinedButton(onClick={
            if(ContextCompat.checkSelfPermission(context,Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED) {currentState(VoiceState.RECORDING);speech.start()}
            else permission.launch(Manifest.permission.RECORD_AUDIO)
        }) {Text(appString(R.string.voice_record))}
        if(status.isNotBlank()) Text(status,color=Muted)
    }
}

private fun defaultVoiceLocale(language: String): String = when (language) {
    "pt" -> "pt-BR"
    "es" -> "es-ES"
    else -> "en-US"
}
