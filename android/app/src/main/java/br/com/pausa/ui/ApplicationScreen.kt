package br.com.pausa.ui

import br.com.pausa.R

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.pausa.data.*
import br.com.pausa.core.StudyLanguage
import org.json.JSONArray

@Composable internal fun ApplicationScreen(record:ApplicationRecordEntity,busy:Boolean,settings:SettingsEntity,
    onSave:(String,String,List<Int>,Boolean)->Unit,onBack:()->Unit) {
    val task=remember(record.taskJson) {ApplicationTask.read(record.taskJson)}
    val complete=record.completedAt!=null
    var response by rememberSaveable(record.id) {mutableStateOf(record.response)}
    var modality by rememberSaveable(record.id) {mutableStateOf(record.modality)}
    var ratings by rememberSaveable(record.id) {mutableStateOf(StudyCodec.strings(JSONArray(record.ratingsJson)).map {it.toInt()})}
    fun leave() {if(complete) onBack() else onSave(response,modality,ratings,false)}
    BackHandler {if(!busy) leave()}
    Page {
        Eyebrow("${studyLanguageName(task.language)} · ${task.level} · produção aberta",Blue)
        Text(task.title,style=MaterialTheme.typography.headlineLarge)
        Text(task.objective,color=Muted)
        Text(task.prompt,style=if(task.prompt.length>180) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleLarge)
        Text(appString(R.string.ui_optional_practice_self_assessment_no_bonus_responses),color=Muted)
        if(task.modality=="SPEECH" && !complete && settings.offerSpeaking) {
            OpenRecording(task.language,task.locale,busy,onText={response=it;modality="SPEECH"},onWritten={modality="TEXT"})
        }
        OutlinedTextField(value=response,onValueChange={response=it.take(10_000);modality="TEXT"},
            enabled=!complete && !busy,label={Text(if(modality=="SPEECH") appString(R.string.ui_reviewed_transcription) else appString(R.string.ui_your_written_response))},
            modifier=Modifier.fillMaxWidth(),minLines=4)
        Text(if(modality=="SPEECH") appString(R.string.ui_evidence_recognized_and_reviewed_text_pronunciation_is) else appString(R.string.ui_evidence_written_response),color=Muted)
        var showExample by rememberSaveable(record.id) {mutableStateOf(complete)}
        TextButton(onClick={showExample=!showExample}) {Text(appString(R.string.ui_show_example_and_criteria))}
        if(showExample) Panel {Text(appString(R.string.ui_one_possible_answer));Text(task.example);Text(appString(R.string.ui_compare_your_response_with_the_criteria_there),color=Muted)}
        val labels=listOf("A trabalhar","Parcial","Atendido")
        task.rubric.forEachIndexed { index,criterion ->
            Text(criterion,style=MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                labels.forEachIndexed { value,label ->
                    FilterChip(selected=ratings[index]==value,onClick={ratings=ratings.toMutableList().also {it[index]=value}},
                        enabled=!complete && !busy,label={Text(label)})
                }
            }
        }
        if(!complete) {
            Button(onClick={onSave(response,modality,ratings,true)},enabled=!busy && response.isNotBlank() && ratings.all {it>=0},modifier=Modifier.fillMaxWidth()) {Text(appString(R.string.ui_finish_self_assessment))}
            OutlinedButton(onClick={leave()},enabled=!busy,modifier=Modifier.fillMaxWidth()) {Text(appString(R.string.ui_save_draft_and_go_back))}
        } else TextButton(onClick=onBack) {Text(appString(R.string.ui_back_to_the_course))}
        var showSources by rememberSaveable(record.id) {mutableStateOf(false)}
        TextButton(onClick={showSources=!showSources}) {Text(appString(R.string.ui_sources_and_activity_version))}
        if(showSources) {Text(task.version,color=Muted);task.references.forEach {Text(it,color=Muted)}}
    }
}

@Composable private fun OpenRecording(language:String,locale:String,busy:Boolean,onText:(String)->Unit,onWritten:()->Unit) {
    val context=LocalContext.current
    val owner=LocalLifecycleOwner.current
    val resources = appResources()
    val noMicrophone = appString(R.string.label_the_microphone_is_unavailable_you_can_write)
    val currentText by rememberUpdatedState(onText)
    val currentWritten by rememberUpdatedState(onWritten)
    var status by remember {mutableStateOf("")}
    var state by remember {mutableStateOf(VoiceState.IDLE)}
    val sounds=LocalUiSounds.current
    val speech=remember(language,locale,resources) {LocalSpeech(context,{currentText(it)},{status=it},{state=it},language,locale,resources)}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {granted ->
        if(granted) speech.start() else {status=noMicrophone;currentWritten()}
    }
    LaunchedEffect(state) {if(state==VoiceState.UNAVAILABLE) currentWritten()}
    DisposableEffect(speech,owner) {
        val observer=LifecycleEventObserver {_,event->if(event==Lifecycle.Event.ON_STOP) speech.close()}
        owner.lifecycle.addObserver(observer)
        onDispose {owner.lifecycle.removeObserver(observer);speech.close()}
    }
    DisposableEffect(state,sounds) {
        sounds?.duringVoice(state in setOf(VoiceState.RECORDING,VoiceState.PROCESSING))
        onDispose {sounds?.duringVoice(false)}
    }
    OutlinedButton(onClick={
        if(ContextCompat.checkSelfPermission(context,Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED) speech.start()
        else permission.launch(Manifest.permission.RECORD_AUDIO)
    },enabled=!busy && state !in setOf(VoiceState.RECORDING,VoiceState.PROCESSING)) {Text(appString(R.string.ui_speak_and_review_the_on_device_transcription))}
    if(state in setOf(VoiceState.RECORDING,VoiceState.PROCESSING)) TextButton(onClick={speech.close();state=VoiceState.IDLE;currentWritten()}) {Text(appString(R.string.ui_stop_and_write))}
    if(status.isNotBlank()) Text(status,color=Muted)
}
