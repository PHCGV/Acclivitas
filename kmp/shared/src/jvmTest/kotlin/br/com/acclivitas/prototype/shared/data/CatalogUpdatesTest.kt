package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.pausa.core.Profile
import br.com.pausa.core.StudySource
import br.com.pausa.core.StudyAnswer
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.*

class CatalogUpdatesTest {
    private fun packaged() = PackagedCurriculumCatalog {
        Files.readString(Path.of("src/commonMain/composeResources/files/curriculum").resolve(it))
    }

    @Test fun newCourseAndGuidanceVersionPreserveFrozenSessionAndRequireNewPreparation() = runTest {
        val folder = Files.createTempDirectory("catalog-version-")
        val file = folder.resolve("study.db").toString()
        var db = createAcclivitasDatabaseBuilder(file).build()
        try {
            val original = packaged(); original.initialize()
            val repo = RoomStudyRepository(db, original); repo.initialize()
            val guided = repo.guidedLearning!!
            for (target in listOf(GuidedTarget.Foundation("en"), GuidedTarget.Lesson("en-a1-01:0"))) {
                var state = guided.load(Profile.DEMO, target)
                while (!state.complete) {
                    val e = state.plan.entries[state.nextIndex]
                    state = guided.advance(Profile.DEMO, target, e.id, e.question?.let { it.options.indexOf(it.answer) }, "Prática").state
                }
            }
            val oldFoundation = guided.load(Profile.DEMO, GuidedTarget.Foundation("en"))
            val session = repo.startStudy(StartStudy(StudySource.Lesson("en-a1-01:0"), false, useWrittenAlternatives = true))
            val item = session.items.first()
            repo.saveDraft(session.id, item.id, StudyAnswer.Choice(item.correctIndex))
            val frozen = repo.refresh()
            db.close(); db = createAcclivitasDatabaseBuilder(file).build()
            val updated = object : CurriculumCatalog by original {
                override val courses get() = original.courses.map { it.copy(version = it.version + ":updated") }
                override suspend fun foundations(language: String) = original.foundations(language).let {
                    it.copy(version = it.version + ":updated")
                }
                override suspend fun unit(id: String) = original.unit(id).let { unit ->
                    unit.copy(version = unit.version + ":updated", lessons = unit.lessons.map { lesson ->
                        lesson.copy(guided = lesson.guided.copy(version = lesson.guided.version + ":updated"))
                    })
                }
            }
            val reopened = RoomStudyRepository(db, updated); reopened.initialize()
            val after = reopened.refresh()
            assertEquals(frozen.activeSession, after.activeSession)
            assertEquals(frozen.budget, after.budget)
            assertEquals(session.items, after.activeSession!!.items)
            assertEquals(session.preparation, after.activeSession!!.preparation)
            val newFoundation = reopened.guidedLearning!!.load(Profile.DEMO, GuidedTarget.Foundation("en"))
            assertEquals(0, newFoundation.nextIndex)
            assertNotEquals(oldFoundation.progressKey, newFoundation.progressKey)
            assertFailsWith<IllegalStateException> {
                reopened.guidedLearning!!.advance(Profile.DEMO, GuidedTarget.Foundation("en"), newFoundation.plan.entries.first().id,
                    choiceIndex = 0, expectedPlanVersion = oldFoundation.plan.version)
            }
            assertTrue(reopened.refresh().bonusGrants.isEmpty())
        } finally { db.close(); folder.toFile().deleteRecursively() }
    }
}
