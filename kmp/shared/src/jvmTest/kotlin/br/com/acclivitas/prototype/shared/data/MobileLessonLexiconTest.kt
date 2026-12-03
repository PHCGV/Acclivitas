package br.com.acclivitas.prototype.shared.data

import kotlin.test.*

class MobileLessonLexiconTest {
    @Test fun contractionsAndNamesHaveTheirOwnMeaningWithoutSplittingOrChangingText() {
        val raw = "I'm Maya. I’m Sam. My name is Leo."
        val authored = MobileLessonLexicon.english(raw)
        assertEquals(raw, authored.text)
        assertEquals(listOf("I'm", "Maya", "I’m", "Sam", "My", "name", "is", "Leo"), authored.words.map { it.surface })
        assertEquals(authored.words[0].meaning, authored.words[2].meaning)
        assertEquals("nome de pessoa", authored.words[1].meaning)
        authored.words.forEach { assertEquals(it.surface, raw.substring(it.start, it.end)) }
    }

    @Test fun everyWordInTheAuthoredCardsAndExamplesIsConsultable() {
        val token = Regex("[A-Za-z]+(?:['’][A-Za-z]+)?")
        repeat(5) { index ->
            val scene = MobileFirstLesson.scene(index)
            for (text in scene.words.map { it.text } + scene.phrase) {
                assertEquals(token.findAll(text).map { it.value }.toList(), MobileLessonLexicon.english(text).words.map { it.surface }, text)
            }
        }
    }

    @Test fun englishMarkingNeverGuessesAtPortugueseOrHiddenAnswers() {
        val text = "My name is Maya significa Meu nome é Maya."
        val explanation = MobileLessonLexicon.explanation(text)
        assertEquals(listOf("My", "name", "is", "Maya"), explanation.words.map { it.surface })
        assertTrue(explanation.words.all { it.end <= text.indexOf(" significa") })
        assertTrue(MobileLessonLexicon.explanation("I é uma letra deste exemplo português.").words.isEmpty())
        assertTrue(MobileLessonLexicon.option("Prazer em conhecer você.").words.isEmpty())
    }
}
