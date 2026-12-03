package br.com.pausa.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CurriculumAnswerTest {
    @Test
    fun asianCoursesResolveAndUnknownLanguageNeverFallsBackToEnglish() {
        assertEquals("japanese-cefr-1", StudyCourse.selected("ja"))
        assertEquals("korean-cefr-1", StudyCourse.selected("ko"))
        assertEquals("ja-JP", StudyLanguage.from("ja").locale)
        assertFailsWith<IllegalArgumentException> { StudyCourse.selected("xx") }
    }

    @Test
    fun equivalentsAndWholeGapSentencesRespectAuthoredAnswers() {
        val item = StudyItem("gap", ExerciseKind.GAP, "Complete: My name ____ Maya.", "My name is Maya.",
            accepted = listOf("is"), explanation = "Use is.", equivalents = listOf("My name's Maya."))
        assertEquals(AnswerVerdict.CORRECT, StudyRules.verdict(item, StudyAnswer.Text("My name is Maya.")))
        assertEquals(AnswerVerdict.EQUIVALENT, StudyRules.verdict(item, StudyAnswer.Text("My name's Maya.")))
        assertTrue(StudyRules.correct(item, StudyAnswer.Text("is")))
        assertEquals(AnswerVerdict.INCORRECT, StudyRules.verdict(item, StudyAnswer.Text("My name is Leo.")))
    }
}
