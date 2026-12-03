package br.com.acclivitas.prototype.shared.simulation

import kotlin.test.*

class ClosedLessonMemoryTest {
    @Test fun unknownMaterialAndOtherLearnersCannotSupplyAnAnswer() {
        val memory = ClosedLessonMemory("en", "sequential")
        val question = VisibleQuestion("q1", "en", "unit1", "Escolha a saudação", listOf("Hello", "Goodbye"))
        assertNull(memory.choose(question).text)
        assertFailsWith<IllegalArgumentException> { memory.observe(Exposure("foreign", "ko", "unit1", "model", listOf("Hello"))) }
        assertNull(memory.choose(question).text)
    }

    @Test fun supportedAnswerCarriesTheActualExposureAndSurvivesRestore() {
        val memory = ClosedLessonMemory("en", "sequential")
        memory.observe(Exposure("lesson1", "en", "unit1", "model", listOf("Hello · olá")))
        val question = VisibleQuestion("q1", "en", "unit1", "Escolha a saudação", listOf("Hello", "Goodbye"))
        assertEquals("Hello", memory.choose(question).text)
        assertEquals(listOf("lesson1"), memory.choose(question).evidence)
        val restored = ClosedLessonMemory.restore(memory.snapshot())
        assertEquals(memory.choose(question), restored.choose(question))
    }

    @Test fun finalExamRequiresTwoTaughtModelsAndNeverLearnsFromTheQuestion() {
        val memory = ClosedLessonMemory("it", "explorer")
        val q = FinalPrompt("exam1", "it", "u1", "Apresente duas mensagens para o objetivo desta unidade.", 2)
        assertNull(memory.finalAnswer(q).text)
        memory.observe(Exposure("e1", "it", "u1", "model", listOf("Buongiorno."), listOf("Buongiorno.")))
        assertNull(memory.finalAnswer(q).text)
        memory.observe(Exposure("e2", "it", "u1", "model", listOf("Mi chiamo Ana."), listOf("Mi chiamo Ana.")))
        assertEquals("Buongiorno.\nMi chiamo Ana.", memory.finalAnswer(q).text)
        assertEquals(listOf("e1", "e2"), memory.finalAnswer(q).evidence)
        assertNull(memory.finalAnswer(q.copy(language = "ja")).text)
        assertNull(ClosedLessonMemory("it", "another").finalAnswer(q).text)
    }
    @Test fun gapUsesOnlyAnExactPreviouslyShownSentenceOrTheSuppliedWord() {
        val memory = ClosedLessonMemory("en", "sequential")
        val q = VisibleQuestion("gap", "en", "u", "Complete a frase sem microfone: Nice to meet ____.")
        assertNull(memory.choose(q).text)
        memory.observe(Exposure("model", "en", "u", "model", listOf("Nice to meet you."), listOf("Nice to meet you.")))
        assertEquals("you", memory.choose(q).text)
        assertEquals(listOf("model"), memory.choose(q).evidence)
        val supplied = q.copy(prompt = "Complete a frase sem microfone: Nice to meet ____.\nUse a palavra: you")
        assertEquals("you", ClosedLessonMemory("en", "new").choose(supplied).text)
    }

    @Test fun reservedScoringFieldsCannotEnterTheExposureSchema() {
        assertFails { kotlinx.serialization.json.Json.decodeFromString<Exposure>(
            """{"id":"x","language":"en","unitId":"u","surface":"model","text":[],"correctIndex":1}""") }
    }

    @Test fun wordBankDoesNotProvideEvidenceForTheMissingWord() {
        val memory = ClosedLessonMemory("en", "sequential")
        val question = VisibleQuestion(
            "gap", "en", "unit1",
            "Complete a lacuna. Banco: is · am · I’m\nGood morning. ____ Priya, the new assistant.",
            listOf("is", "am", "I’m"),
        )
        assertNull(memory.choose(question).text)
        val example = "Good morning. I'm Priya, the new assistant."
        memory.observe(Exposure("feedback", "en", "unit1", "assessment_feedback", listOf(example)))
        val answer = memory.choose(question)
        assertEquals("I’m", answer.text)
        assertEquals(listOf("feedback"), answer.evidence)
    }

    @Test fun copyingTheSpeakersNameRequiresATaughtNamingPattern() {
        val memory = ClosedLessonMemory("en", "sequential")
        val question = VisibleQuestion(
            "name", "en", "unit1",
            "Copie do texto apenas a resposta em inglês.\nHello. My name is Maya. Nice to meet you.\nQual é o nome de quem fala?",
        )
        assertNull(memory.choose(question).text)
        memory.observe(Exposure("model", "en", "foundation:en", "model",
            listOf("Diga seu nome", "Use My name is seguido do seu nome."),
            listOf("My name is", "My name is Alex."),
        ))
        val answer = memory.choose(question)
        assertEquals("Maya", answer.text)
        assertEquals(listOf("question:name", "model"), answer.evidence)
    }
}
