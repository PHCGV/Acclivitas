package br.com.acclivitas.prototype

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import android.content.pm.ServiceInfo
import android.os.Looper
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import br.com.acclivitas.prototype.monitor.AcclivitasAccessibilityService
import br.com.acclivitas.prototype.shared.App
import br.com.acclivitas.prototype.shared.data.ReturnStatus
import br.com.acclivitas.prototype.shared.monitor.AndroidMonitorRuntime
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import org.robolectric.shadows.ShadowAccessibilityManager
import org.robolectric.shadows.ShadowPackageManager
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [34],
    qualifiers = "pt-rBR-w360dp-h800dp",
    application = NativeTestApplication::class,
)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class AndroidMonitorIntegrationTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: NativeTestApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        AndroidMonitorRuntime.setConnected(false)
        AndroidMonitorRuntime.acknowledgeRestriction(null)
    }

    @After
    fun tearDown() {
        AndroidMonitorRuntime.setConnected(false)
        AndroidMonitorRuntime.acknowledgeRestriction(null)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun <T> runIo(block: suspend () -> T): T {
        val future = CompletableFuture<T>()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                future.complete(block())
            } catch (t: Throwable) {
                future.completeExceptionally(t)
            }
        }
        return future.get(5, TimeUnit.SECONDS)
    }

    private fun waitFor(condition: () -> Boolean) {
        compose.waitUntil(timeoutMillis = 5_000) {
            shadowOf(Looper.getMainLooper()).idle()
            condition()
        }
    }

    private fun waitUntilText(text: String) {
        waitFor {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun configureSocialAndAccessibility() {
        val shadowPm: ShadowPackageManager = shadowOf(app.packageManager)
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val pkg = "com.example.social"
        val info = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = pkg
                name = "$pkg.MainActivity"
                applicationInfo = ApplicationInfo().apply {
                    packageName = pkg
                }
            }
            nonLocalizedLabel = "SocialNet"
        }
        shadowPm.addResolveInfoForIntent(launcherIntent, info)
        shadowPm.addResolveInfoForIntent(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg),
            info,
        )
        val pkgInfo = android.content.pm.PackageInfo().apply {
            packageName = pkg
            applicationInfo = info.activityInfo.applicationInfo
            activities = arrayOf(info.activityInfo)
        }
        shadowPm.installPackage(pkgInfo)

        val resolveInfo = ResolveInfo().apply {
            serviceInfo = ServiceInfo().apply {
                packageName = app.packageName
                name = AcclivitasAccessibilityService::class.java.name
            }
        }
        val serviceInfo = AccessibilityServiceInfo()
        ReflectionHelpers.setField(serviceInfo, "mResolveInfo", resolveInfo)
        val manager = app.getSystemService(AccessibilityManager::class.java)
        val shadowManager: ShadowAccessibilityManager = shadowOf(manager)
        shadowManager.setEnabledAccessibilityServiceList(listOf(serviceInfo))
        AndroidMonitorRuntime.setConnected(true)
    }

    @Test
    fun restrictionActivityAcknowledgesLaunchAndNavigatesToSingleUseReturnClaim() {
        waitFor { app.graph.repository.state.value != null }
        configureSocialAndAccessibility()
        runIo {
            app.graph.repository.setNativePolicy(
                active = true,
                selectedApps = setOf("com.example.social"),
            )
            app.graph.refreshAppsAndAuthorization()
        }

        // Verify RestrictionActivity cold-start lifecycle confirms requestId in onResume (VerifyLaunch contract)
        val restrictionIntent = Intent(app, RestrictionActivity::class.java).apply {
            putExtra(RestrictionActivity.EXTRA_ORIGIN_PACKAGE, "com.example.social")
            putExtra(RestrictionActivity.EXTRA_REQUEST_ID, "req-ui-1")
        }
        val controller = Robolectric.buildActivity(RestrictionActivity::class.java, restrictionIntent)
            .create()
            .start()
            .resume()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("req-ui-1", AndroidMonitorRuntime.acknowledgedRestrictionId)
        controller.pause().stop().destroy()
        shadowOf(Looper.getMainLooper()).idle()

        // Render shared App with native gateway and pending restriction origin, matching RestrictionActivity flow
        compose.setContent {
            val selectableApps by app.graph.selectableApps.collectAsState()
            var pendingOrigin by remember { mutableStateOf<String?>("com.example.social") }
            App(
                repository = app.graph.repository,
                gateway = app.graph.gateway,
                selectableApps = selectableApps,
                onRefreshMonitor = app.graph::refreshAppsAndAuthorization,
                onExecuteReturnClaim = app.graph::executeReturnClaim,
                pendingRestrictionOrigin = pendingOrigin,
                onConsumeRestrictionOrigin = { pendingOrigin = null },
            )
        }

        waitUntilText("Ganhar tempo")
        compose.onNodeWithText("Ganhar tempo").performScrollTo().performClick()
        waitFor { app.graph.repository.state.value?.activeSession != null }
        compose.onNodeWithText("Ir para a atividade").performScrollTo().performClick()

        val answers = listOf(
            "Good morning" to false,
            "I'm fine, thank you!" to true,
            "meet" to true,
            "Hi" to false,
            "How are you?" to true,
        )
        answers.forEachIndexed { index, (input, isText) ->
            if (isText) {
                compose.onNodeWithText("Sua resposta").performScrollTo().performTextInput(input)
            } else {
                compose.onNodeWithText(input).performScrollTo().performClick()
            }
            compose.onNodeWithText("Conferir resposta").performScrollTo().performClick()
            waitFor { app.graph.repository.state.value!!.activeSession!!.answers.size == index + 1 }
            val nextLabel = if (index == answers.lastIndex) "Ver resultado" else "Próxima questão"
            compose.onNodeWithText(nextLabel).performScrollTo().performClick()
            waitFor { app.graph.repository.state.value!!.activeSession!!.feedbackAcknowledgedCount == index + 1 }
        }

        // Result screen shows real native monitor badge and "Concluir" claim button
        compose.onNodeWithText("5/5").assertIsDisplayed()
        compose.onNodeWithText("Monitor: ANDROID_ACCESSIBILITY").performScrollTo().assertIsDisplayed()
        while (shadowOf(app).nextStartedActivity != null) { /* clear previous launches */ }
        compose.onNodeWithText("Concluir").performScrollTo().performClick()
        waitUntilText("Concluído")
        waitFor { app.graph.repository.state.value?.sessions?.firstOrNull()?.returnAuthorized == true }
        compose.onNodeWithText("Concluído").performScrollTo().assertIsDisplayed()

        val handledSession = app.graph.repository.state.value!!.sessions.first()
        assertTrue("Expected returnHandled=true, got $handledSession", handledSession.returnHandled)
        assertTrue("Expected returnAuthorized=true, message=${handledSession.returnMessage}", handledSession.returnAuthorized)
        val launchedExternal = shadowOf(app).nextStartedActivity
        assertNotNull(launchedExternal)
        assertEquals("com.example.social", launchedExternal?.component?.packageName ?: launchedExternal?.`package`)

        // Re-claiming the same session must be denied and never relaunch
        val secondAttempt = runIo { app.graph.executeReturnClaim(handledSession.id) }
        assertEquals(ReturnStatus.ALREADY_HANDLED, secondAttempt.status)
        assertFalse(secondAttempt.authorized)
    }

    @Test
    fun nativeBalanceManagementDisplaysRealOsStatusAndLaunchableApps() {
        waitFor { app.graph.repository.state.value != null }
        configureSocialAndAccessibility()
        runIo { app.graph.refreshAppsAndAuthorization() }

        compose.setContent {
            val selectableApps by app.graph.selectableApps.collectAsState()
            App(
                repository = app.graph.repository,
                gateway = app.graph.gateway,
                selectableApps = selectableApps,
                onRefreshMonitor = app.graph::refreshAppsAndAuthorization,
                onExecuteReturnClaim = app.graph::executeReturnClaim,
            )
        }

        waitUntilText("Gerenciar redes")
        compose.onNodeWithText("Gerenciar redes").performScrollTo().performClick()
        waitUntilText("Serviço conectado")
        compose.onNodeWithText("Serviço conectado").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Aplicativos").performScrollTo().performClick()
        waitUntilText("Aplicativos instalados")
        waitUntilText("SocialNet")
        compose.onNodeWithText("SocialNet").performScrollTo().performClick()
        waitFor {
            "com.example.social" in (app.graph.repository.state.value?.settings?.nativePolicy?.selectedApps ?: emptySet())
        }
    }
}
