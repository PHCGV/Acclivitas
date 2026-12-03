package br.com.pausa.core

import kotlinx.datetime.LocalDate
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class StudyReviewSelectionTest {
    @Test fun reviewPrioritizesDueItemsAndNeverDuplicatesOrRepeatsPreviousWhenPossible() {
        val bank = (1..12).map { StudyItem("q$it", ExerciseKind.TEXT, "Pergunta $it", "a", accepted = listOf("a"), explanation = "a") }
        val progress = (1..4).map { QuestionProgress("q$it", seen = 1, due = LocalDate.parse("2026-11-27"), lastAnswered = it.toLong()) }
        val result = ReviewRules.selectStudyItems(bank, progress, LocalDate.parse("2026-11-28"), setOf("q1"), Random(1))
        assertEquals(5, result.size)
        assertEquals(5, result.map { it.id }.distinct().size)
        assertEquals(listOf("q2", "q3", "q4"), result.take(3).map { it.id })
        assertTrue(result.none { it.id == "q1" })
        assertFailsWith<IllegalArgumentException> {
            ReviewRules.selectStudyItems(bank.take(4), progress, LocalDate.parse("2026-11-28"), emptySet())
        }
    }
}
