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
class EnglishTrackTest {
    @Test fun `English courses isolate levels reviews completions and Portuguese help evidence`() = runBlocking {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val db=Room.inMemoryDatabaseBuilder(context,PausaDatabase::class.java).build()
        try {
            val bank=QuestionBank.load(context);val course=CourseBank.load(context,bank)
            val repo=StudyRepository(db,bank,course=course);repo.initialize()
            assertEquals(StudyCourse.ENGLISH.id,repo.snapshot.value!!.courseId)
            repo.setCourseLevel("B1")
            val fresh=repo.startStudy(StudySource.Review,countForBalance=false)
            assertEquals(StudyCourse.ENGLISH.id,fresh.courseId)
            val item=StudyCodec.readItems(fresh.itemsJson!!).first()
            assertFalse(item.helpPt.isNullOrBlank())
            repo.recordHelp(fresh.id,item.id)
            repo.recordHelp(fresh.id,item.id)
            val saved=db.dao().attempt(fresh.id)!!
            assertEquals(listOf(item.id),saved.helpedItemIds)
            assertEquals(fresh.itemsJson,saved.itemsJson)
            repo.setEnglishCourse(StudyCourse.ENGLISH_LEGACY.id)
            assertEquals("A1",repo.snapshot.value!!.courseState.level)
            repo.setCourseLevel("A2")
            val old=repo.startStudy(StudySource.Review,countForBalance=false)
            assertNotEquals(fresh.id,old.id)
            assertTrue(old.questionIds.toSet().intersect(fresh.questionIds.toSet()).isEmpty())
            repo.setEnglishCourse(StudyCourse.ENGLISH.id)
            assertEquals("B1",repo.snapshot.value!!.courseState.level)
            assertEquals(fresh.id,repo.startStudy(StudySource.Review,countForBalance=false).id)
            assertTrue(repo.snapshot.value!!.completions.isEmpty())
            assertEquals(0,repo.snapshot.value!!.current.rewardCount)
            val task=course.applications.first {it.courseId==StudyCourse.ENGLISH.id}
            db.dao().saveCompletion(LessonCompletionEntity("DEMO","${task.unitId}:4",1000))
            val production=repo.startApplication(task.id)
            assertEquals(StudyCourse.ENGLISH.id,production.courseId)
            assertEquals(task,ApplicationTask.read(production.taskJson))
            repo.saveApplication(production.id,task.example,"TEXT",listOf(2,2,2,2),true)
            assertNotNull(db.dao().application(production.id)!!.completedAt)
            assertEquals(0,repo.snapshot.value!!.current.rewardCount)
            repo.switchProfile(Profile.NORMAL)
            assertEquals("A1",repo.snapshot.value!!.courseState.level)
            assertTrue(repo.snapshot.value!!.applications.isEmpty())
            repo.switchProfile(Profile.DEMO)
            assertEquals("B1",repo.snapshot.value!!.courseState.level)
            assertEquals(1,repo.snapshot.value!!.applications.size)
        } finally { db.close() }
    }

    @Test fun `English catalogue supplies independently assessed A1 through B2 with traceable objectives`() {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val course=CourseBank.load(context,QuestionBank.load(context))
        val units=course.units.filter {it.courseId==StudyCourse.ENGLISH.id}
        assertEquals(mapOf("A1" to 12,"A2" to 12,"B1" to 24,"B2" to 24),units.groupingBy {it.level}.eachCount())
        assertEquals(1800,units.sumOf {it.items.size})
        val positions=units.groupingBy {it.items.first().correctIndex}.eachCount()
        assertEquals(setOf(0,1,2,3),positions.keys)
        assertTrue(positions.values.all {it<units.size/2})
        assertEquals(72,course.applications.count {it.courseId==StudyCourse.ENGLISH.id})
        assertEquals(480,course.units.filter {it.courseId==StudyCourse.ENGLISH_LEGACY.id}.sumOf {it.items.size})
        units.forEach {unit ->
            assertTrue(unit.references.any {it.contains("2020")})
            assertEquals("DRAFT_REQUIRES_PEDAGOGICAL_REVIEW",unit.editorialStatus)
            assertTrue(unit.items.mapNotNull {it.context}.distinct().size>=3)
            val lessons=course.lessons(unit.level,"en",unit.courseId).filter {it.unit.id==unit.id}
            assertEquals(5,lessons.size)
            lessons.take(4).forEach {assertTrue(it.items.mapNotNull {q->q.context}.distinct().size>=2)}
            assertEquals(unit.items.drop(20),lessons.last().items)
            assertTrue(unit.items.drop(20).none {q->unit.items.take(20).any {it.reference==q.reference && it.prompt==q.prompt}})
            unit.items.forEach {item ->
                assertEquals(item,StudyCodec.readItems(StudyCodec.items(listOf(item))).single())
                if(unit.level.startsWith("B")) assertFalse(item.helpPt.isNullOrBlank())
                if(item.kind==ExerciseKind.SPEAK) {
                    val written=StudyRules.withoutSpeech(item)
                    assertTrue(written.prompt.contains(written.accepted.single()))
                    assertEquals(item.courseId,written.courseId)
                }
                if(item.kind==ExerciseKind.LISTEN) {
                    val written=StudyRules.withoutListening(item)
                    assertEquals(ExerciseKind.CHOICE,written.kind)
                    assertEquals(item.options,written.options)
                    assertTrue(written.prompt.contains(item.reference))
                }
                val answer=if(item.kind in setOf(ExerciseKind.CHOICE,ExerciseKind.LISTEN)) StudyAnswer.Choice(item.correctIndex) else StudyAnswer.Text(item.accepted.first())
                assertTrue(item.id,StudyRules.correct(item,answer))
            }
        }
    }
}
