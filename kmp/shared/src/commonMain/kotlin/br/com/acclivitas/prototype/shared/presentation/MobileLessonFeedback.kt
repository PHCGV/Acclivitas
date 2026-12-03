package br.com.acclivitas.prototype.shared.presentation

import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyItem

/** Presentation only: editorial pairs are not dictionary senses or grading rules. */
data class MobileFeedbackExample(
    val english: String, val portuguese: String,
    val englishFocus: IntRange, val portugueseFocus: IntRange,
    val reason: String,
    val alternativeEnglish: String? = null, val alternativePortuguese: String? = null,
)

object MobileLessonFeedback {
    private data class Case(
        val id: String, val kind: ExerciseKind, val prompt: String, val reference: String,
        val example: MobileFeedbackExample,
    )
    private val cases = listOf(
        Case("0", ExerciseKind.CHOICE, "Como se chama quem está falando?", "Maya",
            MobileFeedbackExample("My name is Maya.", "Meu nome é Maya.", 11..14, 11..14,
                "A pergunta pede o nome de quem se apresenta. Essa pessoa é Maya.")),
        Case("1", ExerciseKind.CHOICE, "Quem é seu colega de turma?", "Hi, I am Leo, your classmate.",
            MobileFeedbackExample("I am Leo, your classmate.", "Eu sou Leo, seu colega de turma.", 5..7, 7..9,
                "Leo é quem se apresenta como seu colega de turma. A pergunta pede identificar essa pessoa.")),
        Case("2", ExerciseKind.GAP, "Complete a apresentação de Priya.", "Good morning. I'm Priya, the new assistant.",
            MobileFeedbackExample("Good morning. I'm Priya, the new assistant.", "Bom dia. Eu sou Priya, a nova assistente.", 14..16, 9..14,
                "A forma curta destacada reúne a pessoa e o verbo. Aqui, ela serve para se apresentar antes do nome Priya.")),
        Case("3", ExerciseKind.TEXT, "Apresente-se em inglês usando o nome Sam.", "My name is Sam.",
            MobileFeedbackExample("My name is Sam.", "Meu nome é Sam.", 11..13, 11..13,
                "Há mais de uma forma de dizer seu nome. As duas apresentações acima usam Sam e são válidas.",
                "I'm Sam.", "Eu sou Sam.")),
        Case("4", ExerciseKind.SPEAK, "Diga a apresentação de Maya em inglês.", "Hello. My name is Maya. Nice to meet you.",
            MobileFeedbackExample("Hello. My name is Maya. Nice to meet you.", "Olá. Meu nome é Maya. Prazer em conhecer você.", 24..39, 22..44,
                "A apresentação inclui um cumprimento, o nome e a expressão destacada para encerrar o primeiro contato.")),
        Case("4:reading", ExerciseKind.CHOICE, "O que Maya diz ao terminar a apresentação?", "Prazer em conhecer você.",
            MobileFeedbackExample("Nice to meet you.", "Prazer em conhecer você.", 0..15, 0..22,
                "A pergunta pede o sentido da expressão final. Ela demonstra prazer em conhecer a outra pessoa.")),
    )

    /** Unknown snapshots retain their original feedback; never fabricate an alignment. */
    fun forItem(item: StudyItem): MobileFeedbackExample? = cases.firstOrNull {
        item.id == "mobile-first-v1:course:en-a1-01:${it.id}" && item.kind == it.kind &&
            item.prompt == it.prompt && item.reference == it.reference && when (it.id) {
                "0", "1" -> item.options.getOrNull(item.correctIndex) == if (it.id == "0") "Maya" else "Leo"
                "2" -> "I'm" in item.accepted
                "3" -> it.example.english in item.accepted && it.example.alternativeEnglish in item.accepted
                "4" -> it.reference in item.accepted
                else -> item.options.getOrNull(item.correctIndex) == it.reference
            }
    }?.example
}
