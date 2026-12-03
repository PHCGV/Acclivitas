package br.com.pausa.core

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FocusReviewTest {
    @Test fun `focus includes start excludes end and crosses midnight`() {
        val focus = FocusWindow.create(true, 22 * 60, 7 * 60)
        assertFalse(focus.contains(LocalDateTime.parse("2026-11-03T21:59")))
        assertTrue(focus.contains(LocalDateTime.parse("2026-11-03T22:00")))
        assertTrue(focus.contains(LocalDateTime.parse("2026-11-04T06:59")))
        assertFalse(focus.contains(LocalDateTime.parse("2026-11-04T07:00")))
        assertEquals(LocalDateTime.parse("2026-11-04T07:00"), focus.endsAt(LocalDateTime.parse("2026-11-03T23:00")))
        val daytime = FocusWindow.create(true, 540, 600)
        assertTrue(daytime.contains(LocalDateTime.parse("2026-11-03T09:00")))
        assertFalse(daytime.contains(LocalDateTime.parse("2026-11-03T10:00")))
        assertFalse(daytime.withEnabled(false).contains(LocalDateTime.parse("2026-11-03T09:30")))
    }

    @Test fun `equal focus times rejected`() {
        assertFailsWith<IllegalArgumentException> { FocusWindow.create(true, 600, 600) }
    }

    @Test fun `create rejects 14 minute focus window`() {
        assertFailsWith<IllegalArgumentException> { FocusWindow.create(true, 540, 554) }
        assertFailsWith<IllegalArgumentException> { FocusWindow.create(true, 23 * 60 + 50, 4) }
    }

    @Test fun `create accepts 15 minute focus window`() {
        val daytime = FocusWindow.create(true, 540, 555)
        assertTrue(daytime.contains(LocalDateTime.parse("2026-11-03T09:00")))
        assertFalse(daytime.contains(LocalDateTime.parse("2026-11-03T09:15")))
        val overnight = FocusWindow.create(true, 23 * 60 + 50, 5)
        assertTrue(overnight.contains(LocalDateTime.parse("2026-11-03T23:50")))
        assertTrue(overnight.contains(LocalDateTime.parse("2026-11-04T00:04")))
        assertFalse(overnight.contains(LocalDateTime.parse("2026-11-04T00:05")))
    }

    @Test fun `restore preserves historical 5 minute focus window with exclusive end and midnight crossing`() {
        val daytime = FocusWindow.restore(true, 540, 545)
        assertTrue(daytime.contains(LocalDateTime.parse("2026-11-03T09:00")))
        assertTrue(daytime.contains(LocalDateTime.parse("2026-11-03T09:04")))
        assertFalse(daytime.contains(LocalDateTime.parse("2026-11-03T09:05")))
        assertEquals(LocalDateTime.parse("2026-11-03T09:05"), daytime.endsAt(LocalDateTime.parse("2026-11-03T09:00")))

        val overnight = FocusWindow.restore(true, 23 * 60 + 58, 3)
        assertFalse(overnight.contains(LocalDateTime.parse("2026-11-03T23:57")))
        assertTrue(overnight.contains(LocalDateTime.parse("2026-11-03T23:58")))
        assertTrue(overnight.contains(LocalDateTime.parse("2026-11-04T00:02")))
        assertFalse(overnight.contains(LocalDateTime.parse("2026-11-04T00:03")))
        assertEquals(LocalDateTime.parse("2026-11-04T00:03"), overnight.endsAt(LocalDateTime.parse("2026-11-03T23:59")))
        assertEquals(LocalDateTime.parse("2026-11-04T00:03"), overnight.endsAt(LocalDateTime.parse("2026-11-04T00:00")))
        assertNull(overnight.endsAt(LocalDateTime.parse("2026-11-04T00:03")))
    }

    @Test fun `access decision prioritizes pause and focus before balance`() {
        val now = LocalDateTime.parse("2026-11-03T09:30")
        val focus = FocusWindow.create(true, 540, 600)
        assertEquals(AccessDecision.PAUSED, AccessDecision.evaluate(false, true, 60_000, focus, now))
        assertEquals(AccessDecision.UNSELECTED, AccessDecision.evaluate(true, false, 60_000, focus, now))
        assertEquals(AccessDecision.FOCUS, AccessDecision.evaluate(true, true, 60_000, focus, now))
        assertEquals(AccessDecision.EXHAUSTED, AccessDecision.evaluate(true, true, 0, FocusWindow.create(), now))
        assertEquals(AccessDecision.ALLOWED, AccessDecision.evaluate(true, true, 1, FocusWindow.create(), now))
    }

    @Test fun `review intervals are one three seven and error resets streak`() {
        val day = LocalDate.parse("2026-11-03")
        var progress = QuestionProgress("q01")
        listOf(1, 3, 7, 7).forEach { interval ->
            progress = progress.answer(true, day, 1000)
            assertEquals(day.plus(interval, DateTimeUnit.DAY), progress.due)
        }
        progress = progress.answer(false, day, 2000)
        assertEquals(0, progress.streak)
        assertEquals(1, progress.errors)
        assertEquals(day.plus(1, DateTimeUnit.DAY), progress.due)
    }

    @Test fun `quiz selects three due and two unseen avoids todays last five`() {
        val bank = (1..12).map { Question("q$it", "topic", "prompt $it", listOf("a", "b", "c", "d"), 0, "explanation") }
        val day = LocalDate.parse("2026-11-03")
        val progress = (1..6).map { QuestionProgress("q$it", seen = 1, due = day, lastAnswered = it.toLong()) }
        val selected = ReviewRules.select(bank, progress, day, setOf("q4", "q5", "q6"), Random(1))
        assertEquals(5, selected.size)
        assertEquals(setOf("q1", "q2", "q3"), selected.take(3).map { it.id }.toSet())
        assertTrue(selected.drop(3).all { it.id !in progress.map { p -> p.questionId } })
        assertTrue(selected.none { it.id in setOf("q4", "q5", "q6") })
        assertEquals(5, selected.map { it.id }.distinct().size)
    }
}
