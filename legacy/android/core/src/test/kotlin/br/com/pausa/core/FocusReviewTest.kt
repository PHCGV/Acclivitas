package br.com.pausa.core

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.*
import org.junit.Test

class FocusReviewTest {
    @Test fun `focus includes start excludes end and crosses midnight`() {
        val focus = FocusWindow(true, 22 * 60, 7 * 60)
        assertFalse(focus.contains(LocalDateTime.parse("2026-11-03T21:59")))
        assertTrue(focus.contains(LocalDateTime.parse("2026-11-03T22:00")))
        assertTrue(focus.contains(LocalDateTime.parse("2026-11-04T06:59")))
        assertFalse(focus.contains(LocalDateTime.parse("2026-11-04T07:00")))
        assertEquals(LocalDateTime.parse("2026-11-04T07:00"), focus.endsAt(LocalDateTime.parse("2026-11-03T23:00")))
        val daytime = FocusWindow(true, 540, 600)
        assertTrue(daytime.contains(LocalDateTime.parse("2026-11-03T09:00")))
        assertFalse(daytime.contains(LocalDateTime.parse("2026-11-03T10:00")))
        assertFalse(daytime.copy(enabled = false).contains(LocalDateTime.parse("2026-11-03T09:30")))
    }

    @Test(expected = IllegalArgumentException::class) fun `equal focus times rejected`() { FocusWindow(true, 600, 600) }

    @Test fun `access decision prioritizes pause and focus before balance`() {
        val now = LocalDateTime.parse("2026-11-03T09:30")
        val focus = FocusWindow(true, 540, 600)
        assertEquals(AccessDecision.PAUSED, AccessDecision.evaluate(false, true, 60_000, focus, now))
        assertEquals(AccessDecision.UNSELECTED, AccessDecision.evaluate(true, false, 60_000, focus, now))
        assertEquals(AccessDecision.FOCUS, AccessDecision.evaluate(true, true, 60_000, focus, now))
        assertEquals(AccessDecision.EXHAUSTED, AccessDecision.evaluate(true, true, 0, FocusWindow(), now))
        assertEquals(AccessDecision.ALLOWED, AccessDecision.evaluate(true, true, 1, FocusWindow(), now))
    }

    @Test fun `review intervals are one three seven and error resets streak`() {
        val day = LocalDate.parse("2026-11-03")
        var progress = QuestionProgress("q01")
        listOf(1L, 3L, 7L, 7L).forEach { interval ->
            progress = progress.answer(true, day, 1000)
            assertEquals(day.plusDays(interval), progress.due)
        }
        progress = progress.answer(false, day, 2000)
        assertEquals(0, progress.streak)
        assertEquals(1, progress.errors)
        assertEquals(day.plusDays(1), progress.due)
    }

    @Test fun `quiz selects three due and two unseen avoids todays last five`() {
        val bank = (1..12).map { Question("q$it", "topic", "prompt $it", listOf("a", "b", "c", "d"), 0, "explanation") }
        val day = LocalDate.parse("2026-11-03")
        val progress = (1..6).map { QuestionProgress("q$it", seen = 1, due = day, lastAnswered = it.toLong()) }
        val selected = ReviewRules.select(bank, progress, day, setOf("q4", "q5", "q6"))
        assertEquals(5, selected.size)
        assertEquals(setOf("q1", "q2", "q3"), selected.take(3).map { it.id }.toSet())
        assertTrue(selected.drop(3).all { it.id !in progress.map { p -> p.questionId } })
        assertTrue(selected.none { it.id in setOf("q4", "q5", "q6") })
        assertEquals(5, selected.map { it.id }.distinct().size)
    }
}
