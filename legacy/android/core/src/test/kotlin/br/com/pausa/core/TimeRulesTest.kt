package br.com.pausa.core

import org.junit.Assert.*
import org.junit.Test

class TimeRulesTest {
    @Test fun `shared budget is consumed only during selected foreground usage`() {
        val initial = Budget.fresh(Profile.DEMO, "2026-11-03", "cycle-1")
        val afterInstagram = TimeRules.consume(initial, 20_000, true, true)
        val afterOtherApp = TimeRules.consume(afterInstagram, 90_000, false, true)
        val afterLock = TimeRules.consume(afterOtherApp, 90_000, true, false)
        val afterTikTok = TimeRules.consume(afterLock, 40_000, true, true)
        assertEquals(0L, afterTikTok.remainingMs)
        assertEquals(60_000L, afterTikTok.consumedMs)
    }

    @Test fun `overshoot cannot make balance negative or overcount actual usage`() {
        val result = TimeRules.consume(Budget.fresh(Profile.DEMO, "day", "g"), 100_000, true, true)
        assertEquals(0L, result.remainingMs)
        assertEquals(60_000L, result.consumedMs)
    }

    @Test fun `three answers fail and four or five earn a bonus`() {
        val budget = Budget.fresh(Profile.DEMO, "day", "g")
        assertEquals(0L, TimeRules.reward(budget, 3).grantedMs)
        assertEquals(30_000L, TimeRules.reward(budget, 4).grantedMs)
        assertEquals(30_000L, TimeRules.reward(budget, 5).grantedMs)
    }

    @Test fun `normal profile has five minute bonuses and six grants maximum`() {
        var budget = Budget.fresh(Profile.NORMAL, "day", "g", 60)
        repeat(6) { budget = TimeRules.reward(budget, 5).budget }
        assertEquals(5_400_000L, budget.remainingMs)
        assertEquals(6, budget.rewardCount)
        assertEquals(0L, TimeRules.reward(budget, 5).grantedMs)
    }

    @Test fun `a new normal day resets budget without carrying bonus`() {
        val yesterday = TimeRules.reward(Budget.fresh(Profile.NORMAL, "2026-11-02", "old"), 5).budget
        val today = yesterday.forDay("2026-11-03", "new")
        assertEquals(1_800_000L, today.remainingMs)
        assertEquals(0, today.rewardCount)
        assertEquals("new", today.generation)
        assertEquals(today, today.forDay("2026-11-03", "unused"))
    }

    @Test fun `demo never resets automatically at midnight`() {
        val budget = TimeRules.consume(Budget.fresh(Profile.DEMO, "yesterday", "g"), 20_000, true, true)
        assertEquals(budget, budget.forDay("today", "new"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `invalid score is rejected`() { TimeRules.reward(Budget.fresh(Profile.DEMO, "d", "g"), 6) }
}
