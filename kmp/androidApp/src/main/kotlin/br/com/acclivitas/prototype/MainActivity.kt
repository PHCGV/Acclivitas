package br.com.acclivitas.prototype

import android.Manifest
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import br.com.acclivitas.prototype.shared.decks.LocalDocument
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableIntStateOf
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import br.com.acclivitas.prototype.shared.App
import br.com.acclivitas.prototype.shared.monitor.AndroidMonitorRuntime
import br.com.acclivitas.prototype.shared.presentation.ThemePreference

open class MainActivity : ComponentActivity() {
    private val pendingRestrictionOriginState = mutableStateOf<String?>(null)
    private var activeRestrictionRequestId: String? = null
    private val voicePermissionRevision = mutableIntStateOf(0)
    private val microphonePermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        voicePermissionRevision.intValue++
    }
    private val pickDeck = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) lifecycleScope.launch {
            val name = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    }
                }.getOrNull() ?: "baralho.apkg"
            }
            (application as NativeAndroidApplication).graph.deckImports.prepare(LocalDocument(uri.toString(), name))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeRestrictionExtras(intent)
        val graph = (application as NativeAndroidApplication).graph
        setContent {
            val startupError by graph.startupError.collectAsState()
            val refreshError by graph.refreshError.collectAsState()
            val appearance by graph.appearanceStore.preferences.collectAsState()
            val selectableApps by graph.selectableApps.collectAsState()
            val pendingRestrictionOrigin by pendingRestrictionOriginState
            val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            val resolvedDarkTheme = when (appearance.theme) {
                ThemePreference.SYSTEM -> systemDark
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            DisposableEffect(resolvedDarkTheme) {
                val barStyle = if (resolvedDarkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
                onDispose {}
            }

            App(
                repository = graph.repository,
                speechGateway = graph.speechGateway, ttsGateway = graph.ttsGateway,
                requestMicrophonePermission = { microphonePermission.launch(Manifest.permission.RECORD_AUDIO) },
                voicePermissionRevision = voicePermissionRevision.intValue,
                deckImports = graph.deckImports,
                localMedia = graph.localMedia,
                onPickDeck = { pickDeck.launch(arrayOf("*/*")) },
                onOpenAnkiWeb = { runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://ankiweb.net/shared/decks"))) }.isSuccess },
                startupError = startupError,
                onRetryStartup = graph::retryInitialize,
                refreshError = refreshError,
                onRetryRefresh = graph::refreshInBackground,
                onDismissRefreshError = graph::clearRefreshError,
                appearanceStore = graph.appearanceStore,
                darkTheme = resolvedDarkTheme,
                gateway = graph.gateway,
                selectableApps = selectableApps,
                onRefreshMonitor = graph::refreshAppsAndAuthorization,
                onExecuteReturnClaim = graph::executeReturnClaim,
                pendingRestrictionOrigin = pendingRestrictionOrigin,
                onConsumeRestrictionOrigin = { pendingRestrictionOriginState.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeRestrictionExtras(intent)
    }

    override fun onResume() {
        super.onResume()
        if (this is RestrictionActivity) {
            activeRestrictionRequestId?.let { AndroidMonitorRuntime.acknowledgeRestriction(it) }
        }
        val graph = (application as NativeAndroidApplication).graph
        graph.refreshInBackground()
    }

    private fun consumeRestrictionExtras(intent: Intent?) {
        if (this !is RestrictionActivity) return
        val origin = intent?.getStringExtra(RestrictionActivity.EXTRA_ORIGIN_PACKAGE)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        val requestId = intent?.getStringExtra(RestrictionActivity.EXTRA_REQUEST_ID)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        if (requestId != null) {
            activeRestrictionRequestId = requestId
            AndroidMonitorRuntime.acknowledgeRestriction(requestId)
        }
        if (origin != null) {
            pendingRestrictionOriginState.value = origin
        }
    }

    internal fun deliverRestrictionIntentForTest(intent: Intent) {
        onNewIntent(intent)
        consumeRestrictionExtras(intent)
        if (this is RestrictionActivity) {
            activeRestrictionRequestId?.let { AndroidMonitorRuntime.acknowledgeRestriction(it) }
        }
    }
}

class RestrictionActivity : MainActivity() {
    companion object {
        const val EXTRA_ORIGIN_PACKAGE = "br.com.acclivitas.prototype.EXTRA_ORIGIN_PACKAGE"
        const val EXTRA_REQUEST_ID = "br.com.acclivitas.prototype.EXTRA_REQUEST_ID"
    }
}
