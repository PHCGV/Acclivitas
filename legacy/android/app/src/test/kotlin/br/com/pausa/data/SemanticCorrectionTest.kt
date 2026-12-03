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
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class SemanticCorrectionTest {
    @Test fun strictOutputRejectsDuplicateAndTrailingContent() {
        val valid = """{"parecer":"equivalente","explicacao_pt":"Mantém o nome."}"""
        assertEquals("equivalente", parseSemanticDecision(valid, "fixture")?.verdict)
        assertNull(parseSemanticDecision(valid + " extra", "fixture"))
        assertNull(parseSemanticDecision("""{"parecer":"diferente","parecer":"equivalente","explicacao_pt":"Teste"}""", "fixture"))
        assertNull(parseSemanticDecision("""{"parecer":"equivalente","explicacao_pt":123}""", "fixture"))
    }

    @Test fun semanticFourthAnswerRewardsOnce() = checkReward(experimental = false)

    @Test fun technicalPreviewCannotAwardPointsOrBonus() = checkReward(experimental = true)

    @Test fun introductoryGreetingPreservesTheRequiredName() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val course = CourseBank.load(context, QuestionBank.load(context))
        val item = course.lessons("A1", "en", StudyCourse.ENGLISH.id).first().items
            .single { it.semanticCorrection }
        val goal = requireNotNull(item.objective)
        assertFalse(StudyRules.correct(item, StudyAnswer.Text("Hi, my name is Sam")))
        assertTrue(optionalGreetingVariant(item, "Hi, my name is Sam", goal))
        assertTrue(optionalGreetingVariant(item, "Hello, I am Sam.", goal))
        val another = item.copy(reference = "My name is Alex.", accepted = listOf("My name is Alex."))
        assertTrue(optionalGreetingVariant(another, "Hello! My name is Alex.", goal))
        assertFalse(optionalGreetingVariant(item, "Hi, my name is Alex", goal))
        assertFalse(optionalGreetingVariant(item, "Hi, my name is not Sam", goal))
        assertFalse(optionalGreetingVariant(item, "Hi, my name is Sam, not Alex", goal))
        assertFalse(optionalGreetingVariant(item, "Hi", goal))
        assertFalse(optionalGreetingVariant(item, "Hi, my name is Sam", "$goal Usar registro formal."))
    }

    private fun checkReward(experimental: Boolean) = runBlocking<Unit> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bank = QuestionBank.load(context)
        val course = CourseBank.load(context, bank)
        val lesson = course.lessons("A1", "en", StudyCourse.ENGLISH.id).first()
        var calls = 0
        val db = Room.inMemoryDatabaseBuilder(context, PausaDatabase::class.java).build()
        try {
            val repo = StudyRepository(db, bank, course = course, semanticCorrection = SemanticCorrection { _, _ ->
                calls++
                SemanticDecision("equivalente", "A frase preserva o nome.", "fixture", experimental = experimental)
            })
            repo.initialize()
            repo.setEnglishCourse(StudyCourse.ENGLISH.id)
            val attempt = repo.startStudy(StudySource.Lesson(lesson.id))
            val items = StudyCodec.readItems(requireNotNull(attempt.itemsJson))
            val wrong = items.first { !it.semanticCorrection }
            val semantic = items.single { it.semanticCorrection }
            fun response(item: StudyItem): StudyAnswer = when {
                item == semantic -> StudyAnswer.Text("People call me Sam.")
                item.kind in setOf(ExerciseKind.CHOICE, ExerciseKind.LISTEN) ->
                    StudyAnswer.Choice(if (item == wrong) (item.correctIndex+1)%item.options.size else item.correctIndex)
                item == wrong -> StudyAnswer.Text("Resposta incorreta.")
                else -> StudyAnswer.Text(item.accepted.first())
            }
            val completed = items.map { repo.submitAnswer(attempt.id, it.id, response(it)) }.last()
            assertEquals(if (experimental) 3 else 4, completed.correct)
            assertEquals(!experimental, completed.grantedMs > 0)
            assertEquals(1, calls)
            repo.submitAnswer(attempt.id, semantic.id, response(semantic))
            assertEquals(if (experimental) 0 else 1, repo.snapshot.value!!.current.rewardCount)
            assertEquals(1, calls)
        } finally { db.close() }
    }
}
