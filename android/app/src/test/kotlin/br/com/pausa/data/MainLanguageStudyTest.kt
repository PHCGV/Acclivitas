package br.com.pausa.data

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.pausa.AppLanguagePreferences
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.MainLanguage
import br.com.pausa.core.StudyCourse
import br.com.pausa.core.StudyRules
import br.com.pausa.core.StudySource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class MainLanguageStudyTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun choiceSurvivesReopeningPreferencesAndCanFollowSystemAgain() {
        val preferences = AppLanguagePreferences(context)
        preferences.select("en")
        assertEquals("en", AppLanguagePreferences(context).selection.value)
        preferences.select(null)
        assertNull(AppLanguagePreferences(context).selection.value)
    }

    @Test fun pairedCoursesKeepTheirOwnLevelAndSpanishRemainsSelected() = runBlocking {
        val bank = QuestionBank.load(context)
        val course = CourseBank.load(context, bank)
        val database = Room.inMemoryDatabaseBuilder(context, PausaDatabase::class.java).build()
        try {
            val repository = StudyRepository(database, bank, course = course)
            repository.initialize()
            repository.setCourseLevel("B1")
            repository.setMainLanguage(MainLanguage.ENGLISH)
            assertEquals(StudyCourse.PORTUGUESE.id, repository.snapshot.value!!.courseId)
            assertEquals("A1", repository.snapshot.value!!.courseState.level)

            val lesson = course.lessons("A1", "pt").first()
            val attempt = repository.startStudy(StudySource.Lesson(lesson.id), allowSpeaking = false)
            assertEquals("pt", attempt.language)
            val items = StudyCodec.readItems(requireNotNull(attempt.itemsJson))
            assertTrue(items.all { it.locale == "pt-BR" && it.instructionLanguage == "en" })
            assertTrue(items.none { it.kind == ExerciseKind.SPEAK })
            assertTrue(items.any { it.prompt.startsWith("Complete the sentence without a microphone") })
            repository.setCourseLevel("A2")

            repository.setMainLanguage(MainLanguage.PORTUGUESE)
            assertEquals("B1", repository.snapshot.value!!.courseState.level)
            assertEquals(attempt.itemsJson, database.dao().attempt(attempt.id)?.itemsJson)
            repository.setMainLanguage(MainLanguage.ENGLISH)
            assertEquals("A2", repository.snapshot.value!!.courseState.level)

            repository.setCourseLanguage("es")
            val spanish = course.localized(MainLanguage.ENGLISH).lessons("A1", "es").first()
            assertEquals("Read the situation in Spanish.", spanish.items.first().prompt.lineSequence().first())
            val spanishAttempt = repository.startStudy(StudySource.Lesson(spanish.id))
            repository.setMainLanguage(MainLanguage.PORTUGUESE)
            assertEquals("es", repository.snapshot.value!!.language)
            assertEquals(spanishAttempt.itemsJson, database.dao().attempt(spanishAttempt.id)?.itemsJson)
        } finally {
            database.close()
        }
    }

    @Test fun portugueseCurriculumAndSpanishTranslationPreserveExerciseContracts() {
        val course = CourseBank.load(context, QuestionBank.load(context))
        val portuguese = course.units.filter { it.courseId == StudyCourse.PORTUGUESE.id }
        assertEquals(mapOf("A1" to 12, "A2" to 12, "B1" to 24, "B2" to 24), portuguese.groupingBy { it.level }.eachCount())
        assertEquals(1800, portuguese.sumOf { it.items.size })
        assertEquals(72, course.applications.count { it.courseId == StudyCourse.PORTUGUESE.id })
        for (unit in portuguese) {
            assertEquals(25, unit.items.size)
            assertTrue(unit.items.take(20).none { prior -> unit.items.drop(20).any { it.reference == prior.reference } })
            val reading = StudyRules.withoutListening(unit.items.first { it.kind == ExerciseKind.LISTEN })
            assertEquals(ExerciseKind.CHOICE, reading.kind)
            assertTrue(reading.prompt.startsWith("Read this sentence"))
        }

        val spanish = course.units.filter { it.courseId == StudyCourse.SPANISH.id }
        val english = course.localized(MainLanguage.ENGLISH).units.filter { it.courseId == StudyCourse.SPANISH.id }
        assertEquals(spanish.map { it.id }, english.map { it.id })
        assertEquals(1800, english.sumOf { it.items.size })
        for ((original, localized) in spanish.flatMap { it.items }.zip(english.flatMap { it.items })) {
            assertEquals(original.id, localized.id)
            assertEquals(original.speakText, localized.speakText)
            assertEquals(original.correctIndex, localized.correctIndex)
            assertEquals(original.locale, localized.locale)
            assertEquals("en", localized.instructionLanguage)
        }
    }
}
