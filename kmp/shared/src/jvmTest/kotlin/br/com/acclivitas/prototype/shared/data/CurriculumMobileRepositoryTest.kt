package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.data.db.AcclivitasDatabase
import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.Profile
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudyItem
import br.com.pausa.core.StudyRules
import br.com.pausa.core.StudySource
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.*
import kotlin.time.Duration.Companion.seconds

/** Candidate only: NOT_RUN until the coordinator publishes the repository integration. */
class CurriculumMobileRepositoryTest {
    private class FixtureClock : StudyClock {
        override fun nowMillis() = 1_796_299_200_000L
        override fun today() = LocalDate.parse("2026-12-03")
        override fun localNow() = LocalDateTime.parse("2026-12-03T12:00:00")
    }

    private class FixtureIds : IdGenerator {
        private var sequence = 0
        override fun nextId() = "synthetic-mobile-${++sequence}"
    }

    private class Fixture {
        private val directory = Files.createTempDirectory("curriculum-mobile-candidate-")
        private val filename = directory.resolve("fixture.db").toString()
        private val clock = FixtureClock()
        private val ids = FixtureIds()
        val catalog = PackagedCurriculumCatalog { relative ->
            val suppliedRoot = System.getProperty("acclivitas.repo")
            val resources = if (suppliedRoot == null) Path.of("src/commonMain/composeResources/files/curriculum")
                else Path.of(suppliedRoot).resolve("kmp/shared/src/commonMain/composeResources/files/curriculum")
            Files.readString(resources.resolve(relative))
        }
        var database: AcclivitasDatabase = createAcclivitasDatabaseBuilder(filename).build()
            private set
        var repository = RoomStudyRepository(database, catalog, clock, ids)
            private set

        suspend fun open() { assertEquals(Profile.DEMO, repository.initialize().settings.activeProfile) }
        suspend fun reopen(): StudySnapshot {
            database.close()
            database = createAcclivitasDatabaseBuilder(filename).build()
            repository = RoomStudyRepository(database, catalog, clock, ids)
            return repository.initialize()
        }
        suspend fun prepare(target: GuidedTarget) {
            val guided = assertNotNull(repository.guidedLearning)
            var state = guided.load(Profile.DEMO, target)
            while (!state.complete) {
                val entry = state.plan.entries[state.nextIndex]
                val choice = entry.question?.let { question ->
                    question.options.indexOf(question.answer).also { assertTrue(it >= 0) }
                }
                val next = guided.advance(Profile.DEMO, target, entry.id, choiceIndex = choice,
                    reflection = if (entry.productionPrompt != null) "Produção sintética da fixture. Reli minha produção." else null,
                    expectedPlanVersion = state.plan.version)
                assertEquals(state.nextIndex + 1, next.state.nextIndex)
                state = next.state
            }
        }
        fun sql(statement: String) {
            androidx.sqlite.driver.bundled.BundledSQLiteDriver().open(filename).use { connection ->
                connection.prepare(statement).use { it.step() }
            }
        }
        fun close() {
            database.close()
            directory.toFile().deleteRecursively() // Only the directory created by this fixture.
        }
    }

    private fun request(lessonId: String) = StartStudy(StudySource.Lesson(lessonId), countForBalance = true,
        useWrittenAlternatives = false, integratedMobileLesson = false, curriculumMobilePresentation = true)

    private fun progress(session: StudySession) = assertNotNull(session.preparation?.mobileProgress)

    private fun correct(item: StudyItem): StudyAnswer = when (item.kind) {
        ExerciseKind.CHOICE, ExerciseKind.LISTEN -> StudyAnswer.Choice(item.correctIndex)
        ExerciseKind.SPEAK -> StudyAnswer.Spoken(item.reference)
        ExerciseKind.TEXT, ExerciseKind.GAP -> StudyAnswer.Text(item.accepted.first())
        ExerciseKind.FLASHCARD -> error("The stable graded curriculum must not become a self-rated deck.")
    }.also { assertTrue(StudyRules.correct(item, it), item.id) }

    private fun incorrectSpeech(item: StudyItem): StudyAnswer {
        assertEquals(ExerciseKind.SPEAK, item.kind)
        return StudyAnswer.Spoken("Resposta sintética sem relação com o objetivo zzz").also {
            assertFalse(StudyRules.correct(item, it), item.id)
        }
    }

    private suspend fun denyCreationWithoutSideEffects(f: Fixture, lessonId: String) {
        val before = f.repository.refresh()
        val rows = f.database.dao().sessionsForProfile(Profile.DEMO.name)
        val guided = assertNotNull(f.repository.guidedLearning)
        val target = GuidedTarget.Lesson(lessonId)
        val foundation = GuidedTarget.Foundation(before.settings.learningLanguage)
        val guidedBefore = guided.load(Profile.DEMO, target)
        val foundationBefore = guided.load(Profile.DEMO, foundation)
        assertFailsWith<IllegalStateException>(lessonId) { f.repository.startStudy(request(lessonId)) }
        val after = f.repository.refresh()
        assertEquals(rows, f.database.dao().sessionsForProfile(Profile.DEMO.name))
        assertEquals(before.budget, after.budget)
        assertEquals(before.sessions, after.sessions)
        assertEquals(before.bonusGrants, after.bonusGrants)
        assertEquals(before.completions, after.completions)
        assertEquals(guidedBefore, guided.load(Profile.DEMO, target))
        assertEquals(foundationBefore, guided.load(Profile.DEMO, foundation))
    }

    private suspend fun prepareFirst(f: Fixture, language: String, level: String): Pair<CurriculumUnit, CurriculumLesson> {
        f.repository.selectLearning(language, level)
        val course = f.catalog.courses.single { it.language == language }
        val unit = f.catalog.unit(course.units.first { it.level == level }.id)
        val first = unit.lessons.first()
        val before = f.repository.refresh()
        denyCreationWithoutSideEffects(f, first.id) // No guided receipt (and no A1 foundation receipt).
        f.prepare(GuidedTarget.Lesson(first.id))
        if (level == "A1") denyCreationWithoutSideEffects(f, first.id) // Guided ready, foundation still absent.
        f.prepare(GuidedTarget.Foundation(language)) // Real source/receipts, also in A2/B1/B2 fixtures.

        val second = unit.lessons[1]
        f.prepare(GuidedTarget.Lesson(second.id))
        denyCreationWithoutSideEffects(f, second.id) // Ready guided/foundations; first assessment is NOT passed.
        val checkpoint = unit.lessons.single { it.checkpoint }
        f.prepare(GuidedTarget.Lesson(checkpoint.id))
        denyCreationWithoutSideEffects(f, checkpoint.id) // Cannot jump past the predecessor to a checkpoint.
        val prepared = f.repository.refresh()
        assertEquals(before.budget, prepared.budget)
        assertTrue(prepared.sessions.isEmpty())
        assertTrue(prepared.bonusGrants.isEmpty())
        assertTrue(prepared.completions.isEmpty())
        return unit to first
    }

    private suspend fun answerFirstFour(f: Fixture, created: StudySession): StudySession {
        var session = created
        repeat(4) { index ->
            assertEquals(MobileCurriculumPhase.QUESTION, progress(session).phase)
            val item = assertNotNull(session.currentItem)
            assertEquals(created.items[index].id, item.id)
            session = f.repository.submitAnswer(session.id, item.id, correct(item))
            assertEquals(MobileCurriculumPhase.FEEDBACK, progress(session).phase)
            assertEquals(index + 1, session.answers.size)
            val oldRevision = progress(session).revision
            session = f.repository.advanceCurriculumLesson(session.id, oldRevision)
            assertEquals(index + 1, session.feedbackAcknowledgedCount)
            val row = f.database.dao().session(session.id)
            val replay = f.repository.advanceCurriculumLesson(session.id, oldRevision)
            assertEquals(session, replay)
            assertEquals(row, f.database.dao().session(session.id)) // Stale revision is repository no-op.
        }
        return session
    }

    private fun journey(language: String, level: String) = runTest(timeout = 180.seconds) {
        val f = Fixture()
        try {
            f.open()
            val (unit, lesson) = prepareFirst(f, language, level)
            var session = f.repository.startStudy(request(lesson.id))
            val p = assertNotNull(session.preparation?.mobilePresentation)
            assertNull(session.preparation?.mobileLesson) // Generic API, including EN A1; v1 is a separate app path.
            assertEquals(2, p.schemaVersion)
            assertEquals(language, p.language)
            assertEquals(level, p.level)
            assertEquals(unit.id, p.unitId)
            assertEquals(lesson.id, p.lessonId)
            assertEquals(lesson.items, session.items) // No mobile prefix, rewritten prompt or copied question.
            assertEquals(lesson.items.map { it.id }, p.orderedItemIds)

            val untouched = f.database.dao().session(session.id)
            val beforeInvalidCommands = f.repository.refresh()
            assertFails { f.repository.advanceCurriculumLesson(session.id, progress(session).revision) }
            assertFails { f.repository.reviewCurriculumAnswer(session.id, progress(session).revision, correct(session.items[0])) }
            assertFails { f.repository.useCurriculumReviewWrittenAlternative(session.id, progress(session).revision) }
            assertFails { f.repository.submitAnswer(session.id, session.items[1].id, correct(session.items[1])) }
            assertEquals(untouched, f.database.dao().session(session.id))
            assertEquals(beforeInvalidCommands.budget, f.repository.refresh().budget)
            assertEquals(beforeInvalidCommands.progress, f.repository.refresh().progress)
            assertTrue(f.database.dao().answersForSession(session.id).isEmpty())
            assertTrue(f.repository.refresh().bonusGrants.isEmpty())

            session = answerFirstFour(f, session)
            val speech = assertNotNull(session.currentItem)
            val originalItems = session.items
            session = f.repository.submitAnswer(session.id, speech.id, incorrectSpeech(speech))
            assertTrue(session.isCompleted)
            assertFalse(session.isResultReady)
            assertEquals(MobileCurriculumPhase.FEEDBACK, progress(session).phase)
            assertEquals(4, session.score)
            assertEquals(5, session.answers.size)
            assertEquals(Profile.DEMO.bonusMs, session.grantedMs)
            val initials = session.answers
            session = f.repository.advanceCurriculumLesson(session.id, progress(session).revision)
            assertEquals(MobileCurriculumPhase.REVIEW, progress(session).phase)
            assertEquals(listOf(speech.id), progress(session).reviewItemIds)
            assertFalse(session.isResultReady)
            val completedId = session.id
            val persistedProgress = progress(session)
            val withGrant = f.repository.refresh()
            assertEquals(1, withGrant.bonusGrants.size)

            val reopened = f.reopen()
            assertEquals(completedId, assertNotNull(reopened.activeSession).id)
            assertEquals(persistedProgress, progress(assertNotNull(reopened.activeSession)))
            session = f.repository.startStudy(request(lesson.id))
            assertEquals(completedId, session.id)
            assertEquals(initials, session.answers)
            assertEquals(p, session.preparation?.mobilePresentation)
            assertEquals(withGrant.budget, f.repository.refresh().budget)
            assertEquals(withGrant.bonusGrants, f.repository.refresh().bonusGrants)

            val beforeWrittenRevision = progress(session).revision
            session = f.repository.useCurriculumReviewWrittenAlternative(session.id, beforeWrittenRevision)
            assertTrue(progress(session).reviewWrittenAlternative)
            assertEquals(originalItems, session.items)
            assertEquals(initials, session.answers)
            assertEquals(ExerciseKind.SPEAK, session.items.last().kind)
            val writtenRow = f.database.dao().session(session.id)
            val duplicateWritten = f.repository.useCurriculumReviewWrittenAlternative(session.id, beforeWrittenRevision)
            assertEquals(session, duplicateWritten)
            assertEquals(writtenRow, f.database.dao().session(session.id))

            // Reopen again: local written mode must survive without overwriting the spoken initial.
            session = assertNotNull(f.reopen().activeSession)
            assertTrue(progress(session).reviewWrittenAlternative)
            val written = assertNotNull(StudyRules.forWrittenStudy(speech))
            val beforeReviewRevision = progress(session).revision
            session = f.repository.reviewCurriculumAnswer(session.id, beforeReviewRevision, correct(written))
            assertEquals(MobileCurriculumPhase.REVIEW_FEEDBACK, progress(session).phase)
            assertEquals(true, progress(session).reviewCorrect)
            assertEquals(initials, session.answers)
            assertEquals(originalItems, session.items)
            assertEquals(4, session.score)
            assertEquals(Profile.DEMO.bonusMs, session.grantedMs)
            val feedbackRow = f.database.dao().session(session.id)
            val replayReview = f.repository.reviewCurriculumAnswer(session.id, beforeReviewRevision, correct(written))
            assertEquals(session, replayReview)
            assertEquals(feedbackRow, f.database.dao().session(session.id))
            session = f.repository.advanceCurriculumLesson(session.id, progress(session).revision)
            assertEquals(MobileCurriculumPhase.RESULT, progress(session).phase)
            assertTrue(session.isResultReady)
            assertFalse(progress(session).reviewWrittenAlternative)
            assertEquals(initials, session.answers)

            val final = f.reopen().sessions.single { it.id == completedId }
            assertEquals(session, final)
            val after = f.repository.refresh()
            assertEquals(withGrant.budget, after.budget)
            assertEquals(withGrant.bonusGrants, after.bonusGrants)
            assertEquals(1, after.sessions.size)
            assertEquals(5, f.database.dao().answersForSession(completedId).size)
            assertEquals(1, f.database.dao().allGrants().size)
        } finally { f.close() }
    }

    @Test fun enA1() = journey("en", "A1")
    @Test fun enA2() = journey("en", "A2")
    @Test fun enB1() = journey("en", "B1")
    @Test fun enB2() = journey("en", "B2")
    @Test fun esA1() = journey("es", "A1")
    @Test fun esA2() = journey("es", "A2")
    @Test fun esB1() = journey("es", "B1")
    @Test fun esB2() = journey("es", "B2")
    @Test fun frA1() = journey("fr", "A1")
    @Test fun frA2() = journey("fr", "A2")
    @Test fun frB1() = journey("fr", "B1")
    @Test fun frB2() = journey("fr", "B2")
    @Test fun itA1() = journey("it", "A1")
    @Test fun itA2() = journey("it", "A2")
    @Test fun itB1() = journey("it", "B1")
    @Test fun itB2() = journey("it", "B2")
    @Test fun deA1() = journey("de", "A1")
    @Test fun deA2() = journey("de", "A2")
    @Test fun deB1() = journey("de", "B1")
    @Test fun deB2() = journey("de", "B2")
    @Test fun jaA1() = journey("ja", "A1")
    @Test fun jaA2() = journey("ja", "A2")
    @Test fun jaB1() = journey("ja", "B1")
    @Test fun jaB2() = journey("ja", "B2")
    @Test fun koA1() = journey("ko", "A1")
    @Test fun koA2() = journey("ko", "A2")
    @Test fun koB1() = journey("ko", "B1")
    @Test fun koB2() = journey("ko", "B2")

    @Test fun failedGrantInsertRollsBackFifthAnswerDraftFeedbackAndBudget() = runTest(timeout = 180.seconds) {
        val f = Fixture()
        try {
            f.open()
            val (_, lesson) = prepareFirst(f, "en", "A1")
            var session = answerFirstFour(f, f.repository.startStudy(request(lesson.id)))
            val speech = assertNotNull(session.currentItem)
            val response = incorrectSpeech(speech)
            session = f.repository.saveDraft(session.id, speech.id, StudyAnswer.Text((response as StudyAnswer.Spoken).transcript))
            val before = f.repository.refresh()
            val row = f.database.dao().session(session.id)
            val answers = f.database.dao().answersForSession(session.id)
            val drafts = f.database.dao().draftsForSession(session.id)
            f.sql("CREATE TRIGGER candidate_fail_grant BEFORE INSERT ON bonus_grants BEGIN SELECT RAISE(ABORT, 'candidate injected grant failure'); END")
            try {
                assertFails { f.repository.submitAnswer(session.id, speech.id, response) }
                val failed = f.repository.refresh()
                assertEquals(row, f.database.dao().session(session.id))
                assertEquals(answers, f.database.dao().answersForSession(session.id))
                assertEquals(drafts, f.database.dao().draftsForSession(session.id))
                assertEquals(before.activeSession, failed.activeSession)
                assertEquals(before.budget, failed.budget)
                assertEquals(before.progress, failed.progress)
                assertEquals(before.completions, failed.completions)
                assertEquals(before.bonusGrants, failed.bonusGrants)
            } finally { f.sql("DROP TRIGGER candidate_fail_grant") }
            val completed = f.repository.submitAnswer(session.id, speech.id, response)
            val replay = f.repository.submitAnswer(session.id, speech.id, response)
            assertEquals(completed, replay)
            assertEquals(4, completed.score)
            assertEquals(MobileCurriculumPhase.FEEDBACK, progress(completed).phase)
            assertEquals(5, f.database.dao().answersForSession(session.id).size)
            assertEquals(1, f.database.dao().allGrants().size)
            assertTrue(f.database.dao().draftsForSession(session.id).isEmpty())
        } finally { f.close() }
    }

    @Test fun failedAckWriteRollsBackCursorAndRetriesExactlyOnce() = runTest(timeout = 180.seconds) {
        val f = Fixture()
        try {
            f.open()
            val (_, lesson) = prepareFirst(f, "en", "A1")
            var session = f.repository.startStudy(request(lesson.id))
            val item = assertNotNull(session.currentItem)
            session = f.repository.submitAnswer(session.id, item.id, correct(item))
            val revision = progress(session).revision
            val before = f.repository.refresh()
            val row = f.database.dao().session(session.id)
            val answers = f.database.dao().answersForSession(session.id)
            f.sql("CREATE TRIGGER candidate_fail_ack BEFORE UPDATE ON study_sessions WHEN NEW.feedbackAcknowledgedCount > OLD.feedbackAcknowledgedCount BEGIN SELECT RAISE(ABORT, 'candidate injected ack failure'); END")
            try {
                assertFails { f.repository.advanceCurriculumLesson(session.id, revision) }
                val failed = f.repository.refresh()
                assertEquals(row, f.database.dao().session(session.id))
                assertEquals(answers, f.database.dao().answersForSession(session.id))
                assertEquals(before.activeSession, failed.activeSession)
                assertEquals(before.budget, failed.budget)
                assertEquals(before.progress, failed.progress)
                assertEquals(before.bonusGrants, failed.bonusGrants)
            } finally { f.sql("DROP TRIGGER candidate_fail_ack") }
            session = f.repository.advanceCurriculumLesson(session.id, revision)
            assertEquals(MobileCurriculumPhase.QUESTION, progress(session).phase)
            assertEquals(1, session.feedbackAcknowledgedCount)
            assertEquals(1, progress(session).acknowledgedCount)
            assertEquals(revision + 1, progress(session).revision)
            val saved = f.database.dao().session(session.id)
            assertEquals(session, f.repository.advanceCurriculumLesson(session.id, revision))
            assertEquals(saved, f.database.dao().session(session.id))
        } finally { f.close() }
    }
}
