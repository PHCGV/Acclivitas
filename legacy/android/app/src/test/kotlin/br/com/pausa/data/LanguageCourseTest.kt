package br.com.pausa.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.pausa.core.*
import kotlinx.coroutines.runBlocking
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],application=android.app.Application::class)
class LanguageCourseTest {
    @Test fun `Android loads all French Italian and German units with stable keys and usable answers`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val course = CourseBank.load(context, QuestionBank.load(context))
        val ids = course.items.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        val firstUnits = mapOf("fr-FR" to "fr-a1-p01", "it-IT" to "it-a1-p01", "de-DE" to "de-a1-u01")
        for ((locale, firstUnit) in firstUnits) {
            val language = locale.substringBefore('-')
            val units = course.units.filter { it.language == language }
            assertEquals(mapOf("A1" to 12, "A2" to 12, "B1" to 24, "B2" to 24), units.groupingBy { it.level }.eachCount())
            assertEquals(firstUnit, units.first().id)
            assertEquals(1800, units.sumOf { it.items.size })
            assertFalse(course.applications.any { it.language == language })
            for (unit in units) {
                val lessons = (0..4).map { course.lesson("${unit.id}:$it")!! }
                assertEquals(listOf(false, false, false, false, true), lessons.map { it.checkpoint })
                assertEquals(unit.items, lessons.flatMap { it.items })
                assertTrue(unit.references.isNotEmpty())
                assertTrue(unit.editorialStatus.orEmpty().contains("revisão humana"))
                for (lesson in lessons) {
                    assertEquals(5, lesson.items.size)
                    assertEquals(ExerciseKind.entries.toSet() - ExerciseKind.FLASHCARD, lesson.items.map { it.kind }.toSet())
                    for (item in lesson.items) {
                        assertTrue(item.id.startsWith("${unit.id}-"))
                        assertEquals(locale, item.locale)
                        assertFalse(item.semanticCorrection)
                        val answer = if (item.options.isEmpty()) StudyAnswer.Text(item.accepted.first())
                            else StudyAnswer.Choice(item.correctIndex)
                        assertTrue(item.id, StudyRules.correct(item, answer))
                    }
                }
            }
        }
    }

    @Test fun `adding courses to an existing database preserves English and Spanish and resumes a new course after reopening`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bank = QuestionBank.load(context)
        val course = CourseBank.load(context, bank)
        val name = "course-upgrade-${UUID.randomUUID()}.db"
        suspend fun <T> withDatabase(block: suspend (PausaDatabase) -> T): T {
            val db = Room.databaseBuilder(context, PausaDatabase::class.java, name).build()
            try {
                return block(db)
            } finally {
                db.close()
            }
        }
        try {
            val (englishAttempt, spanishAttempt) = withDatabase { db ->
                val repo = StudyRepository(db, bank, course = course)
                repo.initialize()
                repo.setCourseLevel("B1")
                val english = course.lessons("B1", "en", StudyCourse.ENGLISH.id).first()
                val pending = repo.startStudy(StudySource.Lesson(english.id), countForBalance = false)
                val question = english.items.first()
                repo.submitAnswer(pending.id, question.id, StudyAnswer.Choice(question.correctIndex))
                repo.setCourseLanguage("es")
                repo.setCourseLevel("B2")
                val spanish = course.lessons("B2", "es").first()
                val complete = repo.startStudy(StudySource.Lesson(spanish.id), countForBalance = false)
                for (item in spanish.items) {
                    val answer = if (item.options.isEmpty()) StudyAnswer.Text(item.accepted.first())
                        else StudyAnswer.Choice(item.correctIndex)
                    repo.submitAnswer(complete.id, item.id, answer)
                }
                db.openHelper.writableDatabase.execSQL("DELETE FROM course_state WHERE language IN ('fr','it','de')")
                pending.id to complete.id
            }
            val germanAttempt = withDatabase { db ->
                val repo = StudyRepository(db, bank, course = course)
                repo.initialize()
                val restored = repo.snapshot.value!!
                assertEquals("es", restored.language)
                assertEquals("B2", restored.courseState.level)
                assertEquals(5, db.dao().attempt(spanishAttempt)!!.correct)
                assertTrue(restored.completions.any { it.lessonId == db.dao().attempt(spanishAttempt)!!.sourceId })
                repo.setCourseLanguage("en")
                assertEquals("B1", repo.snapshot.value!!.courseState.level)
                assertEquals(listOf(1), db.dao().attempt(englishAttempt)!!.answers)
                repo.setCourseLanguage("de")
                assertEquals("A1", repo.snapshot.value!!.courseState.level)
                val first = course.lessons("A1", "de").first()
                val attempt = repo.startStudy(StudySource.Lesson(first.id), countForBalance = false, allowSpeaking = false)
                assertEquals(first.id, attempt.sourceId)
                val item = StudyCodec.readItems(attempt.itemsJson!!).first()
                repo.submitAnswer(attempt.id, item.id, StudyAnswer.Choice(item.correctIndex))
                attempt
            }
            withDatabase { db ->
                val repo = StudyRepository(db, bank, course = course)
                repo.initialize()
                assertEquals("de", repo.snapshot.value!!.language)
                val resumed = repo.startStudy(StudySource.Lesson(germanAttempt.sourceId!!), countForBalance = false, allowSpeaking = false)
                assertEquals(germanAttempt.id, resumed.id)
                assertEquals(listOf(1), resumed.answers)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test fun `new courses use written fallbacks and require four answers before unlocking the next stage`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bank = QuestionBank.load(context)
        val course = CourseBank.load(context, bank)
        val db = Room.inMemoryDatabaseBuilder(context, PausaDatabase::class.java).build()
        try {
            val repo = StudyRepository(db, bank, course = course)
            repo.initialize()
            repo.setCourseLanguage("fr")
            repo.setPreferences("DAILY", false, offerListening = false, offerSpeaking = false)
            val lessons = course.lessons("A1", "fr").take(6)
            for ((lesson, score) in listOf(lessons[0] to 3, lessons[0] to 4) + lessons.drop(1).take(4).map { it to 4 }) {
                val attempt = repo.startStudy(StudySource.Lesson(lesson.id), countForBalance = false)
                val items = StudyCodec.readItems(attempt.itemsJson!!)
                val originalSpeech = lesson.items.single { it.kind == ExerciseKind.SPEAK }
                val writtenSpeech = items.single { it.id == originalSpeech.id }
                assertEquals(ExerciseKind.TEXT, writtenSpeech.kind)
                assertEquals(originalSpeech.accepted, writtenSpeech.accepted)
                assertEquals(2, items.count { it.kind == ExerciseKind.CHOICE })
                for ((index, item) in items.withIndex()) {
                    val right = index < score
                    val answer = if (item.options.isEmpty()) StudyAnswer.Text(if (right) item.accepted.first() else "###")
                        else StudyAnswer.Choice(if (right) item.correctIndex else (item.correctIndex + 1) % item.options.size)
                    repo.submitAnswer(attempt.id, item.id, answer)
                }
                val completions = repo.snapshot.value!!.completions.map { it.lessonId }.toSet()
                assertEquals(score == 4, lesson.id in completions)
                assertEquals(score == 4, course.unlocked(lessons[lessons.indexOf(lesson) + 1].id, completions))
            }
            assertTrue(lessons[4].checkpoint)
            assertNotEquals(lessons[4].unit.id, lessons[5].unit.id)
        } finally {
            db.close()
        }
    }

    @Test fun `language switching shares bonuses and written fallback persists its real modality`() = runBlocking {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val db=Room.inMemoryDatabaseBuilder(context,PausaDatabase::class.java).build()
        try {
            val bank=QuestionBank.load(context);val course=CourseBank.load(context,bank)
            val repo=StudyRepository(db,bank,course=course);repo.initialize()
            for(language in listOf("en","es")) {
                repo.setCourseLanguage(language)
                val lesson=course.lessons("A1",language).first()
                val attempt=repo.startStudy(StudySource.Lesson(lesson.id),allowSpeaking=false)
                for(original in lesson.items) {
                    if(original.kind==ExerciseKind.LISTEN) repo.replaceListening(attempt.id,original.id)
                    val saved=db.dao().attempt(attempt.id)!!
                    val item=StudyCodec.readItems(saved.itemsJson!!).single {it.id==original.id}
                    assertFalse(item.kind==ExerciseKind.SPEAK)
                    if(original.kind==ExerciseKind.LISTEN) {
                        assertFalse(item.kind==ExerciseKind.LISTEN)
                        assertEquals(language,item.language)
                    }
                    val answer=if(item.kind==ExerciseKind.CHOICE) StudyAnswer.Choice(item.correctIndex)
                        else StudyAnswer.Text(item.accepted.first())
                    repo.submitAnswer(attempt.id,item.id,answer)
                }
                assertTrue(db.dao().attempt(attempt.id)!!.grantedMs>0)
            }
            assertEquals(2,repo.snapshot.value!!.current.rewardCount)
            repo.setCourseLanguage("en")
            assertEquals(2,repo.snapshot.value!!.current.rewardCount)
        } finally {db.close()}
    }

    @Test fun `Spanish catalogue covers 72 units with independent checkpoints and explicit references`() {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val course=CourseBank.load(context,QuestionBank.load(context))
        val spanish=course.units.filter {it.language=="es"}
        assertEquals(mapOf("A1" to 12,"A2" to 12,"B1" to 24,"B2" to 24),spanish.groupingBy {it.level}.eachCount())
        assertEquals(1800,spanish.sumOf {it.items.size})
        assertEquals(72,course.applications.count {it.language=="es"})
        spanish.forEach {unit ->
            assertTrue(unit.references.isNotEmpty())
            val practice=unit.items.take(20)
            assertTrue(unit.items.mapNotNull {it.context}.distinct().size>=3)
            course.lessons(unit.level,"es").filter {it.unit.id==unit.id && !it.checkpoint}.forEach {
                assertTrue(it.items.mapNotNull {q->q.context}.distinct().size>=2)
            }
            unit.items.drop(20).forEach {checkpoint ->
                assertFalse(practice.any {it.prompt==checkpoint.prompt && it.reference==checkpoint.reference})
            }
            unit.items.forEach {item ->
                assertEquals(item,StudyCodec.readItems(StudyCodec.items(listOf(item))).single())
                val answer=if(item.kind in setOf(ExerciseKind.CHOICE,ExerciseKind.LISTEN)) StudyAnswer.Choice(item.correctIndex)
                    else StudyAnswer.Text(item.accepted.first())
                assertTrue(item.id,StudyRules.correct(item,answer))
            }
        }
    }

    @Test fun `open production is frozen optional self assessment without balance or verified answers`() = runBlocking {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val db=Room.inMemoryDatabaseBuilder(context,PausaDatabase::class.java).build()
        try {
            val bank=QuestionBank.load(context);val course=CourseBank.load(context,bank)
            val repo=StudyRepository(db,bank,course=course);repo.initialize()
            val task=course.applications.first()
            try {repo.startApplication(task.id);fail("Checkpoint required")} catch(_:IllegalStateException) {}
            val state=repo.snapshot.value!!
            db.dao().saveCompletion(LessonCompletionEntity(state.current.profile,"${task.unitId}:4",1000))
            val record=repo.startApplication(task.id)
            repo.saveApplication(record.id,"Mi primera respuesta.","TEXT",listOf(-1,-1,-1,-1),false)
            repo.setCourseLanguage("en")
            val draft=repo.snapshot.value!!.applications.single()
            assertEquals("Mi primera respuesta.",draft.response)
            assertNull(draft.completedAt)
            assertEquals(task,ApplicationTask.read(draft.taskJson))
            repo.saveApplication(record.id,draft.response,"TEXT",listOf(2,1,2,1),true)
            assertNotNull(repo.snapshot.value!!.applications.single().completedAt)
            assertEquals(state.current,repo.snapshot.value!!.current)
            assertTrue(repo.snapshot.value!!.attempts.isEmpty())
            assertTrue(repo.snapshot.value!!.progress.isEmpty())
            repo.resetDemo()
            assertTrue(repo.snapshot.value!!.applications.isEmpty())
        } finally {db.close()}
    }

    @Test fun `changing languages keeps level and progress separate and never renews budget`() = runBlocking {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val db=Room.inMemoryDatabaseBuilder(context,PausaDatabase::class.java).build()
        try {
            val bank=QuestionBank.load(context);val course=CourseBank.load(context,bank)
            val repo=StudyRepository(db,bank,course=course);repo.initialize()
            repo.setCourseLevel("A2")
            val budget=repo.snapshot.value!!.current
            repo.setCourseLanguage("es")
            assertEquals("A1",repo.snapshot.value!!.courseState.level)
            repo.setCourseLevel("B2")
            repo.setCourseLanguage("en")
            assertEquals("A2",repo.snapshot.value!!.courseState.level)
            repo.setCourseLanguage("es")
            assertEquals("B2",repo.snapshot.value!!.courseState.level)
            assertEquals(budget,repo.snapshot.value!!.current)
        } finally {db.close()}
    }

    @Test fun `review resume is isolated by frozen language and snapshots round trip`() = runBlocking {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val db=Room.inMemoryDatabaseBuilder(context,PausaDatabase::class.java).build()
        try {
            val bank=QuestionBank.load(context);val course=CourseBank.load(context,bank)
            val repo=StudyRepository(db,bank,course=course);repo.initialize()
            val en=repo.startStudy(StudySource.Review,countForBalance=false)
            repo.setCourseLanguage("es")
            val es=repo.startStudy(StudySource.Review,countForBalance=false)
            assertNotEquals(en.id,es.id)
            assertEquals("en",en.language);assertEquals("es",es.language)
            assertTrue(StudyCodec.readItems(es.itemsJson!!).all {it.language=="es" && it.sourceRefs.isNotEmpty()})
            assertTrue(es.questionIds.toSet().intersect(en.questionIds.toSet()).isEmpty())
            repo.setCourseLanguage("en")
            assertEquals(en.id,repo.startStudy(StudySource.Review,countForBalance=false).id)
        } finally {db.close()}
    }
}
