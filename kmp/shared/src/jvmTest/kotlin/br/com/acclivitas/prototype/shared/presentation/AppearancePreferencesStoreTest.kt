package br.com.acclivitas.prototype.shared.presentation

import br.com.acclivitas.prototype.shared.data.PrototypeSampleCatalog
import br.com.acclivitas.prototype.shared.data.RoomStudyRepository
import br.com.acclivitas.prototype.shared.data.StartStudy
import br.com.acclivitas.prototype.shared.data.StudyClock
import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.pausa.core.EvaluationMode
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudySource
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AppearancePreferencesStoreTest {

    private class FixedClock : StudyClock {
        override fun nowMillis(): Long = 1_795_773_600_000L
        override fun today(): LocalDate = LocalDate.parse("2026-11-28")
        override fun localNow(): LocalDateTime = LocalDateTime.parse("2026-11-28T10:00:00")
    }

    @Test
    fun `in memory store starts with system theme and 3d liva and emits updates`() {
        val store = InMemoryAppearancePreferencesStore()
        assertEquals(ThemePreference.SYSTEM, store.preferences.value.theme)
        assertEquals(LivaVariant.THREE_D, store.preferences.value.livaVariant)

        store.setTheme(ThemePreference.DARK)
        store.setLivaVariant(LivaVariant.TWO_D)
        assertEquals(ThemePreference.DARK, store.preferences.value.theme)
        assertEquals(LivaVariant.TWO_D, store.preferences.value.livaVariant)

        store.setTheme(ThemePreference.LIGHT)
        store.setLivaVariant(LivaVariant.THREE_D)
        assertEquals(ThemePreference.LIGHT, store.preferences.value.theme)
        assertEquals(LivaVariant.THREE_D, store.preferences.value.livaVariant)
    }

    @Test
    fun `persisted parsers safely map known values and fall back to defaults on unknown`() {
        assertEquals(ThemePreference.SYSTEM, ThemePreference.fromPersisted(null))
        assertEquals(ThemePreference.SYSTEM, ThemePreference.fromPersisted(""))
        assertEquals(ThemePreference.SYSTEM, ThemePreference.fromPersisted("unknown_theme"))
        assertEquals(ThemePreference.LIGHT, ThemePreference.fromPersisted("light"))
        assertEquals(ThemePreference.DARK, ThemePreference.fromPersisted("DARK"))

        assertEquals(LivaVariant.THREE_D, LivaVariant.fromPersisted(null))
        assertEquals(LivaVariant.THREE_D, LivaVariant.fromPersisted(""))
        assertEquals(LivaVariant.THREE_D, LivaVariant.fromPersisted("99d"))
        assertEquals(LivaVariant.TWO_D, LivaVariant.fromPersisted("2d"))
        assertEquals(LivaVariant.THREE_D, LivaVariant.fromPersisted("3D"))
    }

    @Test
    fun `sample catalog review entry reuses exact five versioned items and does not complete lesson`() = runTest {
        val lessonEntry = PrototypeSampleCatalog.findEntry(StudySource.Lesson(PrototypeSampleCatalog.DEFAULT_LESSON_ID))
        val reviewEntry = PrototypeSampleCatalog.findEntry(StudySource.Review)

        assertNotNull(lessonEntry)
        assertNotNull(reviewEntry)
        assertEquals(StudySource.Review, reviewEntry.source)
        assertEquals(EvaluationMode.VERIFIED, reviewEntry.evaluationMode)
        assertEquals(5, reviewEntry.items.size)
        assertEquals(lessonEntry.items.map { it.id }.toSet(), reviewEntry.items.map { it.id }.toSet())
        assertEquals(lessonEntry.courseVersion, reviewEntry.courseVersion)

        val tempDir = Files.createTempDirectory("acclivitas-review-entry-")
        val dbPath = tempDir.resolve("review.db").toAbsolutePath().toString()
        val db = createAcclivitasDatabaseBuilder(dbPath).build()
        try {
            val repo = RoomStudyRepository(db, PrototypeSampleCatalog, FixedClock())
            repo.initialize()
            val session = repo.startStudy(StartStudy(source = StudySource.Review, countForBalance = false))
            assertEquals("REVIEW", session.sourceKind)
            assertEquals(5, session.items.size)

            session.items.forEach { item ->
                val answer = when {
                    item.options.isNotEmpty() -> StudyAnswer.Choice(item.correctIndex)
                    else -> StudyAnswer.Text(item.accepted.first())
                }
                repo.submitAnswer(session.id, item.id, answer)
            }

            val snapshot = repo.state.value!!
            assertEquals(5, snapshot.activeSession?.score)
            assertEquals(0L, snapshot.activeSession?.grantedMs)
            assertEquals(60_000L, snapshot.budget.remainingMs)
            assertTrue(snapshot.completions.isEmpty())
            assertEquals(5, snapshot.progress.size)
        } finally {
            db.close()
            tempDir.toFile().deleteRecursively()
        }
    }
}
