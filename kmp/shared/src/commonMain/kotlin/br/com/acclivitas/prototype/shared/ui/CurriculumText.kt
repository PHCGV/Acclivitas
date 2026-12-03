package br.com.acclivitas.prototype.shared.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import br.com.acclivitas.prototype.shared.data.RecordedAnswer
import br.com.acclivitas.prototype.shared.resources.Res
import br.com.acclivitas.prototype.shared.resources.curriculum_ja
import br.com.acclivitas.prototype.shared.resources.curriculum_ko
import br.com.pausa.core.AnswerVerdict
import br.com.pausa.core.StudyItem
import br.com.pausa.core.StudyRules
import org.jetbrains.compose.resources.Font

@Composable
internal fun curriculumFontFor(text: String): FontFamily? = when {
    text.any { it in '\u1100'..'\u11FF' || it in '\u3130'..'\u318F' || it in '\uAC00'..'\uD7AF' } ->
        FontFamily(Font(Res.font.curriculum_ko))
    text.any { it in '\u3040'..'\u30FF' || it in '\u3400'..'\u9FFF' } ->
        FontFamily(Font(Res.font.curriculum_ja))
    else -> null
}

internal fun answerVerdictLabel(item: StudyItem, answer: RecordedAnswer): String = when {
    answer.answer is br.com.pausa.core.StudyAnswer.SelfRating -> if (answer.answer.remembered) "Lembrei" else "Vou praticar de novo"
    !answer.correct -> "Incorreto"
    StudyRules.verdict(item, answer.answer) == AnswerVerdict.EQUIVALENT -> "Equivalente"
    else -> "Correto"
}
