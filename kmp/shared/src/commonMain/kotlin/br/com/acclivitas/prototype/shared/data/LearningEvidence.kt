package br.com.acclivitas.prototype.shared.data

import br.com.pausa.core.LexicalHint
import br.com.pausa.core.StudyItem
import br.com.pausa.core.ExerciseKind
import kotlinx.serialization.Serializable

@Serializable
data class SkillVariant(val id: String, val prompt: String, val options: List<String>, val correctIndex: Int,
    val feedback: String, val lexicalHints: List<LexicalHint> = emptyList()) {
    fun item(language: String, skillId: String) = StudyItem(id, ExerciseKind.CHOICE, prompt,
        options.getOrElse(correctIndex) { "" }, options = options, correctIndex = correctIndex,
        explanation = feedback, language = language, lexicalHints = lexicalHints, skillId = skillId)
}

@Serializable
data class SkillPracticePlan(val id: String, val language: String, val unitId: String, val title: String,
    val teaching: String, val examples: List<List<String>>, val variants: List<SkillVariant>,
    val editorialStatus: String = "CANDIDATE_REQUIRES_HUMAN_REVIEW")

enum class LearningHelp { WORD, EXPLANATION, PORTUGUESE }
enum class PracticeMode { GUIDED, APPLICATION, REVIEW, RESERVED }

/** Counts are evidence, never a certification or a source of minutes. */
data class SkillEvidence(val skillId: String, val title: String, val offered: Int, val independentCorrect: Int,
    val assisted: Int, val incorrect: Int, val pending: Int, val due: String?, val legacyUnknown: Int = 0, val guided: Int = 0, val reviewCorrect: Int = 0, val repeatedCorrect: Int = 0)
