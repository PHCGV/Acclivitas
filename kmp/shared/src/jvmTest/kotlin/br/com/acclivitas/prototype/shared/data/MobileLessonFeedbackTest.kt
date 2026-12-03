package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.presentation.MobileLessonFeedback
import br.com.pausa.core.StudySource
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudyRules
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class MobileLessonFeedbackTest {
    @Test fun sixEffectiveTasksHaveAuthoredPairsAndUnknownSnapshotsKeepTheirOwnFeedback() = runTest {
        val catalog = PackagedCurriculumCatalog()
        catalog.initialize()
        val original = catalog.loadEntry(StudySource.Lesson(MobileFirstLesson.LESSON_ID))!!.items
        val mobile = MobileFirstLesson.items(original)
        val tasks = mobile + MobileFirstLesson.replacement(mobile.last())
        val expectedPairs = listOf("Maya" to "Maya", "Leo" to "Leo", "I'm" to "Eu sou",
            "Sam" to "Sam", "Nice to meet you" to "Prazer em conhecer você", "Nice to meet you" to "Prazer em conhecer você")
        tasks.zip(expectedPairs).forEach { (item, pair) ->
            val model = assertNotNull(MobileLessonFeedback.forItem(item), item.id)
            assertEquals(pair.first, model.english.substring(model.englishFocus))
            assertEquals(pair.second, model.portuguese.substring(model.portugueseFocus))
            assertTrue(MobileLessonLexicon.english(model.english).words.isNotEmpty())
            assertNull(MobileLessonFeedback.forItem(item.copy(id = "unknown:${item.id}")))
            assertNull(MobileLessonFeedback.forItem(item.copy(reference = "Different snapshot")))
        }
        assertTrue(original.all { MobileLessonFeedback.forItem(it) == null })
        val sam = mobile[3]
        val snapshot = sam.copy()
        val example = assertNotNull(MobileLessonFeedback.forItem(sam))
        assertTrue(StudyRules.correct(sam, StudyAnswer.Text(example.english)))
        assertTrue(StudyRules.correct(sam, StudyAnswer.Text(assertNotNull(example.alternativeEnglish))))
        assertEquals(snapshot, sam)
        assertNull(MobileLessonFeedback.forItem(sam.copy(accepted = listOf("My name is Sam."))))
        assertNull(MobileLessonFeedback.forItem(mobile.first().copy(correctIndex = 0)))
        assertEquals("Nice to meet you.", MobileLessonFeedback.forItem(tasks.last())!!.english)
    }
}
