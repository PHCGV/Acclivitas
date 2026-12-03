package br.com.pausa.core

import org.junit.Assert.*
import org.junit.Test

class QuizTest {
    private val bank = (1..12).map { Question("q$it", "Rotina", "Question $it", listOf("yes", "no", "maybe", "never"), 0, "Explanation") }

    @Test fun `quiz selects five unique questions and avoids previous questions when possible`() {
        val previous = bank.take(5).map { it.id }.toSet()
        val selected = QuizRules.select(bank, previous, kotlin.random.Random(1))
        assertEquals(5, selected.size)
        assertEquals(5, selected.map { it.id }.distinct().size)
        assertTrue(selected.none { it.id in previous })
    }

    @Test fun `answers are scored against actual question keys`() {
        assertEquals(4, QuizRules.score(bank.take(5), listOf(0, 0, 1, 0, 0)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `incomplete quiz cannot be graded`() { QuizRules.score(bank.take(5), listOf(0, 0)) }

    @Test(expected = IllegalArgumentException::class)
    fun `out of range choice cannot be graded`() { QuizRules.score(bank.take(5), listOf(0, 0, 0, 0, 4)) }
}
