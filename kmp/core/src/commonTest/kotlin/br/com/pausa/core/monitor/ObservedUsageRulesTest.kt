package br.com.pausa.core.monitor

import br.com.pausa.core.AccessDecision
import br.com.pausa.core.Budget
import br.com.pausa.core.FocusWindow
import br.com.pausa.core.Profile
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ObservedUsageRulesTest {
    private val selectedApp = "com.example.social"
    private val defaultDay = "2026-11-28"
    private val defaultGeneration = "gen-1"

    private fun demoBudget(remainingMs: Long = 60_000L, consumedMs: Long = 0L): Budget =
        Budget(
            profile = Profile.DEMO,
            period = defaultDay,
            generation = defaultGeneration,
            baseMs = 60_000L,
            remainingMs = remainingMs,
            consumedMs = consumedMs,
            rewardCount = 2,
        )

    private fun allowedContext(
        observerEpoch: Long = 1L,
        policyRevision: Long = 1L,
        profile: Profile = Profile.DEMO,
        budgetGeneration: String = defaultGeneration,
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

    private fun interval(
        sequence: Long = 1L,
        startMs: Long = 1_000L,
        endMs: Long = 2_000L,
        observerEpoch: Long = 1L,
        policyRevision: Long = 1L,
        profile: Profile = Profile.DEMO,
        budgetGeneration: String = defaultGeneration,
        packageName: String = selectedApp,
    ): ObservedUsageInterval = ObservedUsageInterval(
        observerEpoch = observerEpoch,
        sequence = sequence,
        profile = profile,
        budgetGeneration = budgetGeneration,
        policyRevision = policyRevision,
        packageName = packageName,
        startMonotonicMs = startMs,
        endMonotonicMs = endMs,
    )

    @Test fun `sequential back-to-back intervals consume budget and advance cursor without touching grants`() {
        val initialBudget = demoBudget(remainingMs = 60_000L, consumedMs = 0L)
        val initialCursor = ObservedUsageCursor.start(observerEpoch = 1L, connectedAtMonotonicMs = 1_000L)
        val context = allowedContext()

        val first = ObservedUsageRules.consume(
            budget = initialBudget,
            cursor = initialCursor,
            interval = interval(sequence = 1L, startMs = 1_000L, endMs = 2_000L),
            context = context,
        )
        assertTrue(first.applied)
        assertEquals(ObservedConsumptionStatus.APPLIED, first.status)
        assertEquals(1_000L, first.consumedMs)
        assertEquals(59_000L, first.budget.remainingMs)
        assertEquals(1_000L, first.budget.consumedMs)
        assertEquals(initialBudget.rewardCount, first.budget.rewardCount)
        assertEquals(1L, first.cursor.lastSequence)
        assertEquals(2_000L, first.cursor.lastEndMonotonicMs)

        val second = ObservedUsageRules.consume(
            budget = first.budget,
            cursor = first.cursor,
            interval = interval(sequence = 2L, startMs = 2_000L, endMs = 3_500L),
            context = context,
        )
        assertTrue(second.applied)
        assertEquals(1_500L, second.consumedMs)
        assertEquals(57_500L, second.budget.remainingMs)
        assertEquals(2_500L, second.budget.consumedMs)
        assertEquals(2L, second.cursor.lastSequence)
        assertEquals(3_500L, second.cursor.lastEndMonotonicMs)
    }

    @Test fun `interval longer than remaining balance clips consumption via TimeRules without negative balance`() {
        val budget = demoBudget(remainingMs = 700L, consumedMs = 59_300L)
        val cursor = ObservedUsageCursor.start(observerEpoch = 1L, connectedAtMonotonicMs = 1_000L)

        val result = ObservedUsageRules.consume(
            budget = budget,
            cursor = cursor,
            interval = interval(sequence = 1L, startMs = 1_000L, endMs = 3_000L),
            context = allowedContext(),
        )
        assertTrue(result.applied)
        assertEquals(700L, result.consumedMs)
        assertEquals(0L, result.budget.remainingMs)
        assertEquals(60_000L, result.budget.consumedMs)
        assertEquals(1L, result.cursor.lastSequence)
        assertEquals(3_000L, result.cursor.lastEndMonotonicMs)
    }

    @Test fun `duplicate and stale sequences are rejected idempotently without mutating budget or cursor`() {
        val budget = demoBudget()
        val cursor = ObservedUsageCursor(
            observerEpoch = 1L,
            connectedAtMonotonicMs = 1_000L,
            lastSequence = 2L,
            lastEndMonotonicMs = 3_000L,
        )
        val context = allowedContext()

        val duplicate = ObservedUsageRules.consume(
            budget = budget,
            cursor = cursor,
            interval = interval(sequence = 2L, startMs = 2_000L, endMs = 3_000L),
            context = context,
        )
        assertFalse(duplicate.applied)
        assertEquals(ObservedConsumptionStatus.REJECTED_DUPLICATE_SEQUENCE, duplicate.status)
        assertEquals(0L, duplicate.consumedMs)
        assertEquals(budget, duplicate.budget)
        assertEquals(cursor, duplicate.cursor)

        val stale = ObservedUsageRules.consume(
            budget = budget,
            cursor = cursor,
            interval = interval(sequence = 1L, startMs = 1_000L, endMs = 2_000L),
            context = context,
        )
        assertFalse(stale.applied)
        assertEquals(ObservedConsumptionStatus.REJECTED_STALE_SEQUENCE, stale.status)
        assertEquals(0L, stale.consumedMs)
        assertEquals(budget, stale.budget)
        assertEquals(cursor, stale.cursor)
    }

    @Test fun `sequence gap is rejected and preserves cursor for missing sequence`() {
        val budget = demoBudget()
        val cursor = ObservedUsageCursor(
            observerEpoch = 1L,
            connectedAtMonotonicMs = 1_000L,
            lastSequence = 1L,
            lastEndMonotonicMs = 2_000L,
        )

        val gap = ObservedUsageRules.consume(
            budget = budget,
            cursor = cursor,
            interval = interval(sequence = 3L, startMs = 3_000L, endMs = 4_000L),
            context = allowedContext(),
        )
        assertFalse(gap.applied)
        assertEquals(ObservedConsumptionStatus.REJECTED_SEQUENCE_GAP, gap.status)
        assertEquals(0L, gap.consumedMs)
        assertEquals(budget, gap.budget)
        assertEquals(cursor, gap.cursor)
    }

    @Test fun `overlapping pre-connection and invalid monotonic bounds are rejected`() {
        val budget = demoBudget()
        val connectedAt = 5_000L
        val initialCursor = ObservedUsageCursor.start(observerEpoch = 1L, connectedAtMonotonicMs = connectedAt)
        val context = allowedContext()

        val preConnection = ObservedUsageRules.consume(
            budget = budget,
            cursor = initialCursor,
            interval = interval(sequence = 1L, startMs = 4_500L, endMs = 5_500L),
            context = context,
        )
        assertFalse(preConnection.applied)
        assertEquals(ObservedConsumptionStatus.REJECTED_OVERLAP_OR_ROLLBACK, preConnection.status)
        assertEquals(budget, preConnection.budget)
        assertEquals(initialCursor, preConnection.cursor)

        val advancedCursor = ObservedUsageCursor(
            observerEpoch = 1L,
            connectedAtMonotonicMs = connectedAt,
            lastSequence = 1L,
            lastEndMonotonicMs = 6_000L,
        )
        val overlapping = ObservedUsageRules.consume(
            budget = budget,
            cursor = advancedCursor,
            interval = interval(sequence = 2L, startMs = 5_900L, endMs = 7_000L),
            context = context,
        )
        assertFalse(overlapping.applied)
        assertEquals(ObservedConsumptionStatus.REJECTED_OVERLAP_OR_ROLLBACK, overlapping.status)
        assertEquals(budget, overlapping.budget)
        assertEquals(advancedCursor, overlapping.cursor)

        val reversedBounds = ObservedUsageRules.consume(
            budget = budget,
            cursor = advancedCursor,
            interval = interval(sequence = 2L, startMs = 7_000L, endMs = 7_000L),
            context = context,
        )
        assertFalse(reversedBounds.applied)
        assertEquals(ObservedConsumptionStatus.REJECTED_INVALID_INTERVAL, reversedBounds.status)
        assertEquals(budget, reversedBounds.budget)

        val negativeStart = ObservedUsageRules.consume(
            budget = budget,
            cursor = initialCursor,
            interval = interval(sequence = 1L, startMs = -100L, endMs = 500L),
            context = context,
        )
        assertFalse(negativeStart.applied)
        assertEquals(ObservedConsumptionStatus.REJECTED_INVALID_INTERVAL, negativeStart.status)
    }

    @Test fun `epoch restart resets sequence and monotonic floor after reboot while rejecting prior epoch`() {
        val budget = demoBudget()
        val oldCursor = ObservedUsageCursor(
            observerEpoch = 1L,
            connectedAtMonotonicMs = 50_000L,
            lastSequence = 12L,
            lastEndMonotonicMs = 62_000L,
        )

        assertFailsWith<IllegalArgumentException> {
            ObservedUsageRules.restartCursor(oldCursor, newEpoch = 1L, connectedAtMonotonicMs = 200L)
        }

        val restarted = ObservedUsageRules.restartCursor(oldCursor, newEpoch = 2L, connectedAtMonotonicMs = 200L)
        assertEquals(2L, restarted.observerEpoch)
        assertEquals(0L, restarted.lastSequence)
        assertEquals(200L, restarted.connectedAtMonotonicMs)
        assertEquals(200L, restarted.lastEndMonotonicMs)

        val staleEpochResult = ObservedUsageRules.consume(
            budget = budget,
            cursor = restarted,
            interval = interval(sequence = 13L, startMs = 62_000L, endMs = 63_000L, observerEpoch = 1L),
            context = allowedContext(observerEpoch = 2L),
        )
        assertFalse(staleEpochResult.applied)
        assertEquals(ObservedConsumptionStatus.REJECTED_EPOCH_MISMATCH, staleEpochResult.status)
        assertEquals(budget, staleEpochResult.budget)
        assertEquals(restarted, staleEpochResult.cursor)

        val freshEpochResult = ObservedUsageRules.consume(
            budget = budget,
            cursor = restarted,
            interval = interval(sequence = 1L, startMs = 200L, endMs = 1_200L, observerEpoch = 2L),
            context = allowedContext(observerEpoch = 2L),
        )
        assertTrue(freshEpochResult.applied)
        assertEquals(1_000L, freshEpochResult.consumedMs)
        assertEquals(1L, freshEpochResult.cursor.lastSequence)
        assertEquals(1_200L, freshEpochResult.cursor.lastEndMonotonicMs)
    }

    @Test fun `profile generation and policy revision transitions reject in-transit intervals`() {
        val normalDay1 = Budget.fresh(Profile.NORMAL, "2026-11-28", "day-1", minutes = 30)
        val normalDay2 = normalDay1.forDay("2026-11-29", "day-2")
        val cursor = ObservedUsageCursor.start(observerEpoch = 1L, connectedAtMonotonicMs = 1_000L)

        val staleGeneration = ObservedUsageRules.consume(
            budget = normalDay2,
            cursor = cursor,
            interval = interval(sequence = 1L, profile = Profile.NORMAL, budgetGeneration = "day-1"),
            context = allowedContext(profile = Profile.NORMAL, budgetGeneration = "day-2"),
        )
        assertFalse(staleGeneration.applied)
        assertEquals(ObservedConsumptionStatus.REJECTED_CONTEXT_MISMATCH, staleGeneration.status)
        assertEquals(normalDay2, staleGeneration.budget)
        assertEquals(cursor, staleGeneration.cursor)

        val profileSwitch = ObservedUsageRules.consume(
            budget = normalDay2,
            cursor = cursor,
            interval = interval(sequence = 1L, profile = Profile.DEMO, budgetGeneration = "day-2"),
            context = allowedContext(profile = Profile.NORMAL, budgetGeneration = "day-2"),
        )
        assertFalse(profileSwitch.applied)
        assertEquals(ObservedConsumptionStatus.REJECTED_CONTEXT_MISMATCH, profileSwitch.status)

        val staleRevision = ObservedUsageRules.consume(
            budget = normalDay2,
            cursor = cursor,
            interval = interval(sequence = 1L, profile = Profile.NORMAL, budgetGeneration = "day-2", policyRevision = 1L),
            context = allowedContext(profile = Profile.NORMAL, budgetGeneration = "day-2", policyRevision = 2L),
        )
        assertFalse(staleRevision.applied)
        assertEquals(ObservedConsumptionStatus.REJECTED_CONTEXT_MISMATCH, staleRevision.status)
    }

    @Test fun `pause focus unselected package exhausted balance and screen lock block consumption`() {
        val budget = demoBudget()
        val cursor = ObservedUsageCursor.start(observerEpoch = 1L, connectedAtMonotonicMs = 1_000L)
        val focus = FocusWindow.create(enabled = true, startMinute = 9 * 60, endMinute = 10 * 60)
        val focusTime = LocalDateTime.parse("2026-11-28T09:30")
        val nextInterval = interval(sequence = 1L, startMs = 1_000L, endMs = 2_000L)

        val pausedDecision = AccessDecision.evaluate(false, true, budget.remainingMs, focus, focusTime)
        val pausedResult = ObservedUsageRules.consume(
            budget = budget,
            cursor = cursor,
            interval = nextInterval,
            context = allowedContext(accessDecision = pausedDecision),
        )
        assertFalse(pausedResult.applied)
        assertEquals(ObservedConsumptionStatus.REJECTED_ACCESS_DENIED, pausedResult.status)

        val focusDecision = AccessDecision.evaluate(true, true, budget.remainingMs, focus, focusTime)
        val focusResult = ObservedUsageRules.consume(
            budget = budget,
            cursor = cursor,
            interval = nextInterval,
            context = allowedContext(accessDecision = focusDecision),
        )
        assertFalse(focusResult.applied)
        assertEquals(ObservedConsumptionStatus.REJECTED_ACCESS_DENIED, focusResult.status)

        val exhaustedDecision = AccessDecision.evaluate(true, true, 0L, FocusWindow.create(), focusTime)
        val exhaustedResult = ObservedUsageRules.consume(
            budget = budget.copy(remainingMs = 0L),
            cursor = cursor,
            interval = nextInterval,
            context = allowedContext(accessDecision = exhaustedDecision),
        )
        assertFalse(exhaustedResult.applied)
        assertEquals(ObservedConsumptionStatus.REJECTED_ACCESS_DENIED, exhaustedResult.status)

        val lockedResult = ObservedUsageRules.consume(
            budget = budget,
            cursor = cursor,
            interval = nextInterval,
            context = allowedContext(screenUnlocked = false),
        )
        assertFalse(lockedResult.applied)
        assertEquals(ObservedConsumptionStatus.REJECTED_SCREEN_LOCKED, lockedResult.status)

        val unselectedResult = ObservedUsageRules.consume(
            budget = budget,
            cursor = cursor,
            interval = nextInterval,
            context = allowedContext(selectedPackages = setOf("com.other.app")),
        )
        assertFalse(unselectedResult.applied)
        assertEquals(ObservedConsumptionStatus.REJECTED_PACKAGE_UNSELECTED, unselectedResult.status)
    }

    @Test fun `cursor sequence at Long MAX_VALUE cannot overflow`() {
        val budget = demoBudget()
        val maxCursor = ObservedUsageCursor(
            observerEpoch = 1L,
            connectedAtMonotonicMs = 0L,
            lastSequence = Long.MAX_VALUE,
            lastEndMonotonicMs = 10_000L,
        )

        val result = ObservedUsageRules.consume(
            budget = budget,
            cursor = maxCursor,
            interval = interval(sequence = Long.MAX_VALUE, startMs = 10_000L, endMs = 11_000L),
            context = allowedContext(),
        )
        assertFalse(result.applied)
        assertEquals(ObservedConsumptionStatus.REJECTED_SEQUENCE_OVERFLOW, result.status)
        assertEquals(budget, result.budget)
        assertEquals(maxCursor, result.cursor)
    }
}
