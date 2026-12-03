package br.com.pausa.core

import java.text.Normalizer
import java.util.Locale

enum class ExerciseKind { CHOICE, TEXT, GAP, LISTEN, SPEAK, FLASHCARD }
enum class EvaluationMode { VERIFIED, SELF }
enum class StudyLanguage(val code: String, val label: String, val locale: String, val greeting: String) {
    ENGLISH("en", "Inglês", "en-US", "Hello!"),
    SPANISH("es", "Espanhol", "es-ES", "¡Hola!"),
    FRENCH("fr", "Francês", "fr-FR", "Bonjour !"),
    ITALIAN("it", "Italiano", "it-IT", "Ciao!"),
    GERMAN("de", "Alemão", "de-DE", "Hallo!");
    val levels = listOf("A1", "A2", "B1", "B2")
    companion object {
        fun from(code: String) = entries.firstOrNull { it.code == code }
            ?: throw IllegalArgumentException("Escolha um idioma disponível.")
    }
}
enum class StudyCourse(val id: String, val language: String, val label: String, val levels: List<String>, val fromPreview: Boolean = false) {
    ENGLISH("english-cefr-1", "en", "Trilha por competências", listOf("A1","A2","B1","B2")),
    ENGLISH_LEGACY("english-legacy", "en", "Curso anterior — A1/A2", listOf("A1","A2")),
    SPANISH("spanish-cefr-1", "es", "Trilha por competências", listOf("A1","A2","B1","B2")),
    FRENCH("french-cefr-1", "fr", "Trilha por competências", StudyLanguage.FRENCH.levels, fromPreview = true),
    ITALIAN("italian-cefr-1", "it", "Trilha por competências", StudyLanguage.ITALIAN.levels, fromPreview = true),
    GERMAN("german-cefr-1", "de", "Trilha por competências", StudyLanguage.GERMAN.levels, fromPreview = true);
    companion object {
        fun from(id: String) = entries.first { it.id == id }
        fun selected(language: String, englishCourse: String = ENGLISH.id) =
            if (language == "en") englishCourse else entries.firstOrNull { it.language == language }?.id ?: englishCourse
    }
}
data class StudyMedia(val path: String, val kind: String, val side: String = "front")
data class StudyItem(
    val id: String, val kind: ExerciseKind, val prompt: String, val reference: String,
    val accepted: List<String> = emptyList(), val options: List<String> = emptyList(), val correctIndex: Int = -1,
    val explanation: String, val topic: String = "Inglês", val media: List<StudyMedia> = emptyList(),
    val speakText: String? = null,
    val language: String? = null, val locale: String? = null, val context: String? = null,
    val objective: String? = null, val curriculumVersion: String? = null,
    val sourceRefs: List<String> = emptyList(),
    val courseId: String? = null, val helpPt: String? = null,
    val comprehension: Boolean = false,
    val semanticCorrection: Boolean = false,
)
sealed interface StudySource {
    data class Lesson(val id: String) : StudySource
    data class Deck(val id: String) : StudySource
    data object Review : StudySource
}
sealed interface StudyAnswer {
    data class Choice(val index: Int) : StudyAnswer
    data class Text(val value: String) : StudyAnswer
    data class Spoken(val transcript: String, val final: Boolean = true) : StudyAnswer
    data class SelfRating(val remembered: Boolean) : StudyAnswer
}
object StudyRules {
    private fun isPreviewItem(item: StudyItem) = StudyCourse.entries.any { it.fromPreview && it.id == item.courseId }

    fun withoutSpeech(item: StudyItem): StudyItem {
        if (item.kind != ExerciseKind.SPEAK) return item
        val phrase = item.speakText ?: item.reference
        if (isPreviewItem(item)) return item.copy(kind = ExerciseKind.TEXT,
            prompt = "Escreva a frase como aparece.\n$phrase", speakText = null)
        val word = Regex("[\\p{L}\\p{M}]+(?:'[\\p{L}\\p{M}]+)?").findAll(phrase).lastOrNull()
        return if (word != null) item.copy(kind = ExerciseKind.GAP,
            prompt = "Complete a frase sem microfone: " + phrase.replaceRange(word.range, "____") +
                if(item.courseId==StudyCourse.ENGLISH.id) "\nUse a palavra: ${word.value}" else "",
            reference = phrase, accepted = listOf(word.value), speakText = null)
        else item.copy(kind = ExerciseKind.TEXT, prompt = "Escreva a expressão de referência: $phrase", speakText = null)
    }

    fun withoutListening(item: StudyItem): StudyItem {
        if (item.kind != ExerciseKind.LISTEN) return item
        return if (item.comprehension || item.language == "es") item.copy(kind=ExerciseKind.CHOICE,
            prompt="Leitura · alternativa sem áudio\n${item.reference}\n\n${item.prompt}", speakText=null)
        else item.copy(kind=ExerciseKind.TEXT, prompt="Traduza a referência escrita: ${item.reference}", speakText=null)
    }

    fun normalize(value: String) = Normalizer.normalize(value, Normalizer.Form.NFKC)
        .trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ").trimEnd('.', '!', '?', '…', '。').trimEnd()

    // Ambiguous forms such as he's (he is / he has) need explicit alternatives in the exercise.
    private val contractions = mapOf("i'm" to "i am", "you're" to "you are", "we're" to "we are", "they're" to "they are",
        "isn't" to "is not", "aren't" to "are not", "wasn't" to "was not", "weren't" to "were not",
        "don't" to "do not", "doesn't" to "does not", "didn't" to "did not", "haven't" to "have not",
        "hasn't" to "has not", "hadn't" to "had not", "can't" to "cannot", "won't" to "will not",
        "couldn't" to "could not", "shouldn't" to "should not", "wouldn't" to "would not", "mustn't" to "must not")
    private fun courseForm(value: String): String = normalize(value).replace('’', '\'')
        .replace(Regex("[a-z]+(?:'[a-z]+)?")) { contractions[it.value] ?: it.value }
        .replace(Regex("(?<![0-9]),|,(?![0-9])"), " ").replace(Regex("\\s+"), " ").trim()
    private fun previewForm(value: String) = normalize(value).replace('’', '\'').replace('‘', '\'')
    private fun matches(item: StudyItem, answer: String): Boolean = item.accepted.any {
        normalize(it) == normalize(answer) || when {
            item.language=="es" -> normalize(it).replace(Regex("[¿¡]"), "").trim() == normalize(answer).replace(Regex("[¿¡]"), "").trim()
            isPreviewItem(item) -> previewForm(it) == previewForm(answer)
            item.id.startsWith("course:") -> courseForm(it) == courseForm(answer)
            else -> false
        }
    }
    fun correct(item: StudyItem, answer: StudyAnswer): Boolean = when (answer) {
        is StudyAnswer.Choice -> item.kind in setOf(ExerciseKind.CHOICE, ExerciseKind.LISTEN) && answer.index in item.options.indices && answer.index == item.correctIndex
        is StudyAnswer.Text -> item.kind in setOf(ExerciseKind.TEXT, ExerciseKind.GAP, ExerciseKind.LISTEN, ExerciseKind.SPEAK) &&
            matches(item, answer.value)
        is StudyAnswer.Spoken -> item.kind == ExerciseKind.SPEAK && answer.final && matches(item, answer.transcript)
        is StudyAnswer.SelfRating -> item.kind == ExerciseKind.FLASHCARD && answer.remembered
    }
}
