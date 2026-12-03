package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.ContentScale
import br.com.acclivitas.prototype.shared.resources.Res
import br.com.acclivitas.prototype.shared.resources.curriculum_path
import br.com.acclivitas.prototype.shared.presentation.nextCurriculumLesson
import org.jetbrains.compose.resources.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.data.CurriculumCatalog
import br.com.acclivitas.prototype.shared.data.GuidedAdvanceResult
import br.com.acclivitas.prototype.shared.data.GuidedState
import br.com.acclivitas.prototype.shared.data.StudySnapshot
import br.com.acclivitas.prototype.shared.data.MobileWord
import br.com.acclivitas.prototype.shared.data.MobileWordSense
import br.com.acclivitas.prototype.shared.data.MobileLessonText
import br.com.acclivitas.prototype.shared.presentation.isCurriculumLessonUnlocked

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CurriculumLanguagesScreen(
    catalog: CurriculumCatalog, snapshot: StudySnapshot, busy: Boolean, error: String?,
    onSelect: (String, String) -> Unit, onLesson: (String) -> Unit, onFoundations: (String) -> Unit,
    onOpenReview: () -> Unit, onApplication: (String) -> Unit, onOpenSkills: (() -> Unit)? = null,
) {
    val course = catalog.courses.firstOrNull { it.language == snapshot.settings.learningLanguage }
    if (course != null) {
        MobileCurriculumTrail(course, snapshot, busy, onLesson, onSelect, catalog, onFoundations,
            onOpenReview, onApplication, onOpenSkills, snapshot.settings.learningLevel, error)
    } else PageScrollContainer {
        Text(error ?: "Idioma indisponível. Escolha um curso para continuar.")
        catalog.courses.forEach { available ->
            TextButton(onClick = { onSelect(available.language, "A1") }, enabled = !busy) { Text(available.label) }
        }
    }
}

@Composable
internal fun GuidedLearningScreen(
    state: GuidedState, feedback: GuidedAdvanceResult?, busy: Boolean, error: String?,
    onAnswer: (String, Int?, String?) -> Unit, onContinue: () -> Unit, onBack: () -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current
    val entry = state.plan.entries.getOrNull(state.nextIndex)
    if (entry == null) {
        PageScrollContainer { Text("Preparação concluída"); Button(onClick = onContinue) { Text("Continuar") } }
        return
    }
    var learning by rememberSaveable(state.progressKey, entry.id) { mutableStateOf(entry.phase == "guided") }
    var choice by rememberSaveable(state.progressKey, entry.id) { mutableStateOf<Int?>(null) }
    var reflection by rememberSaveable(state.progressKey, entry.id) { mutableStateOf("") }
    var showExplanation by rememberSaveable(state.progressKey, entry.id) { mutableStateOf(false) }
    val tooltips = androidx.compose.runtime.remember(state.progressKey, entry.id) { MobileTooltipState() }
    val cards = androidx.compose.runtime.remember(entry.id, entry.vocabulary) {
        entry.vocabulary.filter { it.size >= 2 && it[0].isNotBlank() && it[1].isNotBlank() }
    }
    var cardQueue by rememberSaveable(state.progressKey, entry.id) { mutableStateOf(cards.indices.toList()) }
    var cardRevealed by rememberSaveable(state.progressKey, entry.id) { mutableStateOf(false) }
    var cardFlipping by androidx.compose.runtime.remember(state.progressKey, entry.id, cardQueue.firstOrNull()) { mutableStateOf(false) }
    val card = cardQueue.firstOrNull()?.let { cards.getOrNull(it) }
    val showingCard = learning && card != null
    fun revealCard() {
        if (!busy && !cardFlipping && !cardRevealed) { cardFlipping = true; cardRevealed = true }
    }
    val answeredCorrectly = feedback != null && feedback.state.nextIndex > state.nextIndex
    SystemBackHandler(enabled = !busy, onBack = onBack)
    MobileTooltipHost(tooltips) {
    StudyBlueSurfaceScaffold(
        mobileLayout = true,
        actionError = error, onRetryActionError = null, onDismissActionError = {},
        topContent = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                BackIconButton(onClick = onBack, tint = tokens.ink)
                Text("${state.nextIndex + 1}/${state.plan.entries.size}", color = tokens.muted)
                OptionsOverflowButton(onClick = { tooltips.active = null; showExplanation = true }, tint = tokens.ink)
            }
            Text(if (learning) entry.title else if (entry.phase == "transfer") "Agora, de memória" else "Prática guiada",
                style = MaterialTheme.typography.headlineMedium, color = tokens.ink)
            Text("Preparação · sem nota ou bônus", style = MaterialTheme.typography.bodyMedium, color = tokens.muted)
        },
        bottomContent = {
            if (learning) {
                if (showingCard && card != null) {
                    Text("Palavras e expressões desta lição", style = MaterialTheme.typography.titleMedium)
                    Text("Cartão ${cards.size - cardQueue.size + 1} de ${cards.size}", color = tokens.muted)
                    val term = card[0]
                    val front = MobileLessonText(term, listOf(MobileWordSense(0, term.length, term, card[1])))
                    MobileFlipCard(MobileWord(term, card[1]), cardRevealed, cardFlipping, !busy,
                        onReveal = ::revealCard, onFlipFinished = { cardFlipping = false },
                        front = front, locale = state.locale, readingAid = card.getOrNull(2))
                } else {
                WritingExplorer(entry, (state.target as? br.com.acclivitas.prototype.shared.data.GuidedTarget.Foundation)?.language)
                Text(entry.note, fontFamily = curriculumFontFor(entry.note), style = MaterialTheme.typography.bodyLarge)
                entry.examples.forEach { example ->
                    Surface(color = tokens.surface, border = BorderStroke(1.dp, tokens.line), shape = AcclivitasDimens.CardShape) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Exemplo", style = MaterialTheme.typography.labelLarge, color = tokens.muted)
                            example.firstOrNull()?.let { Text(it, fontFamily = curriculumFontFor(it), style = MaterialTheme.typography.headlineSmall) }
                            example.getOrNull(1)?.takeIf { it.isNotBlank() }?.let {
                                Text("Sobre este exemplo", style = MaterialTheme.typography.labelLarge, color = tokens.muted)
                                Text(it, fontFamily = curriculumFontFor(it), style = MaterialTheme.typography.bodyLarge)
                            }
                            example.getOrNull(2)?.takeIf { it.isNotBlank() }?.let { Text("Leitura de apoio: $it", style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                }
                entry.readingAid?.let { aid ->
                    if (entry.readingAidCollapsed) ExpandableDetails(summary = "Ver apoio de leitura") { Text(aid) }
                    else Text("Leitura de apoio: $aid", style = MaterialTheme.typography.bodyMedium)
                }
                entry.composition.takeIf { it.isNotEmpty() }?.let { Text(it.joinToString(" + ")) }
                }
                if (entry.vocabulary.isNotEmpty()) ExpandableDetails(summary = "Ver vocabulário completo") {
                    entry.vocabulary.forEach { words -> Text(words.joinToString(" · "),
                        fontFamily = curriculumFontFor(words.joinToString()), style = MaterialTheme.typography.bodyMedium) }
                }
            } else {
                entry.productionPrompt?.let { prompt ->
                    Text(prompt, style = MaterialTheme.typography.bodyLarge)
                    OutlinedTextField(value = reflection, onValueChange = { reflection = it.take(10_000) },
                        label = { Text("Sua prática escrita") }, modifier = Modifier.fillMaxWidth(), enabled = !busy && !answeredCorrectly)
                    Text("Releia o sentido e a organização. Esta produção é autoavaliada.", style = MaterialTheme.typography.bodySmall)
                }
                entry.question?.let { question ->
                    Text(question.prompt, fontFamily = curriculumFontFor(question.prompt), style = MaterialTheme.typography.titleLarge)
                    question.options.forEachIndexed { index, text ->
                        OutlinedButton(onClick = { choice = index }, enabled = !busy && !answeredCorrectly,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            border = BorderStroke(if (choice == index) 2.dp else 1.dp, if (choice == index) tokens.accent else tokens.line)) {
                            Text(if (choice == index) "✓ $text" else text, fontFamily = curriculumFontFor(text))
                        }
                    }
                }
                feedback?.feedback?.let { Text(it, color = if (answeredCorrectly) tokens.good else tokens.error) }
            }
        },
        footerContent = {
            if (showingCard) {
                if (!cardRevealed) Button(onClick = ::revealCard, enabled = !busy && !cardFlipping,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Revelar tradução") }
                else Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = {
                        if (cardRevealed && !cardFlipping) {
                            cardQueue = cardQueue.drop(1) + cardQueue.first(); cardRevealed = false
                        }
                    }, enabled = !busy && !cardFlipping, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) { Text("Rever") }
                    Button(onClick = {
                        if (cardRevealed && !cardFlipping) { cardQueue = cardQueue.drop(1); cardRevealed = false }
                    }, enabled = !busy && !cardFlipping, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) { Text("Seguir") }
                }
            } else Button(onClick = {
                when { learning -> learning = false
                    answeredCorrectly -> onContinue()
                    else -> onAnswer(entry.id, choice, reflection.takeIf { it.isNotBlank() }) }
            }, enabled = !busy && (learning || answeredCorrectly || entry.question?.let { choice != null } ?: reflection.isNotBlank()),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = AcclivitasDimens.ButtonShape) {
                Text(when { learning -> "Ir para a atividade"; answeredCorrectly -> "Continuar"; feedback?.correct == false -> "Tentar novamente"; else -> "Conferir" })
            }
        },
    )
    }
    if (showExplanation) AlertDialog(onDismissRequest = { showExplanation = false },
        title = { Text("Explicação da etapa") }, text = { Column(Modifier.verticalScroll(rememberScrollState())) { Text(entry.note); entry.vocabulary.forEach { Text(it.joinToString(" · "), fontFamily = curriculumFontFor(it.joinToString())) }; entry.examples.forEach { Text(it.joinToString(" · ")) } } },
        confirmButton = { TextButton(onClick = { showExplanation = false }) { Text("Voltar à prática") } })
}
