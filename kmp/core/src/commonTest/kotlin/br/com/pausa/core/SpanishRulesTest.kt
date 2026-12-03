package br.com.pausa.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpanishRulesTest {
    private fun phrase(answer: String) = StudyItem("course:es:a1:0", ExerciseKind.TEXT,
        "Responda", answer, accepted=listOf(answer), explanation="Exemplo", language="es")

    @Test fun `Spanish permits inverted punctuation but preserves accents and enye`() {
        assertTrue(StudyRules.correct(phrase("¿Cómo estás?"), StudyAnswer.Text("Cómo estás")))
        assertTrue(StudyRules.correct(phrase("sí"), StudyAnswer.Text("¡ Sí !")))
        assertFalse(StudyRules.correct(phrase("sí"), StudyAnswer.Text("si")))
        assertFalse(StudyRules.correct(phrase("él"), StudyAnswer.Text("el")))
        assertFalse(StudyRules.correct(phrase("año"), StudyAnswer.Text("ano")))
        assertFalse(StudyRules.correct(phrase("1,5"), StudyAnswer.Text("15")))
    }

    @Test fun `English contractions never apply to Spanish`() {
        assertFalse(StudyRules.correct(phrase("i am"), StudyAnswer.Text("I'm")))
        assertTrue(StudyRules.correct(phrase("i am").copy(language="en"), StudyAnswer.Text("I'm")))
    }

    @Test fun `speech fallback keeps a whole Unicode word`() {
        val item=phrase("Un niño toma café.").copy(kind=ExerciseKind.SPEAK, speakText="Un niño toma café.")
        val fallback=StudyRules.withoutSpeech(item)
        assertEquals(listOf("café"), fallback.accepted)
        assertEquals("es", fallback.language)
        assertTrue(fallback.prompt.contains("Un niño toma ____.") )
    }

    @Test fun `written listening fallback preserves the comprehension question`() {
        val item=phrase("a las ocho").copy(kind=ExerciseKind.LISTEN,
            prompt="¿Cuándo empieza?",reference="La clase empieza a las ocho.",
            options=listOf("a las ocho","a las nueve","a las diez","a las once"),correctIndex=0)
        val fallback=StudyRules.withoutListening(item)
        assertEquals(ExerciseKind.CHOICE,fallback.kind)
        assertTrue(fallback.prompt.contains(item.prompt))
        assertTrue(fallback.prompt.contains(item.reference))
        assertTrue(StudyRules.correct(fallback, StudyAnswer.Choice(0)))
    }
}
