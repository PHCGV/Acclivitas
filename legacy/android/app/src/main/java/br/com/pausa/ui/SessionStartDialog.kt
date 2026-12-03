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
    val reward = if (state.current.profile == "DEMO") "30 segundos" else "5 minutos"
    AlertDialog(onDismissRequest=onDismiss,title={Text("Como quer estudar agora?")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            SessionChoice("Conquistar tempo", if (capped) {
                "Você já usou os seis bônus deste período."
            } else {
                "Ganhe $reward com 4 resultados positivos em 5 atividades, mesmo com saldo. O horário de foco continua ativo."
            }, "Contar para o saldo", !busy && !capped, true) { onStart(true, canSpeak && granted && available) }
            SessionChoice("Apenas estudar",
                "Registre seu aprendizado e continue no seu ritmo.", "Só estudar", !busy, false) {
                onStart(false, canSpeak && granted && available)
            }
            Row {Checkbox(checked=canSpeak,onCheckedChange={canSpeak=it},enabled=state.settings.offerSpeaking && !busy,modifier=Modifier.semantics {contentDescription="Posso falar agora"})
                Text("Posso falar agora",Modifier.padding(top=12.dp))}
            if(!canSpeak || !state.settings.offerSpeaking) Text("As atividades de fala serão trocadas por lacunas, sem microfone.",color=Muted)
            else if(!available) Text("Reconhecimento local indisponível neste aparelho. Vamos usar atividades sem microfone.",color=Muted)
            else if(!granted) {
                Text("Habilite o microfone ou continue com outras atividades.",color=Muted)
                OutlinedButton(onClick={permission.launch(Manifest.permission.RECORD_AUDIO)},enabled=!busy) {Text("Habilitar microfone")}
            } else Text("O microfone só é usado quando você tocar em Gravar frase.",color=Muted)
        }
    },confirmButton={TextButton(onClick=onDismiss,enabled=!busy) {Text("Cancelar")}})
}

@Composable
private fun SessionChoice(title: String, description: String, action: String,
                          enabled: Boolean, reward: Boolean, onClick: () -> Unit) {
    Panel(tint = if (reward) RewardSurface else MaterialTheme.colorScheme.surface) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompositionLocalProvider(LocalContentColor provides (if (reward) RewardInk else Blue)) { NavIcon(if (reward) 0 else 1) }
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
        Text(description, style = MaterialTheme.typography.bodySmall)
        if (reward) Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(action) }
        else OutlinedButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(action) }
    }
}
