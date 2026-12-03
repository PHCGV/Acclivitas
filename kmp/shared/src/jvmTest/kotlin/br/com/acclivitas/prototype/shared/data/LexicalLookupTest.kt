package br.com.acclivitas.prototype.shared.data

import br.com.pausa.core.*
import kotlinx.serialization.json.Json
import kotlin.test.*

class LexicalLookupTest {
    private fun item() = StudyItem("lexical", ExerciseKind.TEXT, "Leia.\nHello! Hello?", "hidden", explanation = "hidden",
        lexicalHints = listOf(LexicalHint("first", "prompt", 6, 11, "Hello", "Olá", "en:greeting"),
            LexicalHint("second", "prompt", 13, 18, "Hello", "Olá", "en:greeting")))
    @Test fun onlyValidAuthoredFrontSideOccurrencesResolve() {
        val item = item()
        assertEquals("Olá", LexicalLookup.resolve(item,"first")?.translation)
        assertNull(LexicalLookup.resolve(item,"missing"))
        assertNull(LexicalLookup.resolve(item.copy(lexicalHints = listOf(item.lexicalHints[0].copy(field="reference"))),"first"))
        assertNull(LexicalLookup.resolve(item.copy(prompt="Different"),"first"))
        assertEquals(listOf(0,7), LexicalLookup.visible(item,"prompt","Hello! Hello?").map { it.start })
    }
    @Test fun oldItemsDecodeWithoutGlossaryAndSnapshotsKeepTheAuthoredSense() {
        val json = Json { encodeDefaults = true }
        val old = json.decodeFromString<StudyItem>("""{"id":"old","kind":"TEXT","prompt":"Hello","reference":"secret","explanation":"secret"}""")
        assertTrue(old.lexicalHints.isEmpty())
        assertEquals(item(),json.decodeFromString<StudyItem>(json.encodeToString(item())))
    }
    @Test fun writtenAlternativeKeepsOnlyPreviouslyAuthoredSenses() {
        val original = item()
        val transformed = LexicalLookup.rebase(original,original.copy(prompt="Leitura.\nHello! Hello?"))
        assertTrue(transformed.lexicalHints.all {LexicalLookup.resolve(transformed,it.id) != null})
        assertEquals(2,transformed.lexicalHints.size)
        assertTrue(LexicalLookup.rebase(original,original.copy(prompt="Unknown expression")).lexicalHints.isEmpty())
    }
    @Test fun japaneseAndKoreanSurfacesKeepTheirAuthoredBoundaries() {
        for ((word,translation) in listOf("ケーキ" to "bolo", "강" to "rio")) {
            val item = item().copy(prompt=word, lexicalHints=listOf(LexicalHint("x","prompt",0,word.length,word,translation,"sense")))
            assertEquals(word, LexicalLookup.resolve(item,"x")?.surface)
        }
        val broken = item().copy(prompt="𐀀", lexicalHints=listOf(LexicalHint("x","prompt",0,1,"\uD800","invalid","x")))
        assertNull(LexicalLookup.resolve(broken,"x"))
    }
}
