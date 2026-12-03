package br.com.acclivitas.prototype.shared.monitor

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.asImageBitmap
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.view.inputmethod.InputMethodManager
import br.com.pausa.core.monitor.MonitorBackendKind
import br.com.pausa.core.monitor.ReturnLaunchStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/** Process-level runtime signal updated strictly by the live AccessibilityService and RestrictionActivity. */
object AndroidMonitorRuntime {
    private val mutableConnected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = mutableConnected.asStateFlow()

    @Volatile
    var acknowledgedRestrictionId: String? = null
        private set

    fun setConnected(isConnected: Boolean) {
        mutableConnected.value = isConnected
    }

    fun acknowledgeRestriction(requestId: String?) {
        acknowledgedRestrictionId = requestId
    }
}

/**
 * Real Android Accessibility gateway observing OS permission state and installed launchable packages.
 *
 * Never infers authorization from settings launch or persisted user intent.
 */
class AndroidScreenTimeGateway(
    context: Context,
    private val serviceClassName: String,
    private val connectionState: StateFlow<Boolean> = AndroidMonitorRuntime.connected,
) : ScreenTimeGateway {
    private val appContext = context.applicationContext

    override val backend: MonitorBackendKind = MonitorBackendKind.ANDROID_ACCESSIBILITY

    private val mutableAuthorization = MutableStateFlow<MonitorAuthorization>(
        observeCurrentAuthorization(),
    )
    override val authorization: StateFlow<MonitorAuthorization> = mutableAuthorization.asStateFlow()

    private val mutableLastPolicy = MutableStateFlow<ScreenTimePolicySnapshot?>(null)
    val lastSyncedPolicy: StateFlow<ScreenTimePolicySnapshot?> = mutableLastPolicy.asStateFlow()

    override suspend fun refreshAuthorization(): MonitorAuthorization {
        val observed = observeCurrentAuthorization()
        mutableAuthorization.value = observed
        return observed
    }

    private fun observeCurrentAuthorization(): MonitorAuthorization {
        val manager = appContext.getSystemService(AccessibilityManager::class.java)
            ?: return MonitorAuthorization.Native(
                backend = NativeMonitorBackend.ANDROID_ACCESSIBILITY,
                status = NativeAuthorizationStatus.UNAVAILABLE,
                scheduleSupported = true,
            )
        val enabled = try {
            manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).any { info ->
                val serviceInfo = info.resolveInfo?.serviceInfo
                serviceInfo?.packageName == appContext.packageName && serviceInfo.name == serviceClassName
            }
        } catch (_: SecurityException) {
            return MonitorAuthorization.Native(
                backend = NativeMonitorBackend.ANDROID_ACCESSIBILITY,
                status = NativeAuthorizationStatus.UNAVAILABLE,
                scheduleSupported = true,
            )
        }
        val status = when {
            !enabled -> NativeAuthorizationStatus.DISABLED
            connectionState.value -> NativeAuthorizationStatus.CONNECTED
            else -> NativeAuthorizationStatus.ENABLED_DISCONNECTED
        }
        return MonitorAuthorization.Native(
            backend = NativeMonitorBackend.ANDROID_ACCESSIBILITY,
            status = status,
            scheduleSupported = true,
        )
    }

    override fun openAuthorizationSettings(): SettingsLaunchResult {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            appContext.startActivity(intent)
            SettingsLaunchResult.OPENED
        } catch (_: ActivityNotFoundException) {
            SettingsLaunchResult.UNAVAILABLE
        } catch (_: SecurityException) {
            SettingsLaunchResult.UNAVAILABLE
        }
    }

    override suspend fun listSelectableApps(): List<SelectableApp> = withContext(Dispatchers.IO) {
        val pm = appContext.packageManager
        val protectedPackages = mutableSetOf(
            appContext.packageName,
            "com.android.systemui",
            "com.android.settings",
        )
        listOf(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            Intent(Settings.ACTION_SETTINGS),
            Intent(Intent.ACTION_DIAL),
        ).forEach { protectedIntent ->
            pm.queryIntentActivities(protectedIntent, PackageManager.MATCH_DEFAULT_ONLY)
                .forEach { info -> protectedPackages.add(info.activityInfo.packageName) }
        }
        appContext.getSystemService(InputMethodManager::class.java)
            ?.enabledInputMethodList
            ?.forEach { ime -> protectedPackages.add(ime.packageName) }

        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { resolveInfo ->
                val pkg = resolveInfo.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg in protectedPackages) return@mapNotNull null
                val label = resolveInfo.loadLabel(pm).toString().trim()
                SelectableApp(
                    id = pkg,
                    label = label.ifBlank { pkg },
                    isLaunchable = true,
                    icon = runCatching {
                        val drawable = resolveInfo.loadIcon(pm)
                        val size = (48 * appContext.resources.displayMetrics.density).toInt().coerceIn(48, 192)
                        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                        drawable.setBounds(0, 0, size, size)
                        drawable.draw(Canvas(bitmap))
                        bitmap.asImageBitmap()
                    }.getOrNull(),
                )
            }
            .distinctBy { it.id }
            .sortedBy { it.label.lowercase() }
    }

    override suspend fun syncPolicy(policy: ScreenTimePolicySnapshot) {
        require(policy.backend == MonitorBackendKind.ANDROID_ACCESSIBILITY) {
            "AndroidScreenTimeGateway accepts only ANDROID_ACCESSIBILITY policies."
        }
        mutableLastPolicy.value = policy
    }

    override suspend fun launchAuthorizedApp(targetAppId: String): ExternalLaunchResult {
        val currentAuth = refreshAuthorization() as? MonitorAuthorization.Native
        if (currentAuth?.status != NativeAuthorizationStatus.CONNECTED) {
            return ExternalLaunchResult(
                status = ReturnLaunchStatus.CANCELLED_REVOKED,
                message = "Acessibilidade desconectada ou revogada; não foi possível abrir $targetAppId.",
            )
        }
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(targetAppId)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ?: return ExternalLaunchResult(
                status = ReturnLaunchStatus.UNAVAILABLE,
                message = "Aplicativo $targetAppId indisponível para abertura.",
            )
        return try {
            appContext.startActivity(launchIntent)
            ExternalLaunchResult(
                status = ReturnLaunchStatus.LAUNCHED,
                message = "Retorno autorizado aberto para $targetAppId.",
            )
        } catch (_: ActivityNotFoundException) {
            ExternalLaunchResult(
                status = ReturnLaunchStatus.UNAVAILABLE,
                message = "Aplicativo $targetAppId não encontrado.",
            )
        } catch (_: SecurityException) {
            ExternalLaunchResult(
                status = ReturnLaunchStatus.BLOCKED_BY_OS,
                message = "O Android impediu abrir $targetAppId automaticamente.",
            )
        }
    }
}
