package br.com.pausa.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.pausa.core.Profile
import br.com.pausa.core.FocusWindow
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class StudyRepositoryTest {
    private lateinit var db: PausaDatabase
    private lateinit var repo: StudyRepository
    private lateinit var bank: QuestionBank
    private var day = "2026-11-03"

    @Before fun setup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PausaDatabase::class.java).build()
        bank = QuestionBank.load(context)
        repo = StudyRepository(db, bank, { day }, { LocalDateTime.parse("${day}T09:30").atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }, { LocalDateTime.parse("${day}T09:30") })
        repo.initialize()
        repo.acceptDisclosure()
        repo.setSelectedPackages(setOf("test.social", "test.other"))
        repo.setActive(true)
    }

    @After fun close() { db.close() }

    @Test fun `unlock does not resume an ineligible practice attempt`() = runBlocking {
        val practice = repo.startQuiz()
        repo.consume(60_000, "test.social", true)
        val unlock = repo.startQuiz()
        assertNotEquals(practice.id, unlock.id)
        assertTrue(unlock.rewardEligible)
    }

    private suspend fun complete(origin: String? = "test.social", correct: Int = 5): AttemptEntity {
        val a = repo.startQuiz(origin)
        bank.resolve(a.questionIds).forEachIndexed { i, q -> repo.answer(a.id, q.id, if (i < correct) q.answerIndex else (q.answerIndex + 1) % 4) }
        return db.dao().attempt(a.id)!!
    }

    @Test fun `return uses exact origin only once and progress updates once`() = runBlocking {
        repo.consume(60_000, "test.social", true)
        val a = complete("test.other")
        assertEquals("test.other", repo.claimReturn(a.id).packageName)
        assertNull(repo.claimReturn(a.id).packageName)
        val q = bank.resolve(a.questionIds).last()
        repo.answer(a.id, q.id, q.answerIndex)
        assertEquals(5, repo.snapshot.value!!.progress.sumOf { it.seen })
        assertTrue(repo.snapshot.value!!.progress.all { it.due == "2026-11-04" })
    }

    @Test fun `practice failure paused and invalid origins do not return`() = runBlocking {
        assertNull(repo.claimReturn(complete(null).id).packageName)
        val invalid = runCatching { repo.startQuiz("not-selected.app") }.exceptionOrNull()
        assertTrue(invalid is IllegalArgumentException)
        repo.consume(60_000, "test.social", true)
        assertNull(repo.claimReturn(complete(correct = 3).id).packageName)
        val a = complete()
        repo.setActive(false)
        assertNull(repo.claimReturn(a.id).packageName)
    }

    @Test fun `positive balance and focus override return without spending quota`() = runBlocking {
        repo.consume(60_000, "test.social", true)
        repo.setFocus(FocusWindow(true, 9 * 60, 10 * 60))
        val a = complete()
        assertEquals(30_000L, repo.snapshot.value!!.current.remainingMs)
        repo.consume(15_000, "test.social", true)
        assertEquals(30_000L, repo.snapshot.value!!.current.remainingMs)
        val result = repo.claimReturn(a.id)
        assertNull(result.packageName)
        assertTrue(result.message!!.contains("foco", ignoreCase = true))
    }

    @Test fun `free practice cannot become an automatic return even with a supplied target`() = runBlocking {
        val a = complete()
        assertEquals(0L, a.grantedMs)
        assertNull(repo.claimReturn(a.id).packageName)
    }

    @Test fun `expired attempt and changed selection cannot return`() = runBlocking {
        repo.switchProfile(Profile.NORMAL)
        repo.setSelectedPackages(setOf("test.social"))
        repo.setActive(true)
        repo.consume(1_800_000, "test.social", true)
        val old = complete()
        day = "2026-11-04"
        assertNull(repo.claimReturn(old.id).packageName)
        repo.consume(1_800_000, "test.social", true)
        val current = complete()
        repo.setSelectedPackages(setOf("test.other"))
        repo.setActive(true)
        assertNull(repo.claimReturn(current.id).packageName)
    }

    @Test fun `same day avoids last five while tomorrow selects due reviews`() = runBlocking {
        val first = complete(null)
        val next = repo.startQuiz()
        assertTrue(next.questionIds.none { it in first.questionIds })
        bank.resolve(next.questionIds).forEach { repo.answer(next.id, it.id, it.answerIndex) }
        day = "2026-11-04"
        val reviewed = repo.startQuiz()
        assertEquals(3, reviewed.questionIds.count { it in first.questionIds + next.questionIds })
    }

    @Test fun `bonus cap and uncompleted attempt cannot return`() = runBlocking {
        repeat(6) {
            repo.consume(60_000, "test.social", true)
            complete()
        }
        repo.consume(60_000, "test.social", true)
        val pending = repo.startQuiz("test.social")
        assertNull(repo.claimReturn(pending.id).packageName)
        bank.resolve(pending.questionIds).forEach { repo.answer(pending.id, it.id, it.answerIndex) }
        assertNull(repo.claimReturn(pending.id).packageName)
        assertEquals(0L, repo.snapshot.value!!.current.remainingMs)
        assertEquals(6, repo.snapshot.value!!.current.rewardCount)
    }

    @Test fun `focus and question progress are isolated by profile and survive recovery`() = runBlocking {
        repo.setFocus(FocusWindow(true, 1320, 420))
        complete(null)
        repo.switchProfile(Profile.NORMAL)
        assertFalse(repo.snapshot.value!!.focus.enabled)
        assertTrue(repo.snapshot.value!!.progress.isEmpty())
        val recovered = StudyRepository(db, bank, { day })
        recovered.initialize()
        recovered.switchProfile(Profile.DEMO)
        assertEquals(1320, recovered.snapshot.value!!.focus.startMinute)
        assertTrue(recovered.snapshot.value!!.focus.enabled)
        assertEquals(5, recovered.snapshot.value!!.progress.sumOf { it.seen })
    }

    @Test fun `bank has sixty valid questions and six topics`() {
        assertEquals(60, bank.questions.size)
        assertEquals(6, bank.questions.map { it.topic }.distinct().size)
    }

    @Test fun `repeated concurrent final answer cannot award twice`() = runBlocking {
        repo.consume(60_000, "test.social", true)
        val attempt = repo.startQuiz()
        val questions = bank.resolve(attempt.questionIds)
        questions.take(4).forEach { repo.answer(attempt.id, it.id, it.answerIndex) }
        val last = questions.last()
        (1..8).map { async { repo.answer(attempt.id, last.id, last.answerIndex) } }.awaitAll()
        val budget = repo.snapshot.value!!.current.budget()
        assertEquals(30_000L, budget.remainingMs)
        assertEquals(1, budget.rewardCount)
        assertEquals(30_000L, db.dao().attempt(attempt.id)!!.grantedMs)
    }

    @Test fun `failed attempt earns nothing and can be followed by a new quiz`() = runBlocking {
        repo.consume(60_000, "test.social", true)
        val attempt = repo.startQuiz()
        bank.resolve(attempt.questionIds).forEachIndexed { index, q ->
            repo.answer(attempt.id, q.id, if (index < 3) q.answerIndex else (q.answerIndex + 1) % 4)
        }
        assertEquals(0L, repo.snapshot.value!!.current.remainingMs)
        assertEquals(3, db.dao().attempt(attempt.id)!!.correct)
        assertNotEquals(attempt.id, repo.startQuiz().id)
    }

    @Test fun `configuration and budget persist but control pauses on process recovery`() = runBlocking {
        repo.consume(20_000, "test.social", true)
        val recovered = StudyRepository(db, bank, { "2026-11-03" }, { 1_001L })
        recovered.initialize()
        val state = recovered.snapshot.value!!
        assertEquals(40_000L, state.current.remainingMs)
        assertEquals(setOf("test.social", "test.other"), state.current.selectedPackages.toSet())
        assertFalse(state.current.active)
    }

    @Test fun `demo reset does not alter normal progress and invalidates old attempts`() = runBlocking {
        val old = repo.startQuiz()
        repo.switchProfile(Profile.NORMAL)
        repo.setSelectedPackages(setOf("test.social"))
        repo.setActive(true)
        repo.consume(20_000, "test.social", true)
        repo.switchProfile(Profile.DEMO)
        repo.resetDemo()
        assertEquals(60_000L, repo.snapshot.value!!.current.remainingMs)
        assertNull(db.dao().attempt(old.id))
        repo.switchProfile(Profile.NORMAL)
        assertEquals(1_780_000L, repo.snapshot.value!!.current.remainingMs)
    }

    @Test fun `paused or unselected use does not consume budget`() = runBlocking {
        repo.consume(10_000, "test.unselected", true)
        repo.consume(10_000, "test.social", false)
        repo.setActive(false)
        repo.consume(10_000, "test.social", true)
        assertEquals(60_000L, repo.snapshot.value!!.current.remainingMs)
    }

    @Test fun `early practice teaches without minting time`() = runBlocking {
        val attempt = repo.startQuiz()
        bank.resolve(attempt.questionIds).forEach { repo.answer(attempt.id, it.id, it.answerIndex) }
        assertEquals(60_000L, repo.snapshot.value!!.current.remainingMs)
        assertEquals(0L, db.dao().attempt(attempt.id)!!.grantedMs)
    }

    @Test fun `exhausted normal quota renews on monitor refresh and old lesson cannot earn time`() = runBlocking {
        repo.switchProfile(Profile.NORMAL)
        repo.setSelectedPackages(setOf("test.social"))
        repo.setActive(true)
        repo.consume(1_800_000, "test.social", true)
        val old = repo.startQuiz()
        val questions = bank.resolve(old.questionIds)
        questions.take(4).forEach { repo.answer(old.id, it.id, it.answerIndex) }
        day = "2026-11-04"
        repo.refresh()
        val current = repo.snapshot.value!!.current
        assertEquals(1_800_000L, current.remainingMs)
        assertEquals(0, current.rewardCount)
        assertTrue(current.active)
        assertNotEquals(old.generation, current.generation)
        val failure = runCatching { repo.answer(old.id, questions.last().id, questions.last().answerIndex) }.exceptionOrNull()
        assertTrue(failure is IllegalStateException)
        assertEquals(1_800_000L, repo.snapshot.value!!.current.remainingMs)
    }
}
