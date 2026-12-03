package br.com.acclivitas.prototype.shared.monitor

import br.com.pausa.core.monitor.MonitorBackendKind
import br.com.pausa.core.monitor.ReturnLaunchStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

val SIMULATED_SAMPLE_APPS: List<SelectableApp> = listOf(
    SelectableApp(id = "com.example.social", label = "Rede social (simulada)", isLaunchable = false),
    SelectableApp(id = "com.example.video", label = "Vídeos curtos (simulado)", isLaunchable = false),
)

/** Explicit offline simulation gateway that never opens OS settings or external applications. */
class SimulatedScreenTimeGateway : ScreenTimeGateway {
    override val backend: MonitorBackendKind = MonitorBackendKind.SIMULATED

    private val mutableAuthorization = MutableStateFlow<MonitorAuthorization>(MonitorAuthorization.Simulated)
    override val authorization: StateFlow<MonitorAuthorization> = mutableAuthorization.asStateFlow()

    var lastSyncedPolicy: ScreenTimePolicySnapshot? = null
        private set

    override suspend fun refreshAuthorization(): MonitorAuthorization = MonitorAuthorization.Simulated

    override fun openAuthorizationSettings(): SettingsLaunchResult = SettingsLaunchResult.UNAVAILABLE

    override suspend fun listSelectableApps(): List<SelectableApp> = SIMULATED_SAMPLE_APPS

    override suspend fun syncPolicy(policy: ScreenTimePolicySnapshot) {
        require(policy.backend == MonitorBackendKind.SIMULATED) {
            "SimulatedScreenTimeGateway accepts only SIMULATED policies."
        }
        lastSyncedPolicy = policy
    }

    override suspend fun launchAuthorizedApp(targetAppId: String): ExternalLaunchResult =
        ExternalLaunchResult(
            status = ReturnLaunchStatus.UNAVAILABLE,
            message = "Modo simulado: nenhum aplicativo real foi aberto ($targetAppId).",
        )
}
