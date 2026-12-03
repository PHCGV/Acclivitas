package br.com.acclivitas.prototype.shared.presentation

import br.com.acclivitas.prototype.shared.data.LessonCompletion
import br.com.acclivitas.prototype.shared.data.PrototypeSampleCatalog
import br.com.acclivitas.prototype.shared.data.RoomStudyRepository
import br.com.acclivitas.prototype.shared.data.StartStudy
import br.com.acclivitas.prototype.shared.data.StudyClock
import br.com.acclivitas.prototype.shared.data.StudySession
import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.pausa.core.Profile
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudyItem
import br.com.pausa.core.StudySource
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SampleGoalProgressTest {

    private class MutableClock : StudyClock {
        var nowMs: Long = 1_795_773_600_000L
        var date: LocalDate = LocalDate.parse("2026-11-28")
        override fun nowMillis(): Long = nowMs
        override fun today(): LocalDate = date
        override fun localNow(): LocalDateTime = LocalDateTime.parse("${date}T10:00:00")
        fun advanceOneDay() {
            date = date.plus(1, DateTimeUnit.DAY)
            nowMs += 86_400_000L
        }
    }

    @Test
    fun `sample goal counts only authoritative profile completion and survives generation change and reopen`() = runTest {
        val tempDir = Files.createTempDirectory("acclivitas-goal-progress-")
        val dbPath = tempDir.resolve("goal.db").toAbsolutePath().toString()
        val clock = MutableClock()
        val firstDb = createAcclivitasDatabaseBuilder(dbPath).build()
        val originalGeneration: String
        val passingSessionId: String
        try {
            val repo = RoomStudyRepository(firstDb, PrototypeSampleCatalog, clock)
            repo.initialize()
            repo.changeProfile(Profile.NORMAL)

            // 1. Completing a Review session must NOT count as sample lesson completion
            val reviewSession = repo.startStudy(StartStudy(source = StudySource.Review, countForBalance = false))
            completeSession(repo, reviewSession, correct = true)
            val afterReview = repo.state.value!!
            assertTrue(afterReview.completions.isEmpty())
            assertEquals(0, countSampleLessonGoalProgress(afterReview))

            // 2. Completing a failed Lesson (0/5) without completion must yield 0
            val failedLesson = repo.startStudy(
                StartStudy(source = StudySource.Lesson(PrototypeSampleCatalog.DEFAULT_LESSON_ID), countForBalance = false),
            )
            completeSession(repo, failedLesson, correct = false)
            val afterFail = repo.state.value!!
            assertTrue(afterFail.completions.isEmpty())
            assertEquals(0, countSampleLessonGoalProgress(afterFail))

            // 3. Passing the sample Lesson (5/5) inserts authoritative completion -> 1
            val passingLesson = repo.startStudy(
                StartStudy(source = StudySource.Lesson(PrototypeSampleCatalog.DEFAULT_LESSON_ID), countForBalance = true),
            )
            completeSession(repo, passingLesson, correct = true)
            val afterPass = repo.state.value!!
            originalGeneration = afterPass.budget.generation
            passingSessionId = passingLesson.id
            assertEquals(1, afterPass.completions.size)
            assertEquals(passingSessionId, afterPass.completions.single().sessionId)
            assertEquals(1, countSampleLessonGoalProgress(afterPass))

            // 4. Rolling over to next period/generation preserves original completion and goal == 1
            clock.advanceOneDay()
            val afterRollover = repo.refresh()
            assertNotEquals(originalGeneration, afterRollover.budget.generation)
            assertEquals(1, afterRollover.completions.size)
            assertEquals(passingSessionId, afterRollover.completions.single().sessionId)
            assertEquals(1, countSampleLessonGoalProgress(afterRollover))

            // 5. Re-approving in new generation keeps original sessionId (insertCompletionIgnore) and goal == 1
            val dayTwoLesson = repo.startStudy(
                StartStudy(source = StudySource.Lesson(PrototypeSampleCatalog.DEFAULT_LESSON_ID), countForBalance = true),
            )
            completeSession(repo, dayTwoLesson, correct = true)
            val afterDayTwoPass = repo.state.value!!
            assertEquals(passingSessionId, afterDayTwoPass.completions.single().sessionId)
            assertEquals(1, countSampleLessonGoalProgress(afterDayTwoPass))

            // 6. Untouched profile remains isolated at 0, while completed profile stays 1
            val switchedToDemo = repo.changeProfile(Profile.DEMO)
            assertEquals(0, countSampleLessonGoalProgress(switchedToDemo))
            val switchedBackToNormal = repo.changeProfile(Profile.NORMAL)
            assertEquals(1, countSampleLessonGoalProgress(switchedBackToNormal))

            // 7. Wrong-profile completion entry in synthetic snapshot must yield 0
            val wrongProfileSnapshot = switchedBackToNormal.copy(
                completions = switchedBackToNormal.completions.map { completion: LessonCompletion ->
                    completion.copy(profile = Profile.DEMO)
                },
            )
            assertEquals(0, countSampleLessonGoalProgress(wrongProfileSnapshot))
        } finally {
            firstDb.close()
        }

        // 8. Re-reading persisted DB in a fresh repository preserves Normal completion (1) and Demo isolation (0)
        val reopenedDb = createAcclivitasDatabaseBuilder(dbPath).build()
        try {
            val reopenedRepo = RoomStudyRepository(reopenedDb, PrototypeSampleCatalog, clock)
            val reopenedNormal = reopenedRepo.initialize()
            assertEquals(Profile.NORMAL, reopenedNormal.budget.profile)
            assertEquals(passingSessionId, reopenedNormal.completions.single().sessionId)
            assertEquals(1, countSampleLessonGoalProgress(reopenedNormal))

            val reopenedDemo = reopenedRepo.changeProfile(Profile.DEMO)
            assertEquals(0, countSampleLessonGoalProgress(reopenedDemo))
        } finally {
            reopenedDb.close()
            tempDir.toFile().deleteRecursively()
        }
    }

    private suspend fun completeSession(
        repo: RoomStudyRepository,
        session: StudySession,
        correct: Boolean,
    ) {
        session.items.forEach { item ->
            val answer = answerFor(item, correct)
            repo.submitAnswer(session.id, item.id, answer)
            repo.acknowledgeFeedback(session.id, item.id)
        }
    }

    private fun answerFor(item: StudyItem, correct: Boolean): StudyAnswer = when {
        item.options.isNotEmpty() -> {
            val index = if (correct) item.correctIndex else (item.correctIndex + 1) % item.options.size
            StudyAnswer.Choice(index)
        }
        correct -> StudyAnswer.Text(item.accepted.first())
        else -> StudyAnswer.Text("wrong_answer_zz")
    }
}
