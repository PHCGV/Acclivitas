package br.com.pausa.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.pausa.core.*
import kotlinx.coroutines.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34], application=android.app.Application::class)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class StudySessionsTest {
    private lateinit var db:PausaDatabase
    private lateinit var repo:StudyRepository
    @Before fun setup() = runBlocking {
        val c=ApplicationProvider.getApplicationContext<Context>()
        val bank=QuestionBank.load(c)
        db=Room.inMemoryDatabaseBuilder(c,PausaDatabase::class.java).build()
        repo=StudyRepository(db,bank,course=CourseBank.load(c,bank))
        repo.initialize();repo.setEnglishCourse(StudyCourse.ENGLISH_LEGACY.id);repo.acceptDisclosure();repo.setSelectedPackages(setOf("test.social"));repo.setActive(true)
    }
    @After fun close(){db.close()}
    private fun answer(item:StudyItem):StudyAnswer = if(item.kind in setOf(ExerciseKind.CHOICE,ExerciseKind.LISTEN)) StudyAnswer.Choice(item.correctIndex)
        else if(item.kind==ExerciseKind.FLASHCARD) StudyAnswer.SelfRating(true) else StudyAnswer.Text(item.accepted.first())
    private suspend fun finish(a:AttemptEntity) {
        StudyCodec.readItems(a.itemsJson!!).forEach { repo.submitAnswer(a.id,it.id,answer(it)) }
    }
    @Test fun `bonus reasons preserve start conditions after balance changes`() = runBlocking {
        val lesson=repo.course!!.lessons("A1").first()
        val practice=repo.startStudy(StudySource.Lesson(lesson.id),countForBalance=false)
        repo.consume(60_000,"test.social",true)
        finish(practice)
        val saved=repo.snapshot.value!!.attempts.first {it.id==practice.id}
        assertEquals(0L,saved.grantedMs)
        assertTrue(saved.bonusReason!!.contains("escolheu só estudar"))
        val eligible=repo.startStudy(StudySource.Lesson(lesson.id))
        finish(eligible)
        val rewarded=repo.snapshot.value!!.attempts.first {it.id==eligible.id}
        assertEquals(30_000L,rewarded.grantedMs);assertNull(rewarded.bonusReason)
    }
    @Test fun `revisiting an approved lesson preserves its original completion date`() = runBlocking {
        var clock=1000L
        repo=StudyRepository(db,repo.bank,now={clock},course=repo.course)
        repo.initialize()
        val source=StudySource.Lesson(repo.course!!.lessons("A1").first().id)
        finish(repo.startStudy(source))
        val first=repo.snapshot.value!!.completions.single().completedAt
        clock=5000L
        finish(repo.startStudy(source))
        assertEquals(first,repo.snapshot.value!!.completions.single().completedAt)
    }
    @Test fun `course gates lessons advances on approval and isolates profiles`() = runBlocking {
        val lessons=repo.course!!.lessons("A1")
        assertTrue(runCatching { repo.startStudy(StudySource.Lesson(lessons[1].id)) }.isFailure)
        val a=repo.startStudy(StudySource.Lesson(lessons[0].id));finish(a)
        assertEquals(1,repo.snapshot.value!!.completions.size)
        assertNotNull(repo.startStudy(StudySource.Lesson(lessons[1].id)))
        repo.switchProfile(Profile.NORMAL)
        assertTrue(repo.snapshot.value!!.completions.isEmpty())
        repo.setCourseLevel("A2")
        assertEquals("A2",repo.snapshot.value!!.courseState.level)
    }
    @Test fun `self review snapshots mode and content and grants only one shared reward`() = runBlocking {
        val items=(1..5).map { StudyItem("anki:$it",ExerciseKind.TEXT,"Word $it","Resposta $it",listOf("Resposta $it"),explanation="Explicação") }
        val deck=repo.installDeck("Words","source",EvaluationMode.SELF,items,"DEMO")
        repo.consume(60_000,"test.social",true)
        val a=repo.startStudy(StudySource.Deck(deck.id),"test.social")
        repo.setDeckMode(deck.id,EvaluationMode.VERIFIED)
        repo.installDeck("Words","source",EvaluationMode.VERIFIED,items.map { it.copy(reference="Alterada") },"DEMO")
        val frozen=StudyCodec.readItems(a.itemsJson!!)
        assertEquals(ExerciseKind.FLASHCARD,frozen.first().kind)
        assertEquals(items.first { "deck:${deck.id}:${it.id}" == frozen.first().id }.reference,frozen.first().reference)
        frozen.take(4).forEach { repo.submitAnswer(a.id,it.id,StudyAnswer.SelfRating(true)) }
        (1..8).map { async { repo.submitAnswer(a.id,frozen.last().id,StudyAnswer.SelfRating(true)) } }.awaitAll()
        assertEquals(30_000L,repo.snapshot.value!!.current.remainingMs)
        assertEquals(1,repo.snapshot.value!!.current.rewardCount)
        assertEquals(5,repo.snapshot.value!!.progress.sumOf { it.declaredSeen })
        assertEquals("test.social",repo.claimReturn(a.id).packageName)
        assertNull(repo.claimReturn(a.id).packageName)
        assertEquals(1,repo.snapshot.value!!.decks.size)
    }
    @Test fun `small decks and unverified cards cannot mint a five card reward`() = runBlocking {
        val items=listOf(StudyItem("tiny",ExerciseKind.TEXT,"Picture","",explanation="Imagem"))
        val deck=repo.installDeck("Tiny","tiny",EvaluationMode.SELF,items,"DEMO")
        repo.consume(60_000,"test.social",true)
        val a=repo.startStudy(StudySource.Deck(deck.id));finish(a)
        assertFalse(a.rewardEligible)
        assertEquals(0L,repo.snapshot.value!!.current.remainingMs)
        repo.setDeckMode(deck.id,EvaluationMode.VERIFIED)
        assertTrue(runCatching { repo.startStudy(StudySource.Deck(deck.id)) }.isFailure)
    }
    @Test fun `failure does not advance lesson and review keeps content already introduced`() = runBlocking {
        val lesson=repo.course!!.lessons("A1").first()
        val a=repo.startStudy(StudySource.Lesson(lesson.id))
        StudyCodec.readItems(a.itemsJson!!).forEach { repo.submitAnswer(a.id,it.id,StudyAnswer.Choice((it.correctIndex+1)%4)) }
        assertTrue(repo.snapshot.value!!.completions.isEmpty())
        val review=repo.startStudy(StudySource.Review)
        assertTrue(review.questionIds.all { it in lesson.items.map { q -> q.id } })
    }
    @Test fun `checkpoint requires four lessons and unlocks only the next unit in its level`() = runBlocking {
        val lessons=repo.course!!.lessons("A1")
        for(i in 0..3) {
            assertTrue(runCatching {repo.startStudy(StudySource.Lesson(lessons[4].id))}.isFailure)
            finish(repo.startStudy(StudySource.Lesson(lessons[i].id)))
        }
        assertTrue(runCatching {repo.startStudy(StudySource.Lesson(lessons[5].id))}.isFailure)
        finish(repo.startStudy(StudySource.Lesson(lessons[4].id)))
        assertNotNull(repo.startStudy(StudySource.Lesson(lessons[5].id)))
        assertTrue(repo.snapshot.value!!.completions.none {it.lessonId.startsWith("a2")})
        assertNotNull(repo.startStudy(StudySource.Lesson(repo.course!!.lessons("A2").first().id)))
    }
    @Test fun `reimport preserves card progress aliases and profiles do not mix decks`() = runBlocking {
        val item=StudyItem("anki:stable",ExerciseKind.TEXT,"Hello","Olá",listOf("Olá"),explanation="Imported")
        val deck=repo.installDeck("Words","source",EvaluationMode.VERIFIED,listOf(item),"DEMO")
        repo.setCardAnswers(deck.id,item.id,listOf("Olá","Oi"))
        val a=repo.startStudy(StudySource.Deck(deck.id))
        repo.submitAnswer(a.id,a.questionIds.first(),StudyAnswer.Text("Oi"))
        repo.installDeck("Words","source",EvaluationMode.VERIFIED,listOf(item),"DEMO")
        assertEquals(1,repo.snapshot.value!!.progress.single().correct)
        assertTrue(StudyCodec.readItems(repo.deckCards(deck.id).single().itemJson).single().accepted.contains("Oi"))
        assertEquals(1,repo.snapshot.value!!.decks.size)
        repo.switchProfile(Profile.NORMAL)
        assertTrue(repo.snapshot.value!!.decks.isEmpty());assertTrue(repo.snapshot.value!!.progress.isEmpty())
        assertTrue(runCatching {repo.startStudy(StudySource.Deck(deck.id))}.isFailure)
    }
    @Test fun `course and decks share six bonuses and focus prevents automatic return`() = runBlocking {
        val items=(1..5).map {StudyItem("card:$it",ExerciseKind.TEXT,"word","answer",listOf("answer"),explanation="")}
        val deck=repo.installDeck("Words","words",EvaluationMode.SELF,items,"DEMO")
        for(i in 0..6) {
            repo.consume(repo.snapshot.value!!.current.remainingMs,"test.social",true)
            val source=if(i%2==0) StudySource.Deck(deck.id) else StudySource.Lesson(repo.course!!.lessons("A1").first().id)
            val a=repo.startStudy(source,"test.social");finish(a)
            assertEquals(minOf(i+1,6),repo.snapshot.value!!.current.rewardCount)
        }
        assertEquals(0L,repo.snapshot.value!!.current.remainingMs)
        assertFalse(repo.snapshot.value!!.attempts.first().rewardEligible)
        repo.resetDemo();repo.setActive(true);repo.consume(60000,"test.social",true)
        val now=java.time.LocalTime.now();val minute=now.hour*60+now.minute
        repo.setFocus(FocusWindow(true,minute,(minute+60)%1440))
        val a=repo.startStudy(StudySource.Deck(deck.id),"test.social");finish(a)
        assertEquals(30000L,repo.snapshot.value!!.current.remainingMs)
        val result=repo.claimReturn(a.id);assertNull(result.packageName);assertTrue(result.message!!.contains("foco"))
    }
    @Test fun `technical or incompatible answers cannot mutate progress and duplicate final callbacks are harmless`() = runBlocking {
        val lesson=repo.course!!.lessons("A2").first()
        val a=repo.startStudy(StudySource.Lesson(lesson.id))
        assertTrue(runCatching {repo.submitAnswer(a.id,a.questionIds.first(),StudyAnswer.SelfRating(true))}.isFailure)
        assertTrue(repo.snapshot.value!!.progress.isEmpty())
        val items=StudyCodec.readItems(a.itemsJson!!)
        items.take(4).forEach {repo.submitAnswer(a.id,it.id,answer(it))}
        val speak=items.last();assertEquals(ExerciseKind.SPEAK,speak.kind)
        assertTrue(runCatching {repo.submitAnswer(a.id,speak.id,StudyAnswer.Spoken(speak.reference,false))}.isFailure)
        assertEquals(4,repo.snapshot.value!!.progress.sumOf {it.seen})
        repo.submitAnswer(a.id,speak.id,StudyAnswer.Spoken("incorrect phrase"))
        repo.submitAnswer(a.id,speak.id,StudyAnswer.Spoken(speak.reference))
        assertEquals(5,repo.snapshot.value!!.progress.sumOf {it.seen});assertEquals(4,repo.snapshot.value!!.attempts.first().correct)
    }

}
