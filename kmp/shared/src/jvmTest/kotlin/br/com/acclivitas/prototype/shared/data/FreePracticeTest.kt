package br.com.acclivitas.prototype.shared.data

import java.nio.file.Files
import java.nio.file.Path
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.*

class FreePracticeTest {
    @Test fun composingTextRemainsADraftWhenRestored() {
        val pending = FreeJournal().update("ja") { it.copy(draft = "わ", composing = true, presentedAt = 8) }
        val restored = Json.decodeFromString<FreeJournal>(Json.encodeToString(FreeJournal.serializer(), pending))
        assertFails { restored.submit("ja", 10) }
        assertFails { restored.update("ja") { it.copy(composing = false) }.submit("ja", 7) }
        val confirmed = restored.update("ja") { it.copy(composing = false) }.submit("ja", 11)
        assertEquals("わ", confirmed.attempts["ja"]?.initial)
    }

    @Test fun olderChoiceDraftFollowsItsStableOptionId() = runTest {
        val catalog = PackagedCompetencyCandidateCatalog {
            Files.readString(Path.of("src/commonMain/composeResources/files/competency-candidates", it))
        }
        val unit = assertNotNull(catalog.unit("en"))
        val id = "EN01-G"
        val task = assertNotNull(unit.prompt(id))
        val previous = FreeJournal(position = unit.sequence.indexOf(id)).update(id) {
            it.copy(draft = "Texto antigo desta opção", presentedAt = 2)
        }
        val aliases = mapOf(id to mapOf("Texto antigo desta opção" to task.optionIds.first()))
        assertEquals(task.options.first(), previous.migrated(unit, 5, aliases).attempts[id]?.draft)
        val submitted = previous.submit(id, 3)
        assertEquals("Texto antigo desta opção", submitted.migrated(unit, 5, aliases).attempts[id]?.initial)
    }

    @Test fun allSevenCoursesResumeAcrossChoicesAndKeepTheInitial() = runTest {
        val catalog = PackagedCompetencyCandidateCatalog {
            Files.readString(Path.of("src/commonMain/composeResources/files/competency-candidates", it))
        }
        for (code in listOf("en", "es", "fr", "it", "de", "ja", "ko")) {
            val unit = assertNotNull(catalog.unit(code))
            var journal = FreeJournal()
            for (step in unit.sequence + unit.synthesis.id) {
                unit.alternatives.firstOrNull { step in it.taskIds }?.let { group ->
                    journal = journal.choose(unit, group.taskIds.first { it != step })
                }
                val id = assertNotNull(journal.current(unit))
                if (unit.teaching(id) == null) {
                    assertFails { journal.advance(unit, id) }
                    journal = journal.update(id) { it.copy(presentedAt = 1, draft = "Teste", assistedBefore = true) }
                    journal = Json.decodeFromString<FreeJournal>(Json.encodeToString(FreeJournal.serializer(), journal))
                    journal = journal.submit(id, 2)
                    assertFails { journal.submit(id, 3) }
                    assertEquals("Teste", journal.attempts[id]?.initial)
                }
                journal = journal.advance(unit, id)
            }
            assertNull(journal.current(unit))
            val synthesis = journal.attempts.getValue(unit.synthesis.id)
            val partial = journal.copy(attempts = journal.attempts + (unit.synthesis.id to synthesis.copy(initial = null, answeredAt = null)))
            assertFalse(partial.canReview(unit, 10 * 86_400_000L))
            assertEquals(unit.synthesis.id, partial.resume(unit, 10 * 86_400_000L).current(unit))
            val due = 2 + 7 * 86_400_000L
            val open = journal.copy(extra = unit.reviewIds.first(), intermediateStudy = "Não", reviewOpenedAt = due)
            assertNull(open.resume(unit, due - 1).current(unit))
            assertEquals(open.extra, open.resume(unit, due).current(unit))
            assertFalse(journal.canReview(unit, 1))
            assertFalse(journal.canReview(unit, 2 + 7 * 86_400_000L - 1))
            assertTrue(journal.canReview(unit, 2 + 7 * 86_400_000L))
            for (id in unit.reviewIds + unit.optionalReviewIds + unit.optionalPracticeIds) {
                journal = journal.copy(extra = id).update(id) { it.copy(presentedAt = 4, draft = "Exemplo") }
                journal = journal.submit(id, 5).advance(unit, id)
                assertNull(journal.current(unit))
            }
            assertFalse(journal.summary(unit).contains("Exemplo"))
            assertTrue(unit.reviewIds.all { unit.prompt(it)?.review?.observedIntervalRequired == true })
        }
    }
}
