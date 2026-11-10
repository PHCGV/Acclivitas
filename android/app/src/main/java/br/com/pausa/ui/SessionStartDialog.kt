package br.com.pausa.ui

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
    val capped=state.current.rewardCount>=6
    AlertDialog(onDismissRequest=onDismiss,title={Text("Como quer estudar agora?")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Text("O aprendizado sempre fica registrado. Você escolhe se esta sessão também pode acrescentar tempo ao saldo.")
            Text(if(capped) "Você já usou os seis bônus deste período. Pode continuar estudando."
                else "Com cinco atividades e pelo menos quatro resultados positivos, ganhe ${if(state.current.profile=="DEMO") "30 segundos" else "5 minutos"}, mesmo se já tiver saldo.")
            Text("O bônus não encerra um horário de foco.",color=Muted)
            Row {Checkbox(checked=canSpeak,onCheckedChange={canSpeak=it},enabled=state.settings.offerSpeaking && !busy,modifier=Modifier.semantics {contentDescription="Posso falar agora"})
                Text("Posso falar agora",Modifier.padding(top=12.dp))}
            if(!canSpeak || !state.settings.offerSpeaking) Text("As atividades de fala serão trocadas por lacunas, sem microfone.",color=Muted)
            else if(!available) Text("Reconhecimento local indisponível neste aparelho. Vamos usar atividades sem microfone.",color=Muted)
            else if(!granted) {
                Text("O microfone está desativado. Você pode habilitá-lo ou continuar com outras atividades.",color=Muted)
                OutlinedButton(onClick={permission.launch(Manifest.permission.RECORD_AUDIO)},enabled=!busy) {Text("Habilitar microfone")}
            } else Text("Microfone habilitado. A gravação só começa quando você tocar em Gravar frase.",color=Muted)
        }
    },confirmButton={Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Button(onClick={onStart(true,canSpeak && granted && available)},enabled=!busy && !capped,modifier=Modifier.fillMaxWidth()) {Text("Contar para o saldo")}
        OutlinedButton(onClick={onStart(false,canSpeak && granted && available)},enabled=!busy,modifier=Modifier.fillMaxWidth()) {Text("Só estudar")}
        TextButton(onClick=onDismiss,enabled=!busy,modifier=Modifier.align(androidx.compose.ui.Alignment.End)) {Text("Cancelar")}
    }})
}
