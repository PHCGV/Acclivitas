package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.pausa.core.Profile
import br.com.pausa.core.StudySource
import br.com.pausa.core.StudyAnswer
import java.nio.file.Files
import java.nio.file.Path
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class MobileCurriculumCreationTest {
    @Test fun presentationCannotBypassPreparationAndKeepsTheFiveOriginalItems() = runTest {
        val folder = Files.createTempDirectory("curriculum-mobile-creation-")
        val db = createAcclivitasDatabaseBuilder(folder.resolve("study.db").toString()).build()
        try {
            val catalog = PackagedCurriculumCatalog {
                Files.readString(Path.of("src/commonMain/composeResources/files/curriculum").resolve(it))
            }
            val repo = RoomStudyRepository(db, catalog)
            repo.initialize()
            val course = catalog.courses.first { it.language == "de" }
            val unit = catalog.unit(course.units.first { it.level == "A2" }.id)
            val lesson = unit.lessons.first()
            val request = StartStudy(StudySource.Lesson(lesson.id), curriculumMobilePresentation = true)
            assertFailsWith<IllegalStateException> { repo.startStudy(request) }
            assertTrue(repo.refresh().sessions.isEmpty())
            val target = GuidedTarget.Lesson(lesson.id)
            var guided = repo.guidedLearning!!.load(Profile.DEMO, target)
            while (!guided.complete) {
                val entry = guided.plan.entries[guided.nextIndex]
                guided = repo.guidedLearning!!.advance(guided.profile, target, entry.id,
                    entry.question?.let { it.options.indexOf(it.answer) }, "Minha prática.").state
            }
            val session = repo.startStudy(request)
            assertEquals(lesson.items, session.items)
            assertNull(session.preparation?.mobileLesson)
            assertEquals(lesson.id, assertNotNull(session.preparation?.mobilePresentation).lessonId)
            assertEquals(MobileCurriculumPhase.QUESTION, assertNotNull(session.preparation?.mobileProgress).phase)
            assertEquals(session.id, session.preparation!!.mobileProgress!!.scope.sessionId)
            assertEquals(session.id, repo.startStudy(request).id)
            val first = session.items.first()
            val feedback = repo.submitAnswer(session.id, first.id, StudyAnswer.Choice(first.correctIndex))
            val next = feedback.items[1]
            val escaped = mutableListOf<String>()
            if (runCatching { repo.useWrittenAlternative(session.id, next.id) }.isSuccess) escaped += "written alternative"
            if (runCatching { repo.saveDraft(session.id, next.id, StudyAnswer.Choice(next.correctIndex)) }.isSuccess) escaped += "draft"
            if (runCatching { repo.learningEvidence!!.sessionHelp(session.id, next.id, LearningHelp.EXPLANATION) }.isSuccess) escaped += "help"
            assertEquals(emptyList(), escaped, "The next item stays closed until feedback is acknowledged")
        } finally {
            db.close()
            folder.toFile().deleteRecursively()
        }
    }
}
