package br.com.pausa.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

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

    @Test fun `backward day change preserves normal budget without resetting or clearing grants`() {
        val budget = Budget(
            profile = Profile.NORMAL,
            period = "2026-11-27",
            generation = "g1",
            baseMs = 1_800_000L,
            remainingMs = 1_000L,
            consumedMs = 2_000L,
            rewardCount = 6,
        )
        val backward = budget.forDay("2026-11-26", "new")
        assertEquals(budget, backward)
        assertEquals(budget, backward.forDay("2026-11-27", "new"))
    }

    @Test fun `advancing to the next day twice does not renew a second time`() {
        val day1 = TimeRules.reward(
            TimeRules.consume(Budget.fresh(Profile.NORMAL, "2026-11-27", "g1"), 500_000L, true, true),
            5,
        ).budget
        val day2 = day1.forDay("2026-11-28", "g2")
        assertEquals("2026-11-28", day2.period)
        assertEquals("g2", day2.generation)
        assertEquals(1_800_000L, day2.remainingMs)
        assertEquals(0, day2.rewardCount)

        val day2AfterUsage = TimeRules.reward(TimeRules.consume(day2, 120_000L, true, true), 4).budget
        val day2SecondCall = day2AfterUsage.forDay("2026-11-28", "g3")
        assertEquals(day2AfterUsage, day2SecondCall)
    }

    @Test fun `demo never resets automatically at midnight`() {
        val budget = TimeRules.consume(Budget.fresh(Profile.DEMO, "yesterday", "g"), 20_000, true, true)
        assertEquals(budget, budget.forDay("today", "new"))
    }

    @Test fun `invalid score is rejected`() {
        assertFailsWith<IllegalArgumentException> { TimeRules.reward(Budget.fresh(Profile.DEMO, "d", "g"), 6) }
    }
}
