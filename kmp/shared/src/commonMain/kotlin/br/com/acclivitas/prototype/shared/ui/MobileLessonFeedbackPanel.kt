package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import br.com.acclivitas.prototype.shared.presentation.CurriculumFeedbackEvidence
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.acclivitas.prototype.shared.data.*
import br.com.acclivitas.prototype.shared.presentation.MobileLessonFeedback
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyItem

@Composable
internal fun MobileLessonFeedbackPanel(item: StudyItem?, correct: Boolean, reviewing: Boolean, eventKey: String,
    verdictLabel: String? = null, reviewScheduled: Boolean = false, givenAnswer: String? = null,
    onConsult: ((br.com.pausa.core.LexicalHint, (String) -> Unit) -> Unit)? = null, consultationEnabled: Boolean = true) {
    val tokens = LocalAcclivitasTokens.current
    val titleFocus = remember { FocusRequester() }
    val example = item?.let(MobileLessonFeedback::forItem)
    LaunchedEffect(eventKey) { titleFocus.requestFocus() }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(verdictLabel?.let { (if (correct) "✓ " else "✕ ") + it } ?: if (correct) "✓ Isso mesmo!" else "✕ Ainda não. Vamos rever",
                style = MaterialTheme.typography.headlineSmall, color = if (correct) tokens.good else tokens.error,
                modifier = Modifier.weight(1f).focusRequester(titleFocus).semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                }.focusable())
            if (LocalDensity.current.fontScale < 1.5f) LivaArtwork(if (correct) LivaPose.CORRECT else LivaPose.ALMOST,
                Modifier.size(64.dp), eventKey = eventKey)
        }
        if (reviewing) Text("Nota mantida · sem novo bônus.", color = tokens.muted,
            style = MaterialTheme.typography.bodyMedium)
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
            val evidence = item?.let(CurriculumFeedbackEvidence::forItem)
            val questionPresentation = item?.let { br.com.acclivitas.prototype.shared.presentation.presentStudyQuestion(it) }
            val source = item?.let {
                when {
                    it.kind == ExerciseKind.LISTEN || it.originalKind == ExerciseKind.LISTEN -> it.reference
                    it.kind == ExerciseKind.CHOICE -> questionPresentation?.passage.orEmpty()
                    else -> it.reference
                }
            }?.takeIf { it.isNotBlank() } ?: answer.orEmpty()
            val sourceOffset = questionPresentation?.passageStart?.takeIf { source == questionPresentation.passage }
            questionPresentation?.title?.takeIf { it.isNotBlank() }?.let {
                Text(it, fontFamily = curriculumFontFor(it), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() })
            }
            var expanded by rememberSaveable(eventKey) { mutableStateOf(false) }
            var truncated by remember(source) { mutableStateOf(false) }
            val consultable = item != null && onConsult != null && LexicalLookup.visible(item, "prompt", source, sourceOffset).isNotEmpty()
            val answerLabel = if (item?.kind in listOf(ExerciseKind.CHOICE, ExerciseKind.LISTEN)) "Resposta correta" else "Resposta de referência"
            Surface(color = tokens.surface, border = BorderStroke(1.dp, tokens.line), shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val languageLabel = br.com.pausa.core.StudyLanguage.entries.firstOrNull { it.code == item?.language }?.label?.uppercase()
                    if (evidence == null && languageLabel != null) {
                        Text(languageLabel, style = MaterialTheme.typography.labelLarge, color = tokens.muted)
                    }
                    if (source != answer) {
                        Text(answerLabel, style = MaterialTheme.typography.labelLarge, color = tokens.muted)
                        Text(answer.orEmpty(), fontFamily = curriculumFontFor(answer.orEmpty()), style = MaterialTheme.typography.bodyLarge)
                    }
                    if (evidence != null) {
                        Text("$languageLabel · trecho", style = MaterialTheme.typography.labelLarge, color = tokens.muted,
                            modifier = Modifier.semantics { heading() })
                        Text(evidence.term, fontFamily = curriculumFontFor(evidence.term),
                            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(evidence.reading, style = MaterialTheme.typography.bodyMedium, color = tokens.muted)
                        Text(evidence.gloss, style = MaterialTheme.typography.bodyLarge)
                    }
                    if (!correct && !reviewing && givenAnswer != null) {
                        HorizontalDivider(color = tokens.line)
                        Text("Você marcou", style = MaterialTheme.typography.labelLarge, color = tokens.muted)
                        Text(givenAnswer, fontFamily = curriculumFontFor(givenAnswer), style = MaterialTheme.typography.bodyLarge)
                    }
                    if (evidence == null) {
                        Text(if (source == answer) answerLabel else "Texto da atividade", style = MaterialTheme.typography.labelLarge, color = tokens.muted)
                        if (consultable && item != null) {
                            ConsultableText(item, "prompt", source, consultationEnabled, onSelect = {}, onConsult = onConsult, fieldOffset = sourceOffset,
                                style = MaterialTheme.typography.headlineSmall)
                            Text("Toque nos trechos sublinhados para consultar.", style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                        } else {
                            if (truncated || expanded) TextButton(onClick = { expanded = !expanded },
                                modifier = Modifier.semantics { stateDescription = if (expanded) "Expandido" else "Recolhido" }) {
                                Text(if (expanded) "Recolher texto" else "Ler texto completo")
                            }
                            Text(source, fontFamily = curriculumFontFor(source),
                                style = if (source == answer) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.bodyLarge,
                                maxLines = if (expanded || source == answer) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis,
                                onTextLayout = { if (!expanded) truncated = it.hasVisualOverflow })
                        }
                    }
                }
            }
            Text("Por quê?", style = MaterialTheme.typography.titleMedium)
            val reason = evidence?.reason ?: item?.explanation.orEmpty()
            Text(reason, fontFamily = curriculumFontFor(reason),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp, lineHeight = 28.sp))
            if (evidence != null && item != null) {
                ExpandableDetails(summary = "Ler diálogo e notas") {
                    Text(source, fontFamily = curriculumFontFor(source), style = MaterialTheme.typography.bodyLarge)
                    Text(item.explanation, fontFamily = curriculumFontFor(item.explanation), style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (!correct && !reviewing && reviewScheduled) Text("Você vai praticar essa questão de novo ao final.", color = tokens.muted)
            item?.context?.takeIf { it.isNotBlank() }?.let { context ->
                ExpandableDetails(summary = "Sobre a situação") {
                    Text(context, fontFamily = curriculumFontFor(context), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
