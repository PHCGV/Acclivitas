package br.com.pausa.ui

import br.com.pausa.R

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.pausa.data.StudySnapshot

internal fun localSpeechAvailable(context:Context)=Build.VERSION.SDK_INT>=31 && runCatching {SpeechRecognizer.isOnDeviceRecognitionAvailable(context)}.getOrDefault(false)
internal fun microphoneGranted(context:Context)=ContextCompat.checkSelfPermission(context,Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED

@Composable internal fun SessionStartDialog(requestKey:String,state:StudySnapshot,busy:Boolean,onDismiss:()->Unit,onStart:(Boolean,Boolean)->Unit) {
    val context=LocalContext.current
    val lifecycle=LocalLifecycleOwner.current
    var granted by remember {mutableStateOf(microphoneGranted(context))}
    val available=remember {localSpeechAvailable(context)}
    var canSpeak by rememberSaveable(requestKey) {mutableStateOf(state.settings.offerSpeaking)}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {granted=it}
    DisposableEffect(lifecycle) {
        val observer=LifecycleEventObserver {_,event->if(event==Lifecycle.Event.ON_RESUME) granted=microphoneGranted(context)}
        lifecycle.lifecycle.addObserver(observer);onDispose {lifecycle.lifecycle.removeObserver(observer)}
    }
    val canSpeakLabel = appString(R.string.ui_i_can_speak_now)
    val capped=state.current.rewardCount>=6
    AlertDialog(onDismissRequest=onDismiss,title={Text(appString(R.string.ui_how_would_you_like_to_study_now))},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Text(appString(R.string.ui_your_progress_is_always_saved_choose_whether))
            Text(if(capped) appString(R.string.ui_you_have_used_all_six_bonuses_for)
                else "Com cinco atividades e pelo menos quatro resultados positivos, ganhe ${if(state.current.profile=="DEMO") "30 segundos" else "5 minutos"}, mesmo se já tiver saldo.")
            Text(appString(R.string.ui_earning_a_bonus_does_not_end_focus),color=Muted)
            Row {Checkbox(checked=canSpeak,onCheckedChange={canSpeak=it},enabled=state.settings.offerSpeaking && !busy,modifier=Modifier.semantics {contentDescription=canSpeakLabel})
                Text(appString(R.string.ui_i_can_speak_now),Modifier.padding(top=12.dp))}
            if(!canSpeak || !state.settings.offerSpeaking) Text(appString(R.string.ui_speaking_activities_will_become_fill_in_the),color=Muted)
            else if(!available) Text(appString(R.string.ui_on_device_recognition_is_unavailable_you_can),color=Muted)
            else if(!granted) {
                Text(appString(R.string.ui_the_microphone_is_off_you_can_enable),color=Muted)
                OutlinedButton(onClick={permission.launch(Manifest.permission.RECORD_AUDIO)},enabled=!busy) {Text(appString(R.string.ui_enable_microphone))}
            } else Text(appString(R.string.ui_microphone_enabled_recording_starts_when_you_tap),color=Muted)
        }
    },confirmButton={Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Button(onClick={onStart(true,canSpeak && granted && available)},enabled=!busy && !capped,modifier=Modifier.fillMaxWidth()) {Text(appString(R.string.ui_count_toward_my_time_balance))}
        OutlinedButton(onClick={onStart(false,canSpeak && granted && available)},enabled=!busy,modifier=Modifier.fillMaxWidth()) {Text(appString(R.string.ui_just_study))}
        TextButton(onClick=onDismiss,enabled=!busy,modifier=Modifier.align(androidx.compose.ui.Alignment.End)) {Text(appString(R.string.ui_cancel))}
    }})
}
