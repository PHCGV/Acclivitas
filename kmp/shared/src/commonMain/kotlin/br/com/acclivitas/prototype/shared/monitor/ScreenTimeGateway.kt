package br.com.acclivitas.prototype.shared.monitor

import androidx.compose.ui.graphics.ImageBitmap
import br.com.pausa.core.AccessDecision
import br.com.pausa.core.FocusWindow
import br.com.pausa.core.Profile
import br.com.pausa.core.monitor.MonitorBackendKind
import br.com.pausa.core.monitor.ReturnLaunchStatus
import kotlinx.coroutines.flow.StateFlow

enum class NativeMonitorBackend {
    ANDROID_ACCESSIBILITY,
    APPLE_SCREEN_TIME,
}

enum class NativeAuthorizationStatus {
    DISABLED,
    ENABLED_DISCONNECTED,
    CONNECTED,
    UNAVAILABLE,
}

/**
 * Declarative screen-time authorization state observed from the host platform or explicit simulation.
 *
 * [Simulated] is structurally distinct from [Native] so callers never treat a boolean flag or
 * persisted user intention as native permission authority.
 * [NativeAuthorizationStatus.CONNECTED] represents observation capability only; return permission
 * remains governed exclusively by the transactional study repository (balance, focus, and session).
 */
sealed interface MonitorAuthorization {
    data object Simulated : MonitorAuthorization

    data class Native(
        val backend: NativeMonitorBackend,
        val status: NativeAuthorizationStatus,
        val scheduleSupported: Boolean = backend == NativeMonitorBackend.ANDROID_ACCESSIBILITY,
    ) : MonitorAuthorization
}

enum class SettingsLaunchResult {
    OPENED,
    UNAVAILABLE,
}

data class SelectableApp(
    val id: String,
    val label: String,
    val isLaunchable: Boolean = true,
    val icon: ImageBitmap? = null,
)

/**
 * Platform-native selection representation.
 *
 * Apple FamilyControls tokens stay opaque and are never converted to Android package names.
 */
sealed interface NativeSelectionState {
    data class PackageList(val packages: Set<String>) : NativeSelectionState

    data class OpaqueAppleTokens(
        val selectedCount: Int,
        val encodedSelectionRef: String? = null,
    ) : NativeSelectionState {
        init {
            require(selectedCount >= 0)
        }
    }
}

data class ScreenTimePolicySnapshot(
    val backend: MonitorBackendKind,
    val active: Boolean,
    val policyRevision: Long,
    val profile: Profile,
    val period: String,
    val budgetGeneration: String,
    val remainingMs: Long,
    val focusWindow: FocusWindow,
    val selection: NativeSelectionState,
    val accessDecision: AccessDecision,
)

data class ExternalLaunchResult(
    val status: ReturnLaunchStatus,
    val message: String? = null,
) {
    val launched: Boolean
        get() = status == ReturnLaunchStatus.LAUNCHED
}

/**
 * Observable screen-time gateway separating simulated and native OS monitoring backends.
 *
 * Implementations never infer authorization from persisted user intent or launch external apps
 * without a consumed single-use [br.com.pausa.core.monitor.ReturnPermit].
 */
interface ScreenTimeGateway {
    val backend: MonitorBackendKind
    val authorization: StateFlow<MonitorAuthorization>

    suspend fun refreshAuthorization(): MonitorAuthorization

    fun openAuthorizationSettings(): SettingsLaunchResult

    suspend fun listSelectableApps(): List<SelectableApp>

    suspend fun syncPolicy(policy: ScreenTimePolicySnapshot)

    suspend fun launchAuthorizedApp(targetAppId: String): ExternalLaunchResult
}
