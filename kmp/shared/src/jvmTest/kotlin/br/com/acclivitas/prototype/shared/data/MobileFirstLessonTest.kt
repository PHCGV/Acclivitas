package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.acclivitas.prototype.shared.presentation.mobileRewardPreview
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudySource
import java.nio.file.Files
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class MobileFirstLessonTest {
    private fun answer(session: StudySession): StudyAnswer {
        val item = requireNotNull(session.currentItem)
        return when (item.kind) {
            ExerciseKind.CHOICE, ExerciseKind.LISTEN -> StudyAnswer.Choice(item.correctIndex)
            ExerciseKind.SPEAK -> StudyAnswer.Spoken(item.reference)
            else -> StudyAnswer.Text(item.accepted.first())
        }
    }

    @Test
    fun integratedLessonPersistsCardsSkipAndReviewWithoutRewritingInitialScore() = runTest {
        val folder = Files.createTempDirectory("mobile-first-")
        val database = createAcclivitasDatabaseBuilder(folder.resolve("lesson.db").toString()).build()
        try {
            val repository = RoomStudyRepository(database, PackagedCurriculumCatalog())
            val baseline = repository.initialize()
            assertEquals(baseline.budget.profile.bonusMs, mobileRewardPreview(baseline, MobileFirstLesson.LESSON_ID).amountMs)
            val capped = baseline.copy(budget = baseline.budget.copy(rewardCount = 6))
            assertEquals(0L, mobileRewardPreview(capped, MobileFirstLesson.LESSON_ID).amountMs)
            var current = repository.startStudy(StartStudy(StudySource.Lesson(MobileFirstLesson.LESSON_ID), integratedMobileLesson = true))
            fun progress() = requireNotNull(current.preparation?.mobileLesson)
            suspend fun next(command: MobileLessonCommand) {
                current = repository.advanceMobileLesson(current.id, progress().revision, command)
            }
            assertTrue(current.rewardEligible)
            assertFailsWith<IllegalStateException> { repository.submitAnswer(current.id, current.items[0].id, answer(current)) }
            next(MobileLessonCommand.REVEAL)
            val revealed = progress()
            current = RoomStudyRepository(database, PackagedCurriculumCatalog()).initialize().activeSession!!
            assertEquals(revealed, progress())
            val prior = progress().revision
            next(MobileLessonCommand.REVISIT)
            assertEquals(listOf(1, 0), progress().cardQueue)
            val after = progress()
            repository.advanceMobileLesson(current.id, prior, MobileLessonCommand.REVISIT)
            assertEquals(after, repository.refresh().activeSession!!.preparation!!.mobileLesson)
            for (index in 0..4) {
                while (progress().phase == MobileLessonPhase.CARDS) {
                    next(MobileLessonCommand.REVEAL)
                    next(MobileLessonCommand.NEXT)
                }
                assertEquals(MobileLessonPhase.EXAMPLE, progress().phase)
                next(MobileLessonCommand.NEXT)
                if (index == 4) {
                    assertEquals(ExerciseKind.SPEAK, current.currentItem!!.kind)
                    val original = current.currentItem!!.id
                    val revision = progress().revision
                    current = repository.skipMobileSpeech(current.id, revision)
                    assertEquals(4, current.answers.size)
                    assertEquals(MobileLessonPhase.SKIPPED, progress().phase)
                    assertEquals(listOf(original), progress().skippedItemIds)
                    assertEquals(ExerciseKind.CHOICE, current.currentItem!!.kind)
                    current = repository.skipMobileSpeech(current.id, revision)
                    assertEquals(5, current.items.size)
                    next(MobileLessonCommand.NEXT)
                }
                val item = current.currentItem!!
                val response = if (index == 0) StudyAnswer.Choice((item.correctIndex + 1) % item.options.size) else answer(current)
                current = repository.submitAnswer(current.id, item.id, response)
                assertEquals(MobileLessonPhase.FEEDBACK, progress().phase)
                next(MobileLessonCommand.NEXT)
            }
            assertEquals(4, current.score)
            assertEquals(baseline.settings.activeProfile.bonusMs, current.grantedMs)
            assertEquals(MobileLessonPhase.REVIEW, progress().phase)
            assertFalse(current.isResultReady)
            val pendingId = current.id
            val pendingReview = progress()
            current = repository.startStudy(StartStudy(StudySource.Lesson(MobileFirstLesson.LESSON_ID), integratedMobileLesson = true))
            assertEquals(pendingId, current.id)
            assertEquals(pendingReview, progress())
            val initials = current.answers
            val awardedPreview = mobileRewardPreview(repository.refresh(), MobileFirstLesson.LESSON_ID)
            assertTrue(awardedPreview.alreadyGranted)
            assertEquals(current.grantedMs, awardedPreview.amountMs)
            val snapshotWithGrant = repository.refresh()
            val legacy = current.copy(preparation = current.preparation!!.copy(mobileLesson = null))
            val legacyPreview = mobileRewardPreview(snapshotWithGrant.copy(activeSession = legacy), MobileFirstLesson.LESSON_ID)
            assertFalse(legacyPreview.alreadyGranted)
            assertEquals(baseline.budget.profile.bonusMs, legacyPreview.amountMs)
            val changedCourse = mobileRewardPreview(snapshotWithGrant, MobileFirstLesson.LESSON_ID, "different-version")
            assertFalse(changedCourse.alreadyGranted)
            val balance = repository.refresh().budget
            val reviewed = current.items.first { it.id == progress().reviewQueue.first() }
            val revision = progress().revision
            current = repository.reviewMobileAnswer(current.id, revision, StudyAnswer.Choice(reviewed.correctIndex))
            assertEquals(true, progress().reviewCorrect)
            current = repository.reviewMobileAnswer(current.id, revision, StudyAnswer.Choice(reviewed.correctIndex))
            assertEquals(initials, current.answers)
            next(MobileLessonCommand.NEXT)
            assertEquals(MobileLessonPhase.RESULT, progress().phase)
            assertTrue(current.isResultReady)
            assertEquals(initials, current.answers)
            assertEquals(balance, repository.refresh().budget)
        } finally {
            database.close()
            folder.toFile().deleteRecursively()
        }
    }

    @Test
    fun missedSpeechCanBeReviewedAsReadingWithoutChangingTheSpokenInitial() = runTest {
        val folder = Files.createTempDirectory("mobile-speech-review-")
        val database = createAcclivitasDatabaseBuilder(folder.resolve("lesson.db").toString()).build()
        try {
            val repository = RoomStudyRepository(database, PackagedCurriculumCatalog())
            repository.initialize()
            var session = repository.startStudy(StartStudy(StudySource.Lesson(MobileFirstLesson.LESSON_ID), integratedMobileLesson = true))
            suspend fun next(command: MobileLessonCommand) {
                session = repository.advanceMobileLesson(session.id, session.preparation!!.mobileLesson!!.revision, command)
            }
            repeat(5) { index ->
                while (session.preparation!!.mobileLesson!!.phase == MobileLessonPhase.CARDS) {
                    next(MobileLessonCommand.REVEAL)
                    next(MobileLessonCommand.NEXT)
                }
                next(MobileLessonCommand.NEXT)
                val item = session.currentItem!!
                session = repository.submitAnswer(session.id, item.id,
                    if (index == 4) StudyAnswer.Spoken("goodbye") else answer(session))
                next(MobileLessonCommand.NEXT)
            }
            assertEquals(MobileLessonPhase.REVIEW, session.preparation!!.mobileLesson!!.phase)
            val initials = session.answers
            val budget = repository.refresh().budget
            session = repository.skipMobileSpeech(session.id, session.preparation!!.mobileLesson!!.revision)
            assertTrue(session.preparation!!.mobileLesson!!.reviewWrittenAlternative)
            assertEquals(ExerciseKind.SPEAK, session.items.last().kind)
            val reading = MobileFirstLesson.replacement(session.items.last())
            session = repository.reviewMobileAnswer(session.id, session.preparation!!.mobileLesson!!.revision, StudyAnswer.Choice(reading.correctIndex))
            assertEquals(true, session.preparation!!.mobileLesson!!.reviewCorrect)
            next(MobileLessonCommand.NEXT)
            assertTrue(session.isResultReady)
            assertEquals(initials, session.answers)
            assertEquals(4, session.score)
            assertEquals(budget, repository.refresh().budget)
        } finally {
            database.close()
            folder.toFile().deleteRecursively()
        }
    }

    @Test
    fun revisedCardRemainsUntilExplicitlyPassedAndNoRewardIsGrantedForTeaching() {
        val initial = MobileLessonProgress()
        assertFails { MobileFirstLesson.advance(initial, MobileLessonCommand.NEXT, emptyList(), emptyList()) }
        val revealed = MobileFirstLesson.advance(initial, MobileLessonCommand.REVEAL, emptyList(), emptyList())
        val revised = MobileFirstLesson.advance(revealed, MobileLessonCommand.REVISIT, emptyList(), emptyList())
        assertEquals(listOf(1, 0), revised.cardQueue)
        assertFalse(revised.revealed)
        assertEquals(MobileLessonPhase.CARDS, revised.phase)
    }
}
