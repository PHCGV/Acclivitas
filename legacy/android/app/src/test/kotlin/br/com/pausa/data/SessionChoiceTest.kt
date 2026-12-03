package br.com.pausa.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.pausa.core.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],application=android.app.Application::class)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class SessionChoiceTest {
    private lateinit var db:PausaDatabase
    private lateinit var repo:StudyRepository
    @Before fun setup()=runBlocking {
        val c=ApplicationProvider.getApplicationContext<Context>()
        db=Room.inMemoryDatabaseBuilder(c,PausaDatabase::class.java).build()
        val bank=QuestionBank.load(c);repo=StudyRepository(db,bank,course=CourseBank.load(c,bank));repo.initialize()
    }
    @After fun close(){db.close()}
    private suspend fun finish(a:AttemptEntity) {
        StudyCodec.readItems(a.itemsJson!!).forEach {item->repo.submitAnswer(a.id,item.id,
            if(item.kind in setOf(ExerciseKind.CHOICE,ExerciseKind.LISTEN)) StudyAnswer.Choice(item.correctIndex)
            else StudyAnswer.Text(item.accepted.first()))}
    }
    @Test fun `chosen study earns minutes with existing balance but never exceeds six bonuses`()=runBlocking {
        val source=StudySource.Lesson(repo.course!!.lessons("A1").first().id)
        repeat(7) {finish(repo.startStudy(source,countForBalance=true))}
        assertEquals(6,repo.snapshot.value!!.current.rewardCount)
        assertEquals(240000L,repo.snapshot.value!!.current.remainingMs)
    }
    @Test fun `study only records learning without a reward even at zero balance`()=runBlocking {
        repo.acceptDisclosure();repo.setSelectedPackages(setOf("test.social"));repo.setActive(true);repo.consume(60000,"test.social",true)
        val source=StudySource.Lesson(repo.course!!.lessons("A1").first().id)
        val a=repo.startStudy(source,countForBalance=false);finish(a)
        val saved=repo.snapshot.value!!.attempts.first()
        assertFalse(saved.rewardEligible);assertFalse(saved.countForBalance)
        assertEquals(0L,repo.snapshot.value!!.current.remainingMs);assertEquals(1,repo.snapshot.value!!.completions.size)
    }
    @Test fun `speech replacement changes pending item only and preserves progress and eligibility`()=runBlocking {
        val lessons=repo.course!!.lessons("A1")
        val first=repo.startStudy(StudySource.Lesson(lessons[0].id),countForBalance=false);finish(first)
        val second=repo.startStudy(StudySource.Lesson(lessons[1].id),countForBalance=false);finish(second)
        val a=repo.startStudy(StudySource.Lesson(lessons[2].id),countForBalance=true,allowSpeaking=false)
        assertFalse(StudyCodec.readItems(a.itemsJson!!).any {it.kind==ExerciseKind.SPEAK})
        assertEquals(5,a.questionIds.size);assertTrue(a.rewardEligible)
        assertEquals(2,repo.snapshot.value!!.completions.size)
    }
    @Test fun `appearance and sound survive mode changes and demo reset`()=runBlocking {
        repo.setExperience("DARK",false);repo.switchProfile(Profile.NORMAL);repo.switchProfile(Profile.DEMO);repo.resetDemo()
        assertEquals("DARK",repo.snapshot.value!!.settings.themeMode);assertFalse(repo.snapshot.value!!.settings.soundEffects)
    }
    @Test fun `legacy shortcut respects explicit choice and records why no bonus was given`()=runBlocking {
        val practice=repo.startQuiz(countForBalance=false)
        repo.bank.resolve(practice.questionIds).forEach {repo.answer(practice.id,it.id,it.answerIndex)}
        val saved=repo.snapshot.value!!.attempts.single()
        assertFalse(saved.countForBalance)
        assertTrue(saved.bonusReason.orEmpty().contains("escolheu só estudar"))
        val earning=repo.startQuiz(countForBalance=true)
        repo.bank.resolve(earning.questionIds).forEach {repo.answer(earning.id,it.id,it.answerIndex)}
        assertEquals(90000L,repo.snapshot.value!!.current.remainingMs)
        assertEquals(1,repo.snapshot.value!!.current.rewardCount)
    }
    @Test fun `unavailable microphone replaces current speech without a grade or extra credit`()=runBlocking {
        val lessons=repo.course!!.lessons("A2")
        val a=repo.startStudy(StudySource.Lesson(lessons.first().id),countForBalance=true,allowSpeaking=true)
        val items=StudyCodec.readItems(a.itemsJson!!)
        val speechIndex=items.indexOfFirst {it.kind==ExerciseKind.SPEAK}
        assertTrue(speechIndex>=0)
        items.take(speechIndex).forEach {item->repo.submitAnswer(a.id,item.id,
            if(item.kind in setOf(ExerciseKind.CHOICE,ExerciseKind.LISTEN)) StudyAnswer.Choice(item.correctIndex) else StudyAnswer.Text(item.accepted.first()))}
        val before=repo.snapshot.value!!
        val pending=items[speechIndex]
        repo.replaceSpeech(a.id,pending.id)
        val after=repo.snapshot.value!!
        val saved=after.attempts.first()
        assertEquals(a.id,saved.id);assertEquals(a.questionIds,saved.questionIds)
        assertEquals(before.attempts.first().answers,saved.answers)
        assertEquals(before.progress,after.progress)
        assertEquals(before.current.remainingMs,after.current.remainingMs)
        assertTrue(saved.rewardEligible)
        val replacement=StudyCodec.readItems(saved.itemsJson!!)[speechIndex]
        assertEquals(ExerciseKind.GAP,replacement.kind)
        assertTrue(replacement.prompt.contains("____"))
        assertFalse(replacement.accepted.contains(pending.reference))
        repo.replaceSpeech(a.id,pending.id)
        assertEquals(saved.itemsJson,repo.snapshot.value!!.attempts.first().itemsJson)
    }
}
