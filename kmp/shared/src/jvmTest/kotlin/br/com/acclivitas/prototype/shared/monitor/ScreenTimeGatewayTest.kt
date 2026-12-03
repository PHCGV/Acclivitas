package br.com.acclivitas.prototype.shared.monitor

import br.com.pausa.core.AccessDecision
import br.com.pausa.core.FocusWindow
import br.com.pausa.core.Profile
import br.com.pausa.core.monitor.MonitorBackendKind
import br.com.pausa.core.monitor.ReturnLaunchStatus
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScreenTimeGatewayTest {
    @Test
    fun `simulated gateway stays isolated from native backends and never opens real apps`() = runTest {
        val gateway = SimulatedScreenTimeGateway()
        assertEquals(MonitorBackendKind.SIMULATED, gateway.backend)
        assertEquals(MonitorAuthorization.Simulated, gateway.refreshAuthorization())
        assertEquals(SettingsLaunchResult.UNAVAILABLE, gateway.openAuthorizationSettings())
        assertEquals(2, gateway.listSelectableApps().size)

        val launch = gateway.launchAuthorizedApp("com.example.social")
        assertFalse(launch.launched)
        assertEquals(ReturnLaunchStatus.UNAVAILABLE, launch.status)

        assertFailsWith<IllegalArgumentException> {
            gateway.syncPolicy(
                ScreenTimePolicySnapshot(
                    backend = MonitorBackendKind.ANDROID_ACCESSIBILITY,
                    active = true,
                    policyRevision = 1L,
                    profile = Profile.NORMAL,
                    period = "2026-11-28",
                    budgetGeneration = "gen-1",
                    remainingMs = 10_000L,
                    focusWindow = FocusWindow.create(),
                    selection = NativeSelectionState.PackageList(setOf("com.example.social")),
                    accessDecision = AccessDecision.ALLOWED,
                ),
            )
        }
    }

    @Test
    fun `apple app group codec roundtrips bounded snapshots and rejects invalid schemas`() {
        val policy = ApplePolicySnapshotPayload(
            monitorId = "mon-1",
            policyRevision = 4L,
            profile = Profile.NORMAL.name,
            period = "2026-11-28",
            budgetGeneration = "gen-norm-4",
            remainingMs = 300_000L,
            active = true,
            focusEnabled = true,
            focusStartMinute = 22 * 60,
            focusEndMinute = 7 * 60,
            opaqueSelectionCount = 3,
            issuedAtMs = 1_795_800_000_000L,
        )
        val decodedPolicy = AppleAppGroupCodec.decodePolicy(AppleAppGroupCodec.encodePolicy(policy))
        assertEquals(policy, decodedPolicy)

        val event = ApplePendingEventPayload(
            eventId = "evt-1",
            monitorId = "mon-1",
            period = "2026-11-28",
            profile = Profile.NORMAL.name,
            budgetGeneration = "gen-norm-4",
            policyRevision = 4L,
            cumulativeThresholdMs = 60_000L,
        )
        val decodedEvents = AppleAppGroupCodec.decodePendingEvents(AppleAppGroupCodec.encodePendingEvents(listOf(event)))
        assertEquals(listOf(event), decodedEvents)
        assertTrue(decodedEvents.single().toCoreEvent().cumulativeThresholdMs == 60_000L)

        assertFailsWith<IllegalArgumentException> {
            AppleAppGroupCodec.decodePolicy("{\"schemaVersion\":99}")
        }
    }
}
