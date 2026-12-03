package br.com.pausa.core.monitor

import br.com.pausa.core.AccessDecision
import br.com.pausa.core.Budget
import br.com.pausa.core.Profile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppleThresholdRulesTest {
    private fun normalBudget(remainingMs: Long = 1_800_000L, consumedMs: Long = 0L): Budget =
        Budget(
            profile = Profile.NORMAL,
            period = "2026-11-28",
            generation = "gen-norm-1",
            baseMs = 1_800_000L,
            remainingMs = remainingMs,
            consumedMs = consumedMs,
            rewardCount = 0,
        )

    private fun startCursor(revision: Long = 1L): AppleThresholdCursor =
        AppleThresholdCursor(
            monitorId = "mon-1",
            period = "2026-11-28",
            budgetGeneration = "gen-norm-1",
            policyRevision = revision,
        )

    @Test
    fun `cumulative thresholds deduct only delta and reject duplicate or stale events`() {
        val budget = normalBudget()
        val cursor = startCursor()

        val first = AppleThresholdRules.apply(
            budget = budget,
            cursor = cursor,
            event = AppleThresholdEvent(
                monitorId = "mon-1",
                eventId = "evt-1",
                period = "2026-11-28",
                profile = Profile.NORMAL,
                budgetGeneration = "gen-norm-1",
                policyRevision = 1L,
                cumulativeThresholdMs = 60_000L,
            ),
            activeAccessDecision = AccessDecision.ALLOWED,
        )
        assertTrue(first.applied)
        assertEquals(60_000L, first.consumedMs)
        assertEquals(1_740_000L, first.budget.remainingMs)
        assertEquals(60_000L, first.cursor.appliedCumulativeMs)

        val duplicate = AppleThresholdRules.apply(
            budget = first.budget,
            cursor = first.cursor,
            event = AppleThresholdEvent(
                monitorId = "mon-1",
                eventId = "evt-1",
                period = "2026-11-28",
                profile = Profile.NORMAL,
                budgetGeneration = "gen-norm-1",
                policyRevision = 1L,
                cumulativeThresholdMs = 120_000L,
            ),
            activeAccessDecision = AccessDecision.ALLOWED,
        )
        assertFalse(duplicate.applied)
        assertEquals(AppleThresholdStatus.REJECTED_DUPLICATE_EVENT, duplicate.status)
        assertEquals(first.budget, duplicate.budget)

        val second = AppleThresholdRules.apply(
            budget = first.budget,
            cursor = first.cursor,
            event = AppleThresholdEvent(
                monitorId = "mon-1",
                eventId = "evt-2",
                period = "2026-11-28",
                profile = Profile.NORMAL,
                budgetGeneration = "gen-norm-1",
                policyRevision = 1L,
                cumulativeThresholdMs = 180_000L,
            ),
            activeAccessDecision = AccessDecision.ALLOWED,
        )
        assertTrue(second.applied)
        assertEquals(120_000L, second.consumedMs)
        assertEquals(1_620_000L, second.budget.remainingMs)
        assertEquals(180_000L, second.cursor.appliedCumulativeMs)

        val stale = AppleThresholdRules.apply(
            budget = second.budget,
            cursor = second.cursor,
            event = AppleThresholdEvent(
                monitorId = "mon-1",
                eventId = "evt-3",
                period = "2026-11-28",
                profile = Profile.NORMAL,
                budgetGeneration = "gen-norm-1",
                policyRevision = 1L,
                cumulativeThresholdMs = 120_000L,
            ),
            activeAccessDecision = AccessDecision.ALLOWED,
        )
        assertFalse(stale.applied)
        assertEquals(AppleThresholdStatus.REJECTED_STALE_THRESHOLD, stale.status)
    }

    @Test
    fun `callbacks from prior day or prior policy revision are rejected without charging current budget`() {
        val budget = normalBudget()
        val cursor = startCursor(revision = 2L)

        val oldDay = AppleThresholdRules.apply(
            budget = budget,
            cursor = cursor,
            event = AppleThresholdEvent(
                monitorId = "mon-1",
                eventId = "evt-old",
                period = "2026-11-27",
                profile = Profile.NORMAL,
                budgetGeneration = "gen-norm-1",
                policyRevision = 2L,
                cumulativeThresholdMs = 60_000L,
            ),
            activeAccessDecision = AccessDecision.ALLOWED,
        )
        assertEquals(AppleThresholdStatus.REJECTED_PERIOD_MISMATCH, oldDay.status)
        assertEquals(budget, oldDay.budget)

        val oldRevision = AppleThresholdRules.apply(
            budget = budget,
            cursor = cursor,
            event = AppleThresholdEvent(
                monitorId = "mon-1",
                eventId = "evt-rev",
                period = "2026-11-28",
                profile = Profile.NORMAL,
                budgetGeneration = "gen-norm-1",
                policyRevision = 1L,
                cumulativeThresholdMs = 60_000L,
            ),
            activeAccessDecision = AccessDecision.ALLOWED,
        )
        assertEquals(AppleThresholdStatus.REJECTED_POLICY_MISMATCH, oldRevision.status)
        assertEquals(budget, oldRevision.budget)

        val focusDenied = AppleThresholdRules.apply(
            budget = budget,
            cursor = cursor,
            event = AppleThresholdEvent(
                monitorId = "mon-1",
                eventId = "evt-focus",
                period = "2026-11-28",
                profile = Profile.NORMAL,
                budgetGeneration = "gen-norm-1",
                policyRevision = 2L,
                cumulativeThresholdMs = 60_000L,
            ),
            activeAccessDecision = AccessDecision.FOCUS,
        )
        assertEquals(AppleThresholdStatus.REJECTED_ACCESS_DENIED, focusDenied.status)
        assertEquals(budget, focusDenied.budget)
    }
}
