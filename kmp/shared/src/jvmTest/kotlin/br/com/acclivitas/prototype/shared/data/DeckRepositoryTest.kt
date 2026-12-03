package br.com.acclivitas.prototype.shared.data

import androidx.room.useWriterConnection

import br.com.acclivitas.prototype.shared.data.db.createAcclivitasDatabaseBuilder
import br.com.acclivitas.prototype.shared.decks.DeckPublication
import br.com.acclivitas.prototype.shared.decks.RoomDeckRepository
import br.com.pausa.core.*
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.*

class DeckRepositoryTest {
    private fun publication(mode: EvaluationMode, count: Int = 5) = DeckPublication(
        profile = Profile.DEMO, name = "Meu baralho", sourceKey = "a".repeat(64), version = mode.name,
        mode = mode, items = (1..count).map { StudyItem("anki-card-$it",
            if (mode == EvaluationMode.SELF) ExerciseKind.FLASHCARD else ExerciseKind.TEXT,
            "Pergunta $it", "Resposta $it", accepted = listOf("Resposta $it"), explanation = "Card importado.") })

    @Test fun publishAndReimportAreAtomicProfileScopedAndPreserveSessionSnapshots() = runTest {
        val folder = Files.createTempDirectory("kmp-deck-")
        val db = createAcclivitasDatabaseBuilder(folder.resolve("decks.db").toString()).build()
        try {
            val repo = RoomStudyRepository(db)
            repo.initialize()
            val decks = RoomDeckRepository(db)
            val original = publication(EvaluationMode.VERIFIED)
            val deck = decks.publish(original)
            assertEquals(1, decks.refresh().size)
            val frozen = decks.studyEntry(deck.id)!!
            assertEquals(5, frozen.items.size)
            assertEquals(Profile.DEMO, frozen.profile)
            val changed = original.copy(version = "v2", items = original.items.map { it.copy(reference = "Nova resposta", accepted = listOf("Nova resposta")) })
            assertEquals(deck.id, decks.publish(changed).id)
            assertEquals(1, decks.refresh().size)
            assertEquals("Resposta 1", frozen.items.first().reference)
            assertEquals("Nova resposta", decks.studyEntry(deck.id)!!.items.first().reference)
            db.useWriterConnection { connection ->
                connection.usePrepared("CREATE TRIGGER reject_test_card BEFORE INSERT ON local_deck_items WHEN NEW.itemId = 'reject' BEGIN SELECT RAISE(ABORT, 'test rejection'); END") { it.step() }
            }
            assertFailsWith<Exception> {
                decks.publish(changed.copy(version = "must-rollback", items = changed.items.dropLast(1) + changed.items.last().copy(id = "reject")))
            }
            assertEquals("v2", decks.studyEntry(deck.id)!!.courseVersion)
            assertEquals(5, decks.studyEntry(deck.id)!!.items.size)
            assertFailsWith<IllegalArgumentException> { decks.publish(changed.copy(items = changed.items + changed.items.first())) }
            assertEquals(5, decks.studyEntry(deck.id)!!.items.size)
            repo.changeProfile(Profile.NORMAL)
            assertTrue(decks.refresh().isEmpty())
            assertNull(decks.studyEntry(deck.id))
            assertFailsWith<IllegalStateException> { decks.publish(original) }
        } finally { db.close(); folder.toFile().deleteRecursively() }
    }

    @Test fun smallDeckIsNotPaddedAndSelfRatingIsNeverVerified() = runTest {
        val folder = Files.createTempDirectory("kmp-small-deck-")
        val db = createAcclivitasDatabaseBuilder(folder.resolve("decks.db").toString()).build()
        try {
            RoomStudyRepository(db).initialize()
            val decks = RoomDeckRepository(db)
            val info = decks.publish(publication(EvaluationMode.SELF, 3))
            val entry = decks.studyEntry(info.id)!!
            assertEquals(3, entry.items.size)
            assertEquals(EvaluationMode.SELF, entry.evaluationMode)
            assertTrue(entry.items.all { it.kind == ExerciseKind.FLASHCARD })
            assertFailsWith<IllegalArgumentException> {
                decks.publish(publication(EvaluationMode.VERIFIED).let { it.copy(items = it.items.map { item -> item.copy(accepted = emptyList()) }) })
            }
        } finally { db.close(); folder.toFile().deleteRecursively() }
    }
}
