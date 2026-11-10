package br.com.pausa.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import br.com.pausa.data.StudySnapshot
import br.com.pausa.monitor.MonitorStatus

@Composable internal fun ActivationWizard(state: StudySnapshot,monitor: MonitorStatus,enabled: Boolean,busy: Boolean,
    onApps: ()->Unit,onAccess: ()->Unit,onHelp: ()->Unit,onToggle: ()->Unit,onStudy: ()->Unit,onVerify: ()->Unit = {}) = Page {
    var step by rememberSaveable {mutableIntStateOf(0)}
    Liva(when {step<2 -> LivaExpression.WAVE;!enabled -> LivaExpression.THINK;!monitor.connected -> LivaExpression.THINK;state.current.active -> LivaExpression.CELEBRATE;else -> LivaExpression.FOCUS},eventKey="wizard:$step:$enabled:${monitor.connected}:${state.current.active}")
    Eyebrow("Configuração guiada • ${step+1}/4",Teal)
    Text("Seu controle,\nsua escolha.",style=MaterialTheme.typography.headlineLarge)
    when(step) {
        0 -> {
            Text("O Acclivitas acompanha o aplicativo em primeiro plano, conta o tempo das redes escolhidas e abre uma pausa para estudo ao terminar o saldo ou no foco.")
            Text("Você pode pausar o controle e desativar o acesso a qualquer momento. Após reiniciar o celular ou o processo, é necessário retomar o controle.",color=Muted)
            Button(onClick={step=1}) {Text("Entendi • escolher aplicativos")}
        }
        1 -> {
            Text("${state.current.selectedPackages.size} aplicativo(s) escolhido(s). O saldo é compartilhado entre eles.")
            OutlinedButton(onClick=onApps,enabled=!busy) {Text("Escolher aplicativos")}
            Button(onClick={step=2},enabled=state.current.selectedPackages.isNotEmpty() && !busy) {Text("Continuar para o acesso")}
        }
        2 -> {
            Text("O serviço usa eventos de troca de aplicativo. Não solicita conteúdo das janelas, mensagens, senhas ou publicações.")
            Text("Antes de abrir as configurações, confirme o uso descrito no aviso. O acesso é ativado manualmente no Android.",color=Muted)
            Button(onClick=onAccess,enabled=!busy) {Text("Revisar consentimento e abrir acesso")}
            TextButton(onClick=onHelp) {Text("Não consigo ativar o acesso")}
            Button(onClick={onVerify();step=3}) {Text("Já voltei • verificar conexão")}
        }
        else -> {
            Text(accessStatus(enabled,monitor.connected,state.current.active))
            if(!enabled) OutlinedButton(onClick=onAccess) {Text("Abrir acesso de acessibilidade")}
            if(!enabled) TextButton(onClick=onHelp) {Text("Ajuda para configuração restrita")}
            Button(onClick=onToggle,enabled=!busy && enabled && monitor.connected && state.current.selectedPackages.isNotEmpty()) {Text(if(state.current.active) "Pausar controle" else "Iniciar controle")}
            Text("A configuração restrita pode aparecer em instalações por APK. O Acclivitas não consegue identificar esse aviso apenas pelo estado desativado do serviço.",color=Muted)
        }
    }
    if(step>0) TextButton(onClick={step--}) {Text("Etapa anterior")}
    TextButton(onClick=onStudy) {Text("Estudar sem ativar o monitor")}
}
