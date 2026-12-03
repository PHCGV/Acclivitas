package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.presentation.presentStudyQuestion
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.LexicalHint
import br.com.pausa.core.StudyItem
import kotlin.test.*

class LexicalOccurrencePresentationTest {
    @Test fun repeatedTextUsesItsActualOccurrenceAndNeverTheFirstMatchingMeaning() {
        // Synthetic data: identical text deliberately has different authored senses.
        val prompt = "Leia: bank\nbank\nQual é o sentido?"
        val first = prompt.indexOf("bank")
        val second = prompt.lastIndexOf("bank")
        val item = StudyItem("synthetic-repeated-occurrence", ExerciseKind.CHOICE, prompt, "Banco",
            explanation = "Fixture", lexicalHints = listOf(
                LexicalHint("first", "prompt", first, first + 4, "bank", "margem", "river"),
                LexicalHint("second", "prompt", second, second + 4, "bank", "banco", "finance")))
        assertTrue(LexicalLookup.visible(item, "prompt", "bank").isEmpty())
        val shown = presentStudyQuestion(item)
        assertEquals("bank", shown.passage)
        assertEquals(second, shown.passageStart)
        assertEquals("finance", LexicalLookup.visible(item, "prompt", shown.passage, shown.passageStart).single().hint.senseId)
        assertEquals("river", LexicalLookup.visible(item, "prompt", "bank", first).single().hint.senseId)
        assertTrue(LexicalLookup.visible(item, "prompt", "bank", first + 1).isEmpty())
    }
}
