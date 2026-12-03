package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.data.db.AcclivitasDatabase
import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.Profile
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudyItem
import br.com.pausa.core.StudySource
import java.nio.file.Files
import java.nio.file.Path
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.*

/** Source-only regression candidate. NOT_RUN by Features; no fixture is a real user database. */
class CurriculumMobileBoundaryReviewTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private fun request() = StartStudy(StudySource.Lesson("en-a1-01:0"), curriculumMobilePresentation = true)
    private fun progress(s: StudySession) = assertNotNull(s.preparation?.mobileProgress)

    @Test fun listeningErrorHasAnExplicitWrittenReviewWithoutChangingInitialAnswers() = runTest {
        withSession { repo, _, initial ->
            var session = initial
            for (item in initial.items) {
                val response = when (item.kind) {
                    ExerciseKind.CHOICE -> StudyAnswer.Choice(item.correctIndex)
                    ExerciseKind.LISTEN -> StudyAnswer.Choice((item.correctIndex + 1) % item.options.size)
                    ExerciseKind.SPEAK -> StudyAnswer.Spoken(item.reference)
                    else -> StudyAnswer.Text(item.accepted.first())
                }
                session = repo.submitAnswer(session.id, item.id, response)
                session = repo.advanceCurriculumLesson(session.id, progress(session).revision)
            }
            assertEquals(4, session.score)
            assertEquals(MobileCurriculumPhase.REVIEW, progress(session).phase)
            val answers = session.answers
            val granted = session.grantedMs
            val original = initial.items[1]
            assertEquals(ExerciseKind.LISTEN, original.kind)
            session = repo.useCurriculumReviewWrittenAlternative(session.id, progress(session).revision)
            assertTrue(progress(session).reviewWrittenAlternative)
            session = repo.reviewCurriculumAnswer(session.id, progress(session).revision, StudyAnswer.Choice(original.correctIndex))
            assertEquals(true, progress(session).reviewCorrect)
            session = repo.advanceCurriculumLesson(session.id, progress(session).revision)
            assertTrue(session.isResultReady)
            assertEquals(answers, session.answers)
            assertEquals(initial.items, session.items)
            assertEquals(granted, session.grantedMs)
            assertEquals(4, session.score)
        }
    }

    private suspend fun withSession(block: suspend (RoomStudyRepository, AcclivitasDatabase, StudySession) -> Unit) {
        val folder = Files.createTempDirectory("curriculum-boundary-review-")
        val db = createAcclivitasDatabaseBuilder(folder.resolve("test.db").toString()).build()
        try {
            val catalog = PackagedCurriculumCatalog {
                Files.readString(Path.of("src/commonMain/composeResources/files/curriculum").resolve(it))
            }
            val repo = RoomStudyRepository(db, catalog)
            repo.initialize()
            val guided = assertNotNull(repo.guidedLearning)
            for (target in listOf(GuidedTarget.Foundation("en"), GuidedTarget.Lesson("en-a1-01:0"))) {
                var state = guided.load(Profile.DEMO, target)
                while (!state.complete) {
                    val e = state.plan.entries[state.nextIndex]
                    state = guided.advance(Profile.DEMO, target, e.id,
                        e.question?.let { it.options.indexOf(it.answer) }, "Produção sintética. Reli o texto.", state.plan.version).state
                }
            }
            block(repo, db, repo.startStudy(request()))
        } finally {
            db.close()
            folder.toFile().deleteRecursively()
        }
    }

    private suspend fun firstFeedback(repo: RoomStudyRepository, s: StudySession): StudySession {
        val item = assertNotNull(s.currentItem)
        assertEquals(ExerciseKind.CHOICE, item.kind)
        return repo.submitAnswer(s.id, item.id, StudyAnswer.Choice(item.correctIndex)).also {
            assertEquals(MobileCurriculumPhase.FEEDBACK, progress(it).phase)
            assertEquals(0, it.feedbackAcknowledgedCount)
        }
    }

    @Test fun futureWrittenAlternativeRequiresNextAndDoesNotRewriteTheFutureItem() = runTest {
        withSession { repo, db, s ->
            val feedback = firstFeedback(repo, s)
            val next = s.items[1]
            assertEquals(ExerciseKind.LISTEN, next.kind)
            val row = db.dao().session(s.id)
            val drafts = db.dao().draftsForSession(s.id)
            assertFails { repo.useWrittenAlternative(s.id, next.id) }
            assertEquals(row, db.dao().session(s.id))
            assertEquals(drafts, db.dao().draftsForSession(s.id))
            val question = repo.advanceCurriculumLesson(s.id, progress(feedback).revision)
            assertEquals(MobileCurriculumPhase.QUESTION, progress(question).phase)
            val written = repo.useWrittenAlternative(s.id, next.id)
            assertEquals(next.id, assertNotNull(written.currentItem).id)
            assertEquals(ExerciseKind.CHOICE, written.currentItem!!.kind)
            assertEquals(ExerciseKind.LISTEN, written.currentItem!!.originalKind)
        }
    }

    @Test fun futureDraftRequiresNextAndPreservesTheDraftLedgerOnRefusal() = runTest {
        withSession { repo, db, s ->
            val feedback = firstFeedback(repo, s)
            val next = s.items[1]
            val answer = StudyAnswer.Choice(next.correctIndex)
            val rows = db.dao().draftsForSession(s.id)
            val before = repo.refresh()
            assertFails { repo.saveDraft(s.id, next.id, answer) }
            assertEquals(rows, db.dao().draftsForSession(s.id))
            assertEquals(before.activeSession, repo.refresh().activeSession)
            assertEquals(before.budget, repo.refresh().budget)
            repo.advanceCurriculumLesson(s.id, progress(feedback).revision)
            val saved = repo.saveDraft(s.id, next.id, answer)
            assertEquals(next.id, assertNotNull(saved.currentDraft).itemId)
            assertEquals(answer, saved.currentDraft!!.answer)
        }
    }

    @Test fun futureHelpRequiresNextAndDoesNotRecordAnUnshownConsultation() = runTest {
        withSession { repo, db, s ->
            val feedback = firstFeedback(repo, s)
            val next = s.items[1]
            val help = assertNotNull(next.helpPt)
            val evidence = assertNotNull(repo.learningEvidence)
            val rows = db.dao().learningHelp(s.id, next.id)
            assertFails { evidence.sessionHelp(s.id, next.id, LearningHelp.PORTUGUESE) }
            assertEquals(rows, db.dao().learningHelp(s.id, next.id))
            repo.advanceCurriculumLesson(s.id, progress(feedback).revision)
            assertEquals(help, evidence.sessionHelp(s.id, next.id, LearningHelp.PORTUGUESE))
            assertTrue(db.dao().learningHelp(s.id, next.id).any { it.timing == "BEFORE" })
        }
    }

    private suspend fun refusesCorruptResume(change: (StudyPreparation) -> StudyPreparation) {
        withSession { repo, db, s ->
            val row = assertNotNull(db.dao().session(s.id))
            val bad = row.copy(preparationJson = json.encodeToString(change(assertNotNull(s.preparation))))
            db.dao().saveSession(bad) // Corruption ONLY in this test's temporary database.
            assertFails { repo.startStudy(request()) }
            assertEquals(bad, db.dao().session(s.id)) // Refusal never silently resets or repairs history.
            assertEquals(1, db.dao().sessionsForProfile(Profile.DEMO.name).size)
            assertTrue(db.dao().allGrants().isEmpty())
        }
    }

    @Test fun resumeRejectsChangedPresentationHash() = runTest {
        refusesCorruptResume { it.copy(mobilePresentation = assertNotNull(it.mobilePresentation).copy(contentHash = "0".repeat(64))) }
    }

    @Test fun resumeRejectsAnotherSessionScope() = runTest {
        refusesCorruptResume { prep ->
            val state = assertNotNull(prep.mobileProgress)
            prep.copy(mobileProgress = state.copy(scope = state.scope.copy(sessionId = "other-synthetic-session")))
        }
    }

    @Test fun resumeRejectsPresentationWithoutProgress() = runTest {
        refusesCorruptResume { it.copy(mobileProgress = null) }
    }

    @Test fun resumeRejectsProgressWithoutPresentation() = runTest {
        refusesCorruptResume { it.copy(mobilePresentation = null) }
    }

    private fun correct(item: StudyItem): StudyAnswer = when (item.kind) {
        ExerciseKind.CHOICE, ExerciseKind.LISTEN -> StudyAnswer.Choice(item.correctIndex)
        ExerciseKind.SPEAK -> StudyAnswer.Spoken(item.reference)
        ExerciseKind.GAP, ExerciseKind.TEXT -> StudyAnswer.Text(item.accepted.first())
        ExerciseKind.FLASHCARD -> error("The stable curriculum is not a self-rated deck.")
    }

    @Test fun terminalProgressWithoutPresentationMustNotBecomeANewAttempt() = runTest {
        withSession { repo, db, created ->
            var s = created
            repeat(5) {
                val item = assertNotNull(s.currentItem)
                s = repo.submitAnswer(s.id, item.id, correct(item))
                s = repo.advanceCurriculumLesson(s.id, progress(s).revision)
            }
            assertTrue(s.isResultReady)
            assertEquals(MobileCurriculumPhase.RESULT, progress(s).phase)
            val row = assertNotNull(db.dao().session(s.id))
            val partial = row.copy(preparationJson = json.encodeToString(assertNotNull(s.preparation).copy(mobilePresentation = null)))
            db.dao().saveSession(partial)
            assertFalse(assertNotNull(repo.refresh().activeSession).isResultReady)
            assertFails { repo.startStudy(request()) }
            assertEquals(partial, db.dao().session(s.id))
            assertEquals(1, db.dao().sessionsForProfile(Profile.DEMO.name).size)
            assertEquals(5, db.dao().answersForSession(s.id).size)
            assertEquals(1, db.dao().allGrants().size)
        }
    }

    @Test fun oldAcknowledgeStillAdvancesAtomicallyAndReplaysWithoutSkipping() = runTest {
        withSession { repo, db, s ->
            val feedback = firstFeedback(repo, s)
            val current = repo.acknowledgeFeedback(s.id, s.items[0].id)
            assertEquals(MobileCurriculumPhase.QUESTION, progress(current).phase)
            assertEquals(progress(feedback).revision + 1, progress(current).revision)
            assertEquals(1, current.feedbackAcknowledgedCount)
            assertEquals(1, progress(current).acknowledgedCount)
            val row = db.dao().session(s.id)
            assertEquals(current, repo.acknowledgeFeedback(s.id, s.items[0].id))
            assertEquals(row, db.dao().session(s.id))
        }
    }
}
