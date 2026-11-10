package br.com.pausa.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.pausa.core.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],application=android.app.Application::class)
class LanguageCourseTest {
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
