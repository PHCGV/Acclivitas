package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.pausa.core.EvaluationMode
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyItem
import br.com.pausa.core.StudySource
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class StudyRepositoryVoiceModeTest {
    @Test fun writtenAlternativeIsPersistedWithoutAnswerOrBonusAndOnlyForCurrentItem() = runTest {
        val temporary = Files.createTempDirectory("kmp-voice-mode-")
        val db = createAcclivitasDatabaseBuilder(temporary.resolve("study.db").toString()).build()
        try {
            val source = StudySource.Lesson("voice:0")
            val entry = StudyCatalogEntry(source, "french-cefr-1", "v1", "fr", "Voix", EvaluationMode.VERIFIED,
                (0..4).map { StudyItem("voice-$it", ExerciseKind.SPEAK, "Repita: Bonjour.", "Bonjour.",
                    accepted = listOf("Bonjour."), explanation = "Cumprimento.", courseId = "french-cefr-1") })
            val catalog = object : StudyCatalog { override fun findEntry(source: StudySource) = entry.takeIf { it.source == source } }
            val repo = RoomStudyRepository(db, catalog)
            val initial = repo.initialize()
            val session = repo.startStudy(StartStudy(source))
            assertFailsWith<IllegalStateException> { repo.useWrittenAlternative(session.id, "voice-1") }
            val changed = repo.useWrittenAlternative(session.id, "voice-0")
            assertEquals(ExerciseKind.TEXT, changed.items[0].kind)
            assertEquals(ExerciseKind.SPEAK, changed.items[0].originalKind)
            assertEquals(0, changed.answers.size)
            assertEquals(initial.budget, repo.refresh().budget)
            val reread = RoomStudyRepository(db, catalog).initialize().activeSession!!
            assertEquals(changed.items, reread.items)
        } finally { db.close(); temporary.toFile().deleteRecursively() }
    }
}
