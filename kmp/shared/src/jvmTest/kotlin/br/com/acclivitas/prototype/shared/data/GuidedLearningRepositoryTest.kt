package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.pausa.core.Profile
import br.com.pausa.core.StudySource
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GuidedLearningRepositoryTest {
    private fun catalog() = PackagedCurriculumCatalog {
        Files.readString(Path.of("src/commonMain/composeResources/files/curriculum").resolve(it))
    }

    @Test
    fun wrongAndRepeatedAnswersNeverAdvanceOrGrantAndProgressSurvivesReopen() = runTest {
        val folder = Files.createTempDirectory("kmp-guided-")
        val file = folder.resolve("study.db").toString()
        var database = createAcclivitasDatabaseBuilder(file).build()
        try {
            val study = RoomStudyRepository(database, catalog())
            val before = study.initialize()
            val guided = assertNotNull(study.guidedLearning)
            val target = GuidedTarget.Foundation("en")
            val first = guided.load(Profile.DEMO, target)
            val question = first.plan.entries[0].question!!
            val wrong = question.options.indexOfFirst { it != question.answer }
            val failed = guided.advance(Profile.DEMO, target, first.plan.entries[0].id, choiceIndex = wrong)
            assertFalse(failed.correct == true)
            assertEquals(0, failed.state.nextIndex)
            val right = question.options.indexOf(question.answer)
            val advanced = guided.advance(Profile.DEMO, target, first.plan.entries[0].id, choiceIndex = right)
            assertEquals(1, advanced.state.nextIndex)
            guided.advance(Profile.DEMO, target, first.plan.entries[0].id, choiceIndex = right)
            assertEquals(1, guided.load(Profile.DEMO, target).nextIndex)
            val after = study.refresh()
            assertEquals(before.budget, after.budget)
            assertTrue(after.sessions.isEmpty())
            assertTrue(after.bonusGrants.isEmpty())
            assertTrue(after.completions.isEmpty())
            database.close()
            database = createAcclivitasDatabaseBuilder(file).build()
            val reopened = RoomStudyRepository(database, catalog())
            reopened.initialize()
            assertEquals(1, reopened.guidedLearning!!.load(Profile.DEMO, target).nextIndex)
            reopened.changeProfile(Profile.NORMAL)
            assertEquals(0, reopened.guidedLearning!!.load(Profile.NORMAL, target).nextIndex)
            assertFailsWith<IllegalStateException> {
                reopened.guidedLearning!!.advance(Profile.DEMO, target, first.plan.entries[1].id, choiceIndex = 0)
            }
        } finally {
            database.close()
            folder.toFile().deleteRecursively()
        }
    }

    @Test
    fun realLessonRequiresGuidanceAndPreviousLessonAndKeepsPreparationSnapshot() = runTest {
        val folder = Files.createTempDirectory("kmp-real-lesson-")
        val db = createAcclivitasDatabaseBuilder(folder.resolve("study.db").toString()).build()
        try {
            val repo = RoomStudyRepository(db, catalog())
            repo.initialize()
            val request = StartStudy(StudySource.Lesson("en-a1-01:0"), countForBalance = false)
            assertFailsWith<IllegalStateException> { repo.startStudy(request) }
            val guided = repo.guidedLearning!!
            for (target in listOf(GuidedTarget.Foundation("en"), GuidedTarget.Lesson("en-a1-01:0"))) {
                var state = guided.load(Profile.DEMO, target)
                while (!state.complete) {
                    val entry = state.plan.entries[state.nextIndex]
                    val answer = entry.question?.let { it.options.indexOf(it.answer) }
                    state = guided.advance(Profile.DEMO, target, entry.id, answer, "Minha prática escrita").state
                }
            }
            val session = repo.startStudy(request)
            assertFalse(session.preparation!!.isSyntheticSample)
            assertEquals("course:en-a1-01:0", session.items[0].id)
            assertFailsWith<IllegalStateException> {
                repo.startStudy(StartStudy(StudySource.Lesson("en-a1-01:1")))
            }
            assertTrue(repo.refresh().bonusGrants.isEmpty())
        } finally {
            db.close()
            folder.toFile().deleteRecursively()
        }
    }

    @Test
    fun authoredProductionInAllSevenLanguagesRequiresReflectionAndDoesNotCreateAResultOrBonus() = runTest {
        val folder = Files.createTempDirectory("kmp-guided-production-")
        val db = createAcclivitasDatabaseBuilder(folder.resolve("study.db").toString()).build()
        try {
            val curriculum = catalog()
            curriculum.initialize()
            assertEquals(setOf("en", "es", "fr", "it", "de", "ja", "ko"), curriculum.courses.map { it.language }.toSet())
            val repo = RoomStudyRepository(db, curriculum)
            val before = repo.initialize()
            val guided = assertNotNull(repo.guidedLearning)
            for (course in curriculum.courses) {
                val b1 = course.units.first { it.level == "B1" }
                val target = GuidedTarget.Lesson(b1.lessons.first().id)
                var state = guided.load(Profile.DEMO, target)
                val productionIndex = state.plan.entries.indexOfFirst { it.productionPrompt != null }
                assertTrue(productionIndex >= 0, "${course.language} B1 contains authored production")

                while (state.nextIndex < productionIndex) {
                    val entry = state.plan.entries[state.nextIndex]
                    val answer = entry.question?.let { it.options.indexOf(it.answer) }
                    state = guided.advance(Profile.DEMO, target, entry.id, choiceIndex = answer).state
                }
                val production = state.plan.entries[state.nextIndex]
                assertNotNull(production.productionPrompt)
                assertFailsWith<IllegalArgumentException>("${course.language} production requires reflection") {
                    guided.advance(Profile.DEMO, target, production.id)
                }

                val advanced = guided.advance(
                    Profile.DEMO, target, production.id,
                    choiceIndex = production.question?.let { it.options.indexOf(it.answer) },
                    reflection = "Minha própria resposta de duas frases.",
                )
                assertEquals(productionIndex + 1, advanced.state.nextIndex, course.language)
            }
            val after = repo.refresh()
            assertEquals(before.budget, after.budget)
            assertTrue(after.sessions.isEmpty())
            assertTrue(after.bonusGrants.isEmpty())
            assertTrue(after.completions.isEmpty())
        } finally {
            db.close()
            folder.toFile().deleteRecursively()
        }
    }
}
