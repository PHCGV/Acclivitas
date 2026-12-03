package br.com.acclivitas.prototype.shared.presentation

import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyItem

data class QuestionPresentation(
    val title: String, val passage: String = "", val support: String = "", val bank: List<String> = emptyList(),
    val passageStart: Int? = null,
)

/** Mirrors the approved HTML presentation contract without changing the stored item or its answer. */
fun presentStudyQuestion(item: StudyItem): QuestionPresentation {
    val lines = item.prompt.split('\n')
    if (item.kind == ExerciseKind.GAP) {
        val instruction = lines.first().split(Regex("\\s+(?:Banco|Bank):\\s*", RegexOption.IGNORE_CASE), limit = 2)
        val support = listOfNotNull(instruction.first(), item.context?.takeIf { it.isNotBlank() && !item.prompt.contains(it) }?.let { "Situação: $it" }).joinToString("\n")
        return QuestionPresentation("Complete a lacuna.", lines.drop(1).joinToString("\n"), support,
            instruction.getOrNull(1)?.split(" · ").orEmpty(), passageStart = if (lines.size > 1) lines.first().length + 1 else null)
    }
    if (item.kind == ExerciseKind.LISTEN) {
        val match = Regex("^(.*?)\\bOuça\\.?\\s*([\\s\\S]*)$", RegexOption.IGNORE_CASE).find(item.prompt)
        return QuestionPresentation(match?.groupValues?.get(2)?.ifBlank { "Ouça e responda." } ?: "Ouça e responda.",
            support = item.context?.let { "Situação: $it." } ?: match?.groupValues?.get(1).orEmpty())
    }
    if (item.kind == ExerciseKind.SPEAK) return QuestionPresentation("Repita a frase.", item.speakText ?: item.reference, lines.first())
    return if (lines.size >= 3) QuestionPresentation(lines.last(), lines.drop(1).dropLast(1).joinToString("\n"), lines.first(),
        passageStart = lines.first().length + 1)
    else QuestionPresentation(lines.first(), lines.drop(1).joinToString("\n"), passageStart = if (lines.size > 1) lines.first().length + 1 else null)
}
