package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.Profile
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudyItem
import br.com.pausa.core.StudySource
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.*

class CatalogJourneysTest {
    private class Clock : StudyClock {
        var day = 1
        override fun nowMillis() = 1_800_000_000_000L + day * 86_400_000L
        override fun localNow() = kotlinx.datetime.LocalDateTime.parse("2026-12-${day.toString().padStart(2, '0')}T10:00:00")
        override fun today() = localNow().date
    }
    private fun catalog() = PackagedCurriculumCatalog {
        Files.readString(Path.of("src/commonMain/composeResources/files/curriculum").resolve(it))
    }
    private fun answer(item: StudyItem): StudyAnswer = if (item.kind == ExerciseKind.CHOICE)
        StudyAnswer.Choice(item.correctIndex) else StudyAnswer.Text(item.accepted.first())

    private suspend fun prepare(repo: RoomStudyRepository, target: GuidedTarget) {
        val guided = repo.guidedLearning!!
        var state = guided.load(Profile.DEMO, target)
        while (!state.complete) {
            val entry = state.plan.entries[state.nextIndex]
            val correct = entry.question?.let { it.options.indexOf(it.answer) }
            if (entry.question != null) {
                val wrong = entry.question.options.indices.first { it != correct }
                val failed = guided.advance(Profile.DEMO, target, entry.id, wrong)
                assertFalse(failed.correct!!)
                assertEquals(state.nextIndex, failed.state.nextIndex)
            }
            if (entry.productionPrompt != null) {
                assertFailsWith<IllegalArgumentException> { guided.advance(Profile.DEMO, target, entry.id) }
            }
            val advanced = guided.advance(Profile.DEMO, target, entry.id, correct, "Minha produção e revisão.")
            val duplicate = guided.advance(Profile.DEMO, target, entry.id, correct, "Minha produção e revisão.")
            assertEquals(advanced.state.nextIndex, duplicate.state.nextIndex)
            state = advanced.state
        }
    }

    private fun journey(language: String) = runTest {
        val folder = Files.createTempDirectory("catalog-$language-")
        val filename = folder.resolve("study.db").toString()
        var database = createAcclivitasDatabaseBuilder(filename).build()
        try {
            val clock = Clock()
            val content = catalog(); content.initialize()
            var repo = RoomStudyRepository(database, content, clock); repo.initialize()
            val before = repo.refresh()
            prepare(repo, GuidedTarget.Foundation(language))
            assertEquals(before.budget, repo.refresh().budget)
            assertTrue(repo.refresh().sessions.isEmpty())
            for (level in listOf("A1", "A2", "B1", "B2")) {
                repo.selectLearning(language, level)
                val ref = content.courses.single { it.language == language }.units.first { it.level == level }
                val unit = content.unit(ref.id)
                if (unit.application != null) assertFailsWith<IllegalStateException> {
                    repo.guidedLearning!!.applications.load(Profile.DEMO, unit.id)
                }
                for ((position, lesson) in unit.lessons.withIndex()) {
                    if (position == 0) assertFailsWith<IllegalStateException> {
                        repo.startStudy(StartStudy(StudySource.Lesson(unit.lessons[1].id), false, useWrittenAlternatives = true))
                    }
                    val stateBeforeGuidance = repo.refresh()
                    prepare(repo, GuidedTarget.Lesson(lesson.id))
                    assertEquals(stateBeforeGuidance.budget, repo.refresh().budget)
                    assertEquals(stateBeforeGuidance.sessions, repo.refresh().sessions)
                    var session = repo.startStudy(StartStudy(StudySource.Lesson(lesson.id), false, useWrittenAlternatives = true))
                    assertEquals(language, session.language)
                    assertTrue(session.items.all { it.language == language })
                    assertEquals(lesson.checkpoint, session.preparation == null)
                    for ((i, item) in session.items.withIndex()) {
                        val response = if (position == 0 && i == 0) StudyAnswer.Choice((item.correctIndex + 1) % item.options.size) else answer(item)
                        repo.saveDraft(session.id, item.id, response)
                        session = repo.submitAnswer(session.id, item.id, response)
                        assertEquals(i + 1, session.answers.size)
                        assertEquals(session.answers, repo.submitAnswer(session.id, item.id, response).answers)
                        if (i == 4) assertFalse(session.isResultReady)
                        session = repo.acknowledgeFeedback(session.id, item.id)
                    }
                    assertTrue(session.isResultReady)
                    assertEquals(if (position == 0) 4 else 5, session.score)
                    assertEquals(0L, session.grantedMs)
                }
                if (unit.application != null) {
                    val applications = repo.guidedLearning!!.applications
                    val application = applications.load(Profile.DEMO, unit.id)
                    val response = UnitApplicationResponse("Texto de minha própria autoria.", setOf(0))
                    val prior = repo.refresh()
                    assertFailsWith<IllegalArgumentException> {
                        applications.save(Profile.DEMO, unit.id, UnitApplicationResponse(""), application.progressKey)
                    }
                    applications.save(Profile.DEMO, unit.id, response, application.progressKey)
                    val changedApplication = object : CurriculumCatalog by content {
                        override suspend fun unit(id: String) = content.unit(id).let { current ->
                            current.copy(application = current.application?.copy(prompt = "Novo objetivo autoral"))
                        }
                    }
                    val updatedApplications = UnitApplicationRepository(database, changedApplication, clock)
                    assertFailsWith<IllegalStateException> {
                        updatedApplications.save(Profile.DEMO, unit.id, response, application.progressKey)
                    }
                    assertEquals(response, applications.load(Profile.DEMO, unit.id).response)
                    assertEquals(prior.sessions, repo.refresh().sessions)
                    assertEquals(prior.budget, repo.refresh().budget)
                }
                clock.day++
                val review = repo.startStudy(StartStudy(StudySource.Review, false, useWrittenAlternatives = true))
                val due = repo.refresh().progress.filter { it.verified.due?.let { date -> date <= clock.today() } == true }
                    .map { it.verified.questionId }.toSet()
                assertTrue(review.items.take(3).all { it.id in due }, "$language/$level prioritizes due items")
                assertEquals(5, review.items.map { it.id }.distinct().size)
                assertTrue(review.items.all { it.language == language })
                val available = content.courses.single { it.language == language }.units.filter { it.level == level }
                    .flatMap { content.unit(it.id).lessons.flatMap { lesson -> lesson.items } }.map { it.id }.toSet()
                assertTrue(review.items.all { it.id in available }, "$language/$level review stays in selected level")
                database.close()
                database = createAcclivitasDatabaseBuilder(filename).build()
                repo = RoomStudyRepository(database, catalog(), clock); repo.initialize()
                assertEquals(review.items, repo.refresh().activeSession!!.items)
                assertEquals(review.id, repo.startStudy(StartStudy(StudySource.Review, false, useWrittenAlternatives = true)).id)
                if (unit.application != null) {
                    assertEquals("Texto de minha própria autoria.", repo.guidedLearning!!.applications.load(Profile.DEMO, unit.id).response.text)
                }
                assertEquals(language, repo.refresh().settings.learningLanguage)
                assertEquals(level, repo.refresh().settings.learningLevel)
            }
            assertTrue(repo.refresh().bonusGrants.isEmpty())
            assertEquals(before.budget, repo.refresh().budget)
            repo.changeProfile(Profile.NORMAL)
            assertEquals(0, repo.guidedLearning!!.load(Profile.NORMAL, GuidedTarget.Foundation(language)).nextIndex)
            assertTrue(repo.refresh().sessions.isEmpty())
        } finally { database.close(); folder.toFile().deleteRecursively() }
    }

    @Test fun reviewKeepsItsFiveFrozenItemsAcrossSelectionDateAndReopen() = runTest {
        val folder = Files.createTempDirectory("catalog-review-recovery-")
        val file = folder.resolve("study.db").toString()
        var database = createAcclivitasDatabaseBuilder(file).build()
        try {
            val clock = Clock()
            var repo = RoomStudyRepository(database, catalog(), clock); repo.initialize()
            repo.selectLearning("en", "A1")
            val frozen = repo.startStudy(StartStudy(StudySource.Review, false, useWrittenAlternatives = true))
            repo.saveDraft(frozen.id, frozen.items.first().id, answer(frozen.items.first()))
            val before = repo.refresh()
            repo.selectLearning("ko", "B2")
            clock.day++
            database.close(); database = createAcclivitasDatabaseBuilder(file).build()
            repo = RoomStudyRepository(database, catalog(), clock); repo.initialize()
            assertEquals(frozen.items, repo.refresh().activeSession!!.items)
            assertEquals(before.activeSession!!.currentDraft, repo.refresh().activeSession!!.currentDraft)
            repo.selectLearning("en", "A1")
            val resumed = repo.startStudy(StartStudy(StudySource.Review, false, useWrittenAlternatives = true))
            assertEquals(frozen.id, resumed.id)
            assertEquals(frozen.items, resumed.items)
            assertEquals(5, resumed.items.map { it.id }.distinct().size)
            assertEquals(before.budget, repo.refresh().budget)
            assertTrue(repo.refresh().bonusGrants.isEmpty())
        } finally { database.close(); folder.toFile().deleteRecursively() }
    }

    @Test fun failedFinalRewardWriteRollsBackAndRetryGrantsOnlyOnce() = runTest {
        val folder = Files.createTempDirectory("catalog-write-recovery-")
        val file = folder.resolve("study.db").toString()
        var database = createAcclivitasDatabaseBuilder(file).build()
        fun sql(statement: String) {
            androidx.sqlite.driver.bundled.BundledSQLiteDriver().open(file).use { connection ->
                connection.prepare(statement).use { it.step() }
            }
        }
        try {
            val clock = Clock()
            var repo = RoomStudyRepository(database, catalog(), clock); repo.initialize()
            val session = repo.startStudy(StartStudy(StudySource.Review, true, useWrittenAlternatives = true))
            for (item in session.items.take(4)) {
                repo.submitAnswer(session.id, item.id, answer(item))
                repo.acknowledgeFeedback(session.id, item.id)
            }
            val before = repo.refresh()
            sql("CREATE TRIGGER fail_reward BEFORE INSERT ON bonus_grants BEGIN SELECT RAISE(ABORT, 'injected write failure'); END")
            val last = session.items.last()
            assertFails { repo.submitAnswer(session.id, last.id, answer(last)) }
            val failed = repo.refresh()
            assertEquals(before.budget, failed.budget)
            assertEquals(before.activeSession, failed.activeSession)
            assertEquals(before.progress, failed.progress)
            assertEquals(before.bonusGrants, failed.bonusGrants)
            sql("DROP TRIGGER fail_reward")
            repo.submitAnswer(session.id, last.id, answer(last))
            repo.submitAnswer(session.id, last.id, answer(last))
            repo.acknowledgeFeedback(session.id, last.id)
            database.close(); database = createAcclivitasDatabaseBuilder(file).build()
            repo = RoomStudyRepository(database, catalog(), clock); repo.initialize()
            assertEquals(5, repo.refresh().activeSession!!.answers.size)
            assertTrue(repo.refresh().activeSession!!.isResultReady)
            assertEquals(1, repo.refresh().bonusGrants.size)
            assertEquals(before.budget.remainingMs + 30_000L, repo.refresh().budget.remainingMs)
        } finally { database.close(); folder.toFile().deleteRecursively() }
    }

    @Test fun english() = journey("en")
    @Test fun spanish() = journey("es")
    @Test fun french() = journey("fr")
    @Test fun italian() = journey("it")
    @Test fun german() = journey("de")
    @Test fun japanese() = journey("ja")
    @Test fun korean() = journey("ko")
}
