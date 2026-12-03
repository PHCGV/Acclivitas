package br.com.pausa.core.monitor

import br.com.pausa.core.AccessDecision
import br.com.pausa.core.FocusWindow
import br.com.pausa.core.Profile
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ForegroundUsageTrackerTest {
    private val selectedApp = "com.example.social"
    private val otherApp = "com.example.reader"

    private fun context(
        observerEpoch: Long = 1L,
        policyRevision: Long = 1L,
        profile: Profile = Profile.DEMO,
        budgetGeneration: String = "gen-1",
        selectedPackages: Set<String> = setOf(selectedApp),
        screenUnlocked: Boolean = true,
        accessDecision: AccessDecision = AccessDecision.ALLOWED,
    ): ObservedUsageContext = ObservedUsageContext(
        observerEpoch = observerEpoch,
        policyRevision = policyRevision,
        profile = profile,
        budgetGeneration = budgetGeneration,
        selectedPackages = selectedPackages,
        screenUnlocked = screenUnlocked,
        accessDecision = accessDecision,
    )

    private fun sample(
        monotonicMs: Long,
        packageName: String = selectedApp,
        context: ObservedUsageContext = context(),
    ): ForegroundSample = ForegroundSample(
        monotonicMs = monotonicMs,
        packageName = packageName,
        context = context,
    )

    @Test fun `first sample anchors and consecutive same-context samples up to 2500ms emit monotonic intervals`() {
        val tracker = ForegroundUsageTracker()

        assertNull(tracker.record(sample(1_000L)))

        val first = assertNotNull(tracker.record(sample(2_000L)))
        assertEquals(1L, first.observerEpoch)
        assertEquals(1L, first.sequence)
        assertEquals(selectedApp, first.packageName)
        assertEquals(1_000L, first.startMonotonicMs)
        assertEquals(2_000L, first.endMonotonicMs)
        assertEquals(1_000L, first.durationMs)

        val boundary = assertNotNull(tracker.record(sample(4_500L)))
        assertEquals(2L, boundary.sequence)
        assertEquals(2_000L, boundary.startMonotonicMs)
        assertEquals(4_500L, boundary.endMonotonicMs)
        assertEquals(2_500L, boundary.durationMs)
    }

    @Test fun `gap above 2500ms does not bill elapsed silence and re-anchors on new valid sample`() {
        val tracker = ForegroundUsageTracker()

        assertNull(tracker.record(sample(1_000L)))
        assertNull(tracker.record(sample(3_501L)))

        val resumed = assertNotNull(tracker.record(sample(4_501L)))
        assertEquals(1L, resumed.sequence)
        assertEquals(3_501L, resumed.startMonotonicMs)
        assertEquals(4_501L, resumed.endMonotonicMs)
    }

    @Test fun `screen lock focus pause and unselected app discard anchor without billing unauthorized period`() {
        val tracker = ForegroundUsageTracker()
        val focus = FocusWindow.create(enabled = true, startMinute = 22 * 60, endMinute = 23 * 60)
        val inFocus = AccessDecision.evaluate(true, true, 30_000L, focus, LocalDateTime.parse("2026-11-28T22:15"))

        assertNull(tracker.record(sample(1_000L)))
        assertNull(tracker.record(sample(2_000L, context = context(screenUnlocked = false))))
        assertNull(tracker.state.anchor)

        assertNull(tracker.record(sample(3_000L)))
        assertNull(tracker.record(sample(4_000L, context = context(accessDecision = inFocus))))
        assertNull(tracker.state.anchor)

        assertNull(tracker.record(sample(5_000L)))
        assertNull(tracker.record(sample(6_000L, context = context(accessDecision = AccessDecision.PAUSED))))
        assertNull(tracker.state.anchor)

        assertNull(tracker.record(sample(7_000L)))
        assertNull(tracker.record(sample(8_000L, packageName = otherApp)))
        assertNull(tracker.state.anchor)

        assertNull(tracker.record(sample(9_000L)))
        val allowedInterval = assertNotNull(tracker.record(sample(10_000L)))
        assertEquals(1L, allowedInterval.sequence)
        assertEquals(9_000L, allowedInterval.startMonotonicMs)
        assertEquals(10_000L, allowedInterval.endMonotonicMs)
    }

    @Test fun `context transitions discard in-transit interval and re-anchor on new valid context`() {
        val tracker = ForegroundUsageTracker()
        val twoSelected = context(selectedPackages = setOf(selectedApp, otherApp))

        assertNull(tracker.record(sample(1_000L, packageName = selectedApp, context = twoSelected)))
        assertNull(tracker.record(sample(2_000L, packageName = otherApp, context = twoSelected)))
        val otherAppInterval = assertNotNull(tracker.record(sample(3_000L, packageName = otherApp, context = twoSelected)))
        assertEquals(otherApp, otherAppInterval.packageName)
        assertEquals(1L, otherAppInterval.sequence)
        assertEquals(2_000L, otherAppInterval.startMonotonicMs)
        assertEquals(3_000L, otherAppInterval.endMonotonicMs)

        assertNull(tracker.record(sample(4_000L, packageName = otherApp, context = twoSelected.copy(policyRevision = 2L))))
        assertNull(tracker.record(sample(5_000L, packageName = otherApp, context = twoSelected.copy(policyRevision = 2L, budgetGeneration = "gen-2"))))
        assertNull(tracker.record(sample(6_000L, packageName = otherApp, context = twoSelected.copy(policyRevision = 2L, budgetGeneration = "gen-2", profile = Profile.NORMAL))))

        val afterChanges = assertNotNull(
            tracker.record(
                sample(7_000L, packageName = otherApp, context = twoSelected.copy(policyRevision = 2L, budgetGeneration = "gen-2", profile = Profile.NORMAL)),
            ),
        )
        assertEquals(2L, afterChanges.sequence)
        assertEquals(Profile.NORMAL, afterChanges.profile)
        assertEquals("gen-2", afterChanges.budgetGeneration)
        assertEquals(2L, afterChanges.policyRevision)
        assertEquals(6_000L, afterChanges.startMonotonicMs)
        assertEquals(7_000L, afterChanges.endMonotonicMs)
    }

    @Test fun `reconnection resets sequence for new epoch even when monotonic clock resets while epoch rollback is ignored`() {
        val tracker = ForegroundUsageTracker()

        assertNull(tracker.record(sample(50_000L, context = context(observerEpoch = 1L))))
        val epoch1Interval = assertNotNull(tracker.record(sample(51_000L, context = context(observerEpoch = 1L))))
        assertEquals(1L, epoch1Interval.observerEpoch)
        assertEquals(1L, epoch1Interval.sequence)

        assertNull(tracker.record(sample(300L, context = context(observerEpoch = 2L))))
        val epoch2Interval = assertNotNull(tracker.record(sample(1_300L, context = context(observerEpoch = 2L))))
        assertEquals(2L, epoch2Interval.observerEpoch)
        assertEquals(1L, epoch2Interval.sequence)
        assertEquals(300L, epoch2Interval.startMonotonicMs)
        assertEquals(1_300L, epoch2Interval.endMonotonicMs)

        assertNull(tracker.record(sample(1_800L, context = context(observerEpoch = 1L))))
        assertEquals(2L, tracker.state.observerEpoch)
        assertEquals(1L, tracker.state.lastSequence)
        assertNull(tracker.state.anchor)
    }

    @Test fun `duplicate equal timestamp and backward monotonic rollback never emit intervals`() {
        val tracker = ForegroundUsageTracker()

        assertNull(tracker.record(sample(5_000L)))
        assertNull(tracker.record(sample(5_000L)))
        assertNull(tracker.record(sample(4_000L)))
        assertNull(tracker.state.anchor)

        assertNull(tracker.record(sample(6_000L)))
        val interval = assertNotNull(tracker.record(sample(7_000L)))
        assertEquals(6_000L, interval.startMonotonicMs)
        assertEquals(7_000L, interval.endMonotonicMs)
    }

    @Test fun `reset removes reference without inventing time and preserves active epoch sequence`() {
        val tracker = ForegroundUsageTracker()

        assertNull(tracker.record(sample(1_000L)))
        val first = assertNotNull(tracker.record(sample(2_000L)))
        assertEquals(1L, first.sequence)

        tracker.reset()
        assertNull(tracker.state.anchor)

        assertNull(tracker.record(sample(2_500L)))
        val second = assertNotNull(tracker.record(sample(3_500L)))
        assertEquals(2L, second.sequence)
        assertEquals(2_500L, second.startMonotonicMs)
        assertEquals(3_500L, second.endMonotonicMs)
    }

    @Test fun `sequence counter and large monotonic timestamps never overflow`() {
        val tracker = ForegroundUsageTracker(
            initialState = ForegroundTrackerState(
                observerEpoch = 1L,
                lastSequence = Long.MAX_VALUE - 1L,
            ),
        )

        assertNull(tracker.record(sample(Long.MAX_VALUE - 2_000L)))
        val maxInterval = assertNotNull(tracker.record(sample(Long.MAX_VALUE - 1_000L)))
        assertEquals(Long.MAX_VALUE, maxInterval.sequence)
        assertEquals(1_000L, maxInterval.durationMs)

        assertNull(tracker.record(sample(Long.MAX_VALUE)))
        assertEquals(Long.MAX_VALUE, tracker.state.lastSequence)
        assertNull(tracker.state.anchor)
    }
}
