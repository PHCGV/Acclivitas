package br.com.acclivitas.prototype

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.KeyguardManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import android.content.pm.ServiceInfo
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.view.inputmethod.InputMethodInfo
import android.view.inputmethod.InputMethodManager
import androidx.test.core.app.ApplicationProvider
import br.com.acclivitas.prototype.monitor.AcclivitasAccessibilityService
import br.com.acclivitas.prototype.shared.monitor.AndroidMonitorRuntime
import br.com.acclivitas.prototype.shared.monitor.AndroidScreenTimeGateway
import br.com.acclivitas.prototype.shared.monitor.MonitorAuthorization
import br.com.acclivitas.prototype.shared.monitor.NativeAuthorizationStatus
import br.com.acclivitas.prototype.shared.monitor.SettingsLaunchResult
import br.com.pausa.core.FocusWindow
import br.com.pausa.core.monitor.ObservedUsageInterval
import br.com.pausa.core.monitor.ReturnLaunchStatus
import java.time.LocalDateTime as JavaLocalDateTime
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
class AndroidMonitorServiceTest {

    private lateinit var app: NativeTestApplication
    private var fakeMonotonicMs: Long = 10_000L

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        AndroidMonitorRuntime.setConnected(false)
        AndroidMonitorRuntime.acknowledgeRestriction(null)
        AcclivitasAccessibilityService.monotonicNowMs = { fakeMonotonicMs }
        AcclivitasAccessibilityService.localWallClockNow = { JavaLocalDateTime.now() }
        AcclivitasAccessibilityService.tickIntervalMs = 5_000L
        AcclivitasAccessibilityService.verifyLaunchTimeoutMs = 40L
    }

    @After
    fun tearDown() {
        AndroidMonitorRuntime.setConnected(false)
        AndroidMonitorRuntime.acknowledgeRestriction(null)
        AcclivitasAccessibilityService.monotonicNowMs = { SystemClock.elapsedRealtime() }
        AcclivitasAccessibilityService.localWallClockNow = { JavaLocalDateTime.now() }
        AcclivitasAccessibilityService.tickIntervalMs = AcclivitasAccessibilityService.DEFAULT_TICK_INTERVAL_MS
        AcclivitasAccessibilityService.verifyLaunchTimeoutMs = AcclivitasAccessibilityService.DEFAULT_VERIFY_TIMEOUT_MS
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

    private fun awaitInitialization() {
        val deadline = System.currentTimeMillis() + 5_000L
        while (app.graph.repository.state.value == null && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
        assertNotNull(app.graph.repository.state.value)
    }

    private fun configurePackagesAndIme(
        socialPackages: List<Pair<String, String>>,
        imePackage: String = "com.example.ime",
    ) {
        val shadowPm: ShadowPackageManager = shadowOf(app.packageManager)
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val settingsIntent = Intent(Settings.ACTION_SETTINGS)
        val dialIntent = Intent(Intent.ACTION_DIAL)

        fun makeResolveInfo(pkg: String, cls: String, label: String): ResolveInfo =
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = pkg
                    name = cls
                    applicationInfo = ApplicationInfo().apply {
                        packageName = pkg
                    }
                }
                nonLocalizedLabel = label
            }

        shadowPm.addResolveInfoForIntent(homeIntent, makeResolveInfo("com.android.launcher3", "Home", "Launcher"))
        shadowPm.addResolveInfoForIntent(settingsIntent, makeResolveInfo("com.android.settings", "Settings", "Configurações"))
        shadowPm.addResolveInfoForIntent(dialIntent, makeResolveInfo("com.android.dialer", "Dialer", "Telefone"))

        shadowPm.addResolveInfoForIntent(launcherIntent, makeResolveInfo(app.packageName, "MainActivity", "Acclivitas"))
        shadowPm.addResolveInfoForIntent(launcherIntent, makeResolveInfo("com.android.launcher3", "Home", "Launcher"))
        shadowPm.addResolveInfoForIntent(launcherIntent, makeResolveInfo("com.android.settings", "Settings", "Configurações"))
        shadowPm.addResolveInfoForIntent(launcherIntent, makeResolveInfo("com.android.dialer", "Dialer", "Telefone"))
        shadowPm.addResolveInfoForIntent(launcherIntent, makeResolveInfo("com.android.systemui", "SystemUI", "System UI"))
        shadowPm.addResolveInfoForIntent(launcherIntent, makeResolveInfo(imePackage, "Ime", "Teclado"))

        socialPackages.forEach { (pkg, label) ->
            val cls = "$pkg.MainActivity"
            val info = makeResolveInfo(pkg, cls, label)
            shadowPm.addResolveInfoForIntent(launcherIntent, info)
            shadowPm.addResolveInfoForIntent(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg),
                info,
            )
            val appInfo = ApplicationInfo().apply {
                packageName = pkg
                name = label
            }
            val pkgInfo = android.content.pm.PackageInfo().apply {
                packageName = pkg
                applicationInfo = appInfo
                activities = arrayOf(info.activityInfo)
            }
            shadowPm.installPackage(pkgInfo)
        }

        val imm = app.getSystemService(InputMethodManager::class.java)
        shadowOf(imm).setEnabledInputMethodInfoList(
            listOf(
                InputMethodInfo(
                    imePackage,
                    "$imePackage.ImeService",
                    "Teclado",
                    "$imePackage.Settings",
                ),
            ),
        )
    }

    private fun enableAccessibilityServiceInOs(enabled: Boolean) {
        val manager = app.getSystemService(AccessibilityManager::class.java)
        val shadowManager: ShadowAccessibilityManager = shadowOf(manager)
        if (!enabled) {
            shadowManager.setEnabledAccessibilityServiceList(emptyList())
            return
        }
        val resolveInfo = ResolveInfo().apply {
            serviceInfo = ServiceInfo().apply {
                packageName = app.packageName
                name = AcclivitasAccessibilityService::class.java.name
            }
        }
        val info = AccessibilityServiceInfo()
        ReflectionHelpers.setField(info, "mResolveInfo", resolveInfo)
        shadowManager.setEnabledAccessibilityServiceList(listOf(info))
    }

    private fun waitUntil(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(15)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(predicate())
    }

    @Test
    fun gatewayAuthorizationStatesFilteringAndLaunchRespectOsState() {
        awaitInitialization()
        configurePackagesAndIme(
            listOf(
                "com.example.social" to "SocialNet",
                "com.example.video" to "VideoClip",
            ),
        )
        val gateway = AndroidScreenTimeGateway(
            context = app,
            serviceClassName = AcclivitasAccessibilityService::class.java.name,
        )

        enableAccessibilityServiceInOs(false)
        assertEquals(
            NativeAuthorizationStatus.DISABLED,
            (runIo { gateway.refreshAuthorization() } as MonitorAuthorization.Native).status,
        )

        enableAccessibilityServiceInOs(true)
        AndroidMonitorRuntime.setConnected(false)
        assertEquals(
            NativeAuthorizationStatus.ENABLED_DISCONNECTED,
            (runIo { gateway.refreshAuthorization() } as MonitorAuthorization.Native).status,
        )

        AndroidMonitorRuntime.setConnected(true)
        assertEquals(
            NativeAuthorizationStatus.CONNECTED,
            (runIo { gateway.refreshAuthorization() } as MonitorAuthorization.Native).status,
        )

        assertEquals(SettingsLaunchResult.OPENED, gateway.openAuthorizationSettings())
        val launchedSettingsIntent = shadowOf(app).nextStartedActivity
        assertEquals(Settings.ACTION_ACCESSIBILITY_SETTINGS, launchedSettingsIntent?.action)

        val throwingContext = object : ContextWrapper(app) {
            override fun getApplicationContext(): Context = this
            override fun startActivity(intent: Intent?) {
                throw ActivityNotFoundException("missing settings")
            }
        }
        val brokenGateway = AndroidScreenTimeGateway(
            context = throwingContext,
            serviceClassName = AcclivitasAccessibilityService::class.java.name,
        )
        assertEquals(SettingsLaunchResult.UNAVAILABLE, brokenGateway.openAuthorizationSettings())

        val apps = runIo { gateway.listSelectableApps() }
        assertEquals(listOf("com.example.social", "com.example.video"), apps.map { it.id })
        assertTrue(apps.all { it.icon != null && it.icon!!.width in 48..192 })

        AndroidMonitorRuntime.setConnected(false)
        val revoked = runIo { gateway.launchAuthorizedApp("com.example.social") }
        assertEquals(ReturnLaunchStatus.CANCELLED_REVOKED, revoked.status)

        AndroidMonitorRuntime.setConnected(true)
        val missing = runIo { gateway.launchAuthorizedApp("com.missing.app") }
        assertEquals(ReturnLaunchStatus.UNAVAILABLE, missing.status)

        val launched = runIo { gateway.launchAuthorizedApp("com.example.social") }
        assertEquals(ReturnLaunchStatus.LAUNCHED, launched.status)
        val socialIntent = shadowOf(app).nextStartedActivity
        assertEquals("com.example.social", socialIntent?.component?.packageName ?: socialIntent?.`package`)
    }

    @Test
    fun accessibilityServiceTracksForegroundIgnoresImeAndRespectsScreenLock() {
        awaitInitialization()
        enableAccessibilityServiceInOs(true)
        configurePackagesAndIme(listOf("com.example.social" to "SocialNet"))
        runIo {
            app.graph.repository.setNativePolicy(
                active = true,
                selectedApps = setOf("com.example.social"),
            )
        }
        val initialRemaining = app.graph.repository.state.value!!.budget.remainingMs

        val controller = Robolectric.buildService(AcclivitasAccessibilityService::class.java).create()
        val service = controller.get()
        service.connectForTest()

        waitUntil {
            AndroidMonitorRuntime.connected.value &&
                app.graph.repository.state.value?.observerCursor?.observerEpoch == 1L
        }

        // Anchor social foreground at t=10_000
        service.injectWindowChangedForTest("com.example.social")
        Thread.sleep(30)

        // Advance +900ms, IME pops up -> must NOT reset or overwrite foreground package
        fakeMonotonicMs += 900L
        service.injectWindowChangedForTest("com.example.ime")
        Thread.sleep(30)

        // Advance another +1_000ms (total 1_900ms) -> sample social consumes 1_900ms
        fakeMonotonicMs += 1_000L
        service.injectWindowChangedForTest("com.example.social")
        waitUntil {
            app.graph.repository.state.value!!.budget.remainingMs == initialRemaining - 1_900L
        }
        val afterImeRemaining = app.graph.repository.state.value!!.budget.remainingMs

        // Screen locks -> sleep 60s -> screen unlocks: must NOT consume 60s sleep gap!
        val km = app.getSystemService(KeyguardManager::class.java)
        val pm = app.getSystemService(PowerManager::class.java)
        shadowOf(km).setKeyguardLocked(true)
        shadowOf(pm).setIsInteractive(false)
        app.sendBroadcast(Intent(Intent.ACTION_SCREEN_OFF).setPackage(app.packageName))
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(30)

        fakeMonotonicMs += 60_000L
        shadowOf(pm).setIsInteractive(true)
        shadowOf(km).setKeyguardLocked(false)
        app.sendBroadcast(Intent(Intent.ACTION_USER_PRESENT).setPackage(app.packageName))
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(60)

        assertEquals(afterImeRemaining, app.graph.repository.state.value!!.budget.remainingMs)

        // Interrupt and destroy must NEVER deactivate persisted nativePolicy.active
        service.interruptForTest()
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(AndroidMonitorRuntime.connected.value)
        assertTrue(runIo { app.graph.repository.refresh() }.settings.nativePolicy!!.active)
        controller.destroy()
    }

    @Test
    fun serviceDoesNotChargeDuringFocusAndReevaluatesAfterMidnightBoundary() {
        awaitInitialization()
        configurePackagesAndIme(listOf("com.example.social" to "SocialNet"))
        enableAccessibilityServiceInOs(true)
        AcclivitasAccessibilityService.localWallClockNow = {
            JavaLocalDateTime.of(2026, 11, 28, 23, 45)
        }
        runIo {
            app.graph.repository.setNativePolicy(
                active = true,
                selectedApps = setOf("com.example.social"),
                focusWindow = FocusWindow.create(enabled = true, startMinute = 23 * 60 + 30, endMinute = 30),
            )
        }
        val initialRemaining = app.graph.repository.state.value!!.budget.remainingMs
        val controller = Robolectric.buildService(AcclivitasAccessibilityService::class.java).create()
        try {
            val service = controller.get()
            service.connectForTest()
            waitUntil { app.graph.repository.state.value?.observerCursor?.observerEpoch == 1L }
            service.injectWindowChangedForTest("com.example.social")
            Thread.sleep(80)
            fakeMonotonicMs += 500L
            service.injectWindowChangedForTest("com.example.social")
            Thread.sleep(80)
            assertEquals("Focus must block foreground charging before midnight", initialRemaining,
                app.graph.repository.state.value!!.budget.remainingMs)

            AcclivitasAccessibilityService.localWallClockNow = {
                JavaLocalDateTime.of(2026, 11, 29, 0, 31)
            }
            fakeMonotonicMs += 500L
            service.injectWindowChangedForTest("com.example.social")
            Thread.sleep(80)
            fakeMonotonicMs += 500L
            service.injectWindowChangedForTest("com.example.social")
            waitUntil {
                app.graph.repository.state.value!!.budget.remainingMs == initialRemaining - 500L
            }
        } finally {
            controller.destroy()
        }
    }

    @Test
    fun reconnectRequiresNewWindowEvidenceBeforeCharging() {
        awaitInitialization()
        configurePackagesAndIme(listOf("com.example.social" to "SocialNet"))
        enableAccessibilityServiceInOs(true)
        runIo { app.graph.repository.setNativePolicy(active = true, selectedApps = setOf("com.example.social")) }
        val initialRemaining = app.graph.repository.state.value!!.budget.remainingMs
        val controller = Robolectric.buildService(AcclivitasAccessibilityService::class.java).create()
        try {
            val service = controller.get()
            service.connectForTest()
            waitUntil { app.graph.repository.state.value?.observerCursor?.observerEpoch == 1L }
            service.injectWindowChangedForTest("com.example.social")
            Thread.sleep(60)
            service.interruptForTest()
            Thread.sleep(60)
            fakeMonotonicMs += 1_000L
            service.connectForTest()
            waitUntil { app.graph.repository.state.value?.observerCursor?.observerEpoch == 2L }
            fakeMonotonicMs += 500L
            service.injectWindowChangedForTest("com.example.social")
            Thread.sleep(80)
            assertEquals("Reconnect must not anchor a cached package", initialRemaining,
                app.graph.repository.state.value!!.budget.remainingMs)
            fakeMonotonicMs += 500L
            service.injectWindowChangedForTest("com.example.social")
            waitUntil { app.graph.repository.state.value!!.budget.remainingMs == initialRemaining - 500L }
        } finally { controller.destroy() }
    }

    @Test
    fun unknownWindowInvalidatesEvidenceInsteadOfChargingCachedPackage() {
        awaitInitialization()
        configurePackagesAndIme(listOf("com.example.social" to "SocialNet"))
        enableAccessibilityServiceInOs(true)
        runIo { app.graph.repository.setNativePolicy(active = true, selectedApps = setOf("com.example.social")) }
        val initialRemaining = app.graph.repository.state.value!!.budget.remainingMs
        val controller = Robolectric.buildService(AcclivitasAccessibilityService::class.java).create()
        try {
            val service = controller.get()
            service.connectForTest()
            waitUntil { app.graph.repository.state.value?.observerCursor?.observerEpoch == 1L }
            service.injectWindowChangedForTest("com.example.social")
            Thread.sleep(60)
            fakeMonotonicMs += 500L
            service.injectWindowChangedForTest("")
            Thread.sleep(60)
            fakeMonotonicMs += 500L
            service.injectWindowChangedForTest("com.example.social")
            Thread.sleep(80)
            assertEquals("Unknown foreground cannot be charged as observed social usage", initialRemaining,
                app.graph.repository.state.value!!.budget.remainingMs)
        } finally { controller.destroy() }
    }

    @Test
    fun tickGapAndRevocationRequireFreshEvidenceWithoutChargingUnknownTime() {
        awaitInitialization()
        configurePackagesAndIme(listOf("com.example.social" to "SocialNet"))
        enableAccessibilityServiceInOs(true)
        runIo { app.graph.repository.setNativePolicy(active = true, selectedApps = setOf("com.example.social")) }
        val initialRemaining = app.graph.repository.state.value!!.budget.remainingMs
        val controller = Robolectric.buildService(AcclivitasAccessibilityService::class.java).create()
        try {
            val service = controller.get()
            service.connectForTest()
            waitUntil { app.graph.repository.state.value?.observerCursor?.observerEpoch == 1L }
            service.injectWindowChangedForTest("com.example.social")
            Thread.sleep(60)
            fakeMonotonicMs += 3_000L
            service.tickForTest()
            Thread.sleep(60)
            fakeMonotonicMs += 500L
            service.tickForTest()
            Thread.sleep(60)
            assertEquals(initialRemaining, app.graph.repository.state.value!!.budget.remainingMs)
            service.injectWindowChangedForTest("com.example.social")
            Thread.sleep(60)
            fakeMonotonicMs += 500L
            service.tickForTest()
            waitUntil { app.graph.repository.state.value!!.budget.remainingMs == initialRemaining - 500L }
            enableAccessibilityServiceInOs(false)
            fakeMonotonicMs += 500L
            service.tickForTest()
            Thread.sleep(80)
            assertEquals(initialRemaining - 500L, app.graph.repository.state.value!!.budget.remainingMs)
        } finally { controller.destroy() }
    }

    @Test
    fun exhaustionTriggersRestrictionAndVerifyTimeoutFallsBackToHome() {
        awaitInitialization()
        configurePackagesAndIme(listOf("com.example.social" to "SocialNet"))
        enableAccessibilityServiceInOs(true)
        runIo {
            app.graph.repository.setNativePolicy(
                active = true,
                selectedApps = setOf("com.example.social"),
            )
            val budgetBefore = app.graph.repository.state.value!!.budget
            val session = app.graph.repository.allocateObserverEpoch(1_000L)
            val burn = ObservedUsageInterval(
                observerEpoch = session.context.observerEpoch,
                sequence = 1L,
                profile = budgetBefore.profile,
                budgetGeneration = budgetBefore.generation,
                policyRevision = session.context.policyRevision,
                packageName = "com.example.social",
                startMonotonicMs = 1_000L,
                endMonotonicMs = 1_000L + (budgetBefore.remainingMs - 500L),
            )
            app.graph.repository.consumeObservedInterval(burn, screenUnlocked = true)
        }
        assertEquals(500L, app.graph.repository.state.value!!.budget.remainingMs)

        val controller = Robolectric.buildService(AcclivitasAccessibilityService::class.java).create()
        val service = controller.get()
        service.connectForTest()
        waitUntil { app.graph.repository.state.value?.observerCursor?.observerEpoch == 2L }

        service.injectWindowChangedForTest("com.example.social")
        Thread.sleep(30)
        fakeMonotonicMs += 600L
        service.injectWindowChangedForTest("com.example.social")
        waitUntil { app.graph.repository.state.value!!.budget.remainingMs == 0L }

        var restrictionIntent: Intent? = null
        waitUntil {
            restrictionIntent = restrictionIntent ?: shadowOf(app).nextStartedActivity
            restrictionIntent != null
        }
        assertEquals(RestrictionActivity::class.java.name, restrictionIntent?.component?.className)
        assertEquals("com.example.social", restrictionIntent?.getStringExtra(RestrictionActivity.EXTRA_ORIGIN_PACKAGE))
        val requestId = restrictionIntent?.getStringExtra(RestrictionActivity.EXTRA_REQUEST_ID)
        assertNotNull(requestId)

        // Because nothing resumes RestrictionActivity in this mock BAL block, VerifyLaunch falls back to HOME.
        waitUntil {
            AccessibilityService.GLOBAL_ACTION_HOME in shadowOf(service).globalActionsPerformed
        }

        // When acknowledged cleanly on the next block, GLOBAL_ACTION_HOME count stays constant.
        val countBefore = shadowOf(service).globalActionsPerformed.size
        fakeMonotonicMs += 2_000L
        service.injectWindowChangedForTest("com.example.social")
        var secondIntent: Intent? = null
        waitUntil {
            secondIntent = secondIntent ?: shadowOf(app).nextStartedActivity
            secondIntent != null
        }
        val secondRequestId = secondIntent!!.getStringExtra(RestrictionActivity.EXTRA_REQUEST_ID)
        AndroidMonitorRuntime.acknowledgeRestriction(secondRequestId)
        Thread.sleep(100)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(countBefore, shadowOf(service).globalActionsPerformed.size)

        controller.destroy()
    }
}
