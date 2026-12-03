package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.acclivitas.prototype.shared.data.*
import br.com.acclivitas.prototype.shared.presentation.MobileLessonFeedback
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyItem

@Composable
internal fun MobileLessonFeedbackPanel(item: StudyItem?, correct: Boolean, reviewing: Boolean, eventKey: String) {
    val tokens = LocalAcclivitasTokens.current
    val titleFocus = remember { FocusRequester() }
    val example = item?.let(MobileLessonFeedback::forItem)
    LaunchedEffect(eventKey) { titleFocus.requestFocus() }
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (correct) "✓ Isso mesmo!" else "✕ Ainda não. Vamos rever",
                style = MaterialTheme.typography.headlineSmall, color = if (correct) tokens.good else tokens.error,
                modifier = Modifier.weight(1f).focusRequester(titleFocus).semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                }.focusable())
            LivaArtwork(if (correct) LivaPose.CORRECT else LivaPose.ALMOST,
                Modifier.size(88.dp), eventKey = eventKey)
        }
        if (example != null && item != null) {
            MobileWordText(MobileLessonLexicon.prompt(item.prompt), style = MaterialTheme.typography.bodyLarge, color = tokens.muted)
            if (item.kind in listOf(ExerciseKind.CHOICE, ExerciseKind.LISTEN, ExerciseKind.GAP)) {
                val answer = if (item.kind == ExerciseKind.GAP) item.accepted.firstOrNull().orEmpty()
                    else item.options.getOrNull(item.correctIndex).orEmpty()
                val lexical = if (item.kind == ExerciseKind.GAP) MobileLessonLexicon.english(answer) else MobileLessonLexicon.option(answer)
                val prefix = "Resposta: "
                MobileWordText(MobileLessonText(prefix + answer, lexical.words.map {
                    it.copy(start = it.start + prefix.length, end = it.end + prefix.length)
                }), style = MaterialTheme.typography.titleMedium)
            }
            Surface(color = tokens.surface, border = BorderStroke(1.dp, tokens.line),
                shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("INGLÊS", style = MaterialTheme.typography.labelLarge, color = tokens.muted)
                    MobileWordText(MobileLessonLexicon.english(example.english),
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 28.sp, lineHeight = 38.sp),
                        emphasis = example.englishFocus)
                    Text(buildAnnotatedString {
                        append(example.portuguese)
                        addStyle(SpanStyle(background = tokens.soft, fontWeight = FontWeight.Bold),
                            example.portugueseFocus.first, example.portugueseFocus.last + 1)
                    }, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp, lineHeight = 28.sp), color = tokens.ink)
                    if (example.alternativeEnglish != null) {
                        HorizontalDivider(color = tokens.line)
                        Text("Outra forma válida", style = MaterialTheme.typography.labelLarge, color = tokens.muted)
                        MobileWordText(MobileLessonLexicon.english(example.alternativeEnglish),
                            style = MaterialTheme.typography.titleLarge)
                        Text(example.alternativePortuguese.orEmpty(), style = MaterialTheme.typography.bodyLarge, color = tokens.ink)
                    }
                    Text("Toque numa palavra em inglês para consultar.",
                        style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                }
            }
            Text(example.reason, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp, lineHeight = 28.sp), color = tokens.ink)
        } else {
            // Historical/unknown snapshots retain their valid content, without invented translations.
            val answer = if (item?.kind in listOf(ExerciseKind.CHOICE, ExerciseKind.LISTEN)) item?.let { it.options.getOrNull(it.correctIndex) }
                else item?.accepted?.firstOrNull() ?: item?.reference
            Text("Resposta", style = MaterialTheme.typography.labelLarge, color = tokens.muted)
            MobileWordText(if (item?.kind in listOf(ExerciseKind.CHOICE, ExerciseKind.LISTEN)) MobileLessonLexicon.option(answer.orEmpty())
                else MobileLessonLexicon.english(answer.orEmpty()), style = MaterialTheme.typography.titleLarge)
            MobileWordText(MobileLessonLexicon.explanation(item?.explanation.orEmpty()),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp, lineHeight = 28.sp))
        }
        if (!correct && !reviewing) Text("Você vai praticar essa questão de novo ao final.", color = tokens.muted)
    }
}
