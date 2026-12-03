package br.com.pausa.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.pausa.core.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CourseBankTest {
    @Test fun `informal greeting is explicitly accepted and explained in the course`() {
        val c=ApplicationProvider.getApplicationContext<Context>()
        val course=CourseBank.load(c,QuestionBank.load(c))
        val item=course.items.single {it.id=="course:a1-01:14"}
        assertTrue(StudyRules.correct(item,StudyAnswer.Spoken("I'm fine thank you")))
        assertTrue(StudyRules.correct(item,StudyAnswer.Spoken("I'm fine thanks")))
        assertTrue(item.explanation.contains("informal"))
    }
    @Test fun `course has twenty four units 480 exercises original sixty and five item checkpoints`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bank = QuestionBank.load(context)
        val course = CourseBank.load(context, bank)
        assertEquals(24, course.units.count {it.id.startsWith("a")})
        assertEquals(480, course.units.filter {it.id.startsWith("a")}.sumOf {it.items.size})
        assertEquals(480, course.units.filter {it.id.startsWith("a")}.flatMap {it.items}.map { it.id }.distinct().size)
        assertTrue(course.items.map { it.id }.containsAll(bank.questions.map { it.id }))
        listOf("A1", "A2").forEach { level ->
            assertEquals(12, course.units.count { it.level == level && it.id.startsWith("a") })
            assertEquals(60, course.lessons(level).size)
            assertTrue(course.lessons(level).all { it.items.size == 5 && it.items.map { q -> q.id }.distinct().size == 5 })
        }
        assertTrue(course.items.any { it.kind == ExerciseKind.SPEAK })
        assertTrue(course.items.any { it.kind == ExerciseKind.LISTEN })
        course.items.filter { it.kind in setOf(ExerciseKind.CHOICE, ExerciseKind.LISTEN) }.forEach {
            assertEquals(4, it.options.distinct().size)
            assertTrue(it.correctIndex in it.options.indices)
        }
    }
}
