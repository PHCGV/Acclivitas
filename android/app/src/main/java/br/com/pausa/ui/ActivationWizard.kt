package br.com.pausa.ui

import br.com.pausa.R

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import br.com.pausa.data.StudySnapshot
import br.com.pausa.monitor.MonitorStatus

@Composable internal fun ActivationWizard(state: StudySnapshot,monitor: MonitorStatus,enabled: Boolean,busy: Boolean,
    onApps: ()->Unit,onAccess: ()->Unit,onHelp: ()->Unit,onToggle: ()->Unit,onStudy: ()->Unit,onVerify: ()->Unit = {}) = Page {
    var step by rememberSaveable {mutableIntStateOf(0)}
    Liva(when {step<2 -> LivaExpression.WAVE;!enabled -> LivaExpression.THINK;!monitor.connected -> LivaExpression.THINK;state.current.active -> LivaExpression.CELEBRATE;else -> LivaExpression.FOCUS},eventKey="wizard:$step:$enabled:${monitor.connected}:${state.current.active}")
    Eyebrow(appString(R.string.wizard_progress, step + 1),Teal)
    Text(appString(R.string.ui_your_limits_nyour_choice),style=MaterialTheme.typography.headlineLarge)
    when(step) {
        0 -> {
            Text(appString(R.string.ui_acclivitas_detects_the_active_app_tracks_time))
            Text(appString(R.string.ui_you_can_pause_limits_and_disable_access),color=Muted)
            Button(onClick={step=1}) {Text(appString(R.string.ui_got_it_choose_apps))}
        }
        1 -> {
            Text(appString(R.string.wizard_app_selection, state.current.selectedPackages.size))
            OutlinedButton(onClick=onApps,enabled=!busy) {Text(appString(R.string.ui_choose_apps))}
            Button(onClick={step=2},enabled=state.current.selectedPackages.isNotEmpty() && !busy) {Text(appString(R.string.ui_continue_to_access_setup))}
        }
        2 -> {
            Text(appString(R.string.ui_the_service_detects_app_switches_it_does))
            Text(appString(R.string.ui_confirm_how_access_is_used_before_opening),color=Muted)
            Button(onClick=onAccess,enabled=!busy) {Text(appString(R.string.ui_review_consent_and_open_settings))}
            TextButton(onClick=onHelp) {Text(appString(R.string.ui_i_can_t_enable_access))}
            Button(onClick={onVerify();step=3}) {Text(appString(R.string.ui_i_m_back_check_connection))}
        }
        else -> {
            Text(accessStatus(enabled,monitor.connected,state.current.active))
            if(!enabled) OutlinedButton(onClick=onAccess) {Text(appString(R.string.ui_open_accessibility_settings))}
            if(!enabled) TextButton(onClick=onHelp) {Text(appString(R.string.ui_help_with_restricted_settings))}
            Button(onClick=onToggle,enabled=!busy && enabled && monitor.connected && state.current.selectedPackages.isNotEmpty()) {Text(if(state.current.active) appString(R.string.ui_pause_limits) else appString(R.string.ui_start_limits))}
            Text(appString(R.string.ui_android_may_show_restricted_settings_after_apk),color=Muted)
        }
    }
    if(step>0) TextButton(onClick={step--}) {Text(appString(R.string.ui_previous_step))}
    TextButton(onClick=onStudy) {Text(appString(R.string.ui_study_without_enabling_monitoring))}
}
