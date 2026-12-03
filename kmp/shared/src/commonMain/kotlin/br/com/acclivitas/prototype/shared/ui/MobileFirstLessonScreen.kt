package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.acclivitas.prototype.shared.data.*
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyAnswer

@Composable
internal fun MobileFirstLessonScreen(
    session: StudySession, busy: Boolean, error: String?,
    onCommand: (Int, MobileLessonCommand) -> Unit,
    onAnswer: (String, StudyAnswer) -> Unit,
    onReview: (Int, StudyAnswer) -> Unit,
    onSkipSpeech: (Int) -> Unit,
    onDraft: (String, StudyAnswer) -> Unit,
    onExit: () -> Unit,
) {
    val tooltips = remember { MobileTooltipState() }
    val progress = requireNotNull(session.preparation?.mobileLesson)
    val tokens = LocalAcclivitasTokens.current
    val phase = progress.phase
    val reviewing = phase in listOf(MobileLessonPhase.REVIEW, MobileLessonPhase.REVIEW_FEEDBACK)
    val feedback = phase in listOf(MobileLessonPhase.FEEDBACK, MobileLessonPhase.REVIEW_FEEDBACK)
    val originalItem = if (reviewing) session.items.first { it.id == progress.reviewQueue.first() }
        else if (feedback) session.lastAnsweredItem else session.currentItem
    val item = if (reviewing && progress.reviewWrittenAlternative) originalItem?.let(MobileFirstLesson::replacement) else originalItem
    val position = originalItem?.let { session.items.indexOf(it) } ?: (session.answers.size - 1).coerceAtLeast(0)
    val scene = MobileFirstLesson.scene(position)
    val scroll = rememberScrollState()
    val focus = LocalFocusManager.current
    LaunchedEffect(phase, item?.id, progress.cardQueue.firstOrNull()) {
        focus.clearFocus()
        scroll.scrollTo(0)
    }
    var flipping by remember(session.id, position, progress.cardQueue.firstOrNull()) { mutableStateOf(false) }
    val enteredBeforeResult = rememberSaveable(session.id) { phase != MobileLessonPhase.RESULT }
    LaunchedEffect(busy, error, progress.revealed) {
        if (!busy && error != null && !progress.revealed) flipping = false
    }
    var choice by rememberSaveable(session.id, item?.id, reviewing) {
        mutableStateOf((session.currentDraft?.takeIf { !reviewing && it.itemId == item?.id }?.answer as? StudyAnswer.Choice)?.index)
    }
    var text by rememberSaveable(session.id, item?.id, reviewing, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue((session.currentDraft?.takeIf { !reviewing && it.itemId == item?.id }?.answer as? StudyAnswer.Text)?.value.orEmpty()))
    }
    var transcript by rememberSaveable(session.id, item?.id, reviewing) { mutableStateOf("") }
    var help by rememberSaveable(session.id, item?.id) { mutableStateOf(false) }
    val response: StudyAnswer? = when (item?.kind) {
        ExerciseKind.CHOICE, ExerciseKind.LISTEN -> choice?.let { StudyAnswer.Choice(it) }
        ExerciseKind.SPEAK -> transcript.takeIf { it.isNotBlank() }?.let { StudyAnswer.Spoken(it) }
        else -> text.text.takeIf { it.isNotBlank() && text.composition == null }?.let { StudyAnswer.Text(it) }
    }
    fun command(action: MobileLessonCommand) = onCommand(progress.revision, action)
    fun reveal() {
        if (!busy && !flipping && !progress.revealed) {
            flipping = true
            // Persist intent first. Interrupted motion restores the revealed card, without replay.
            command(MobileLessonCommand.REVEAL)
        }
    }
    SystemBackHandler(enabled = !busy, onBack = onExit)
    MobileTooltipHost(tooltips) {
    Scaffold(containerColor = tokens.paper, bottomBar = {
        Surface(color = tokens.paper, shadowElevation = 8.dp) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (phase) {
                    MobileLessonPhase.CARDS -> if (progress.revealed) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = { command(MobileLessonCommand.REVISIT) }, enabled = !busy && !flipping,
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp)) { Text("Rever") }
                            Button(onClick = { command(MobileLessonCommand.NEXT) }, enabled = !busy && !flipping,
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp)) { Text("Seguir") }
                        }
                    } else Button(onClick = ::reveal, enabled = !busy && !flipping,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Revelar tradução") }
                    MobileLessonPhase.QUESTION, MobileLessonPhase.REVIEW -> Button(
                        onClick = { response?.let { answer ->
                            if (reviewing) onReview(progress.revision, answer) else onAnswer(requireNotNull(item).id, answer)
                        } },
                        enabled = !busy && response != null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) { Text("Conferir") }
                    MobileLessonPhase.RESULT -> Button(onClick = onExit, enabled = !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Voltar à trilha") }
                    else -> Button(onClick = { command(MobileLessonCommand.NEXT) }, enabled = !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(if (phase == MobileLessonPhase.EXAMPLE) "Vamos praticar" else "Continuar")
                    }
                }
            }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).statusBarsPadding().verticalScroll(scroll)
            .padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BackIconButton(onClick = onExit, tint = tokens.ink)
                LinearProgressIndicator(progress = { session.answers.size / 5f },
                    modifier = Modifier.weight(1f), color = tokens.accent, trackColor = tokens.soft)
                Text("${session.answers.size}/5", style = MaterialTheme.typography.labelLarge, color = tokens.muted)
            }
            error?.let { Text(it, color = tokens.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }) }
            when (phase) {
                MobileLessonPhase.CARDS -> {
                    Text("Conheça esta expressão", style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() })
                    LivaArtwork(LivaPose.GUIDE, Modifier.size(140.dp).align(Alignment.CenterHorizontally), eventKey = "${session.id}:card:${position}")
                    val word = scene.words[progress.cardQueue.first()]
                    MobileFlipCard(word, progress.revealed, flipping, !busy,
                        onReveal = ::reveal, onFlipFinished = { flipping = false })
                }
                MobileLessonPhase.EXAMPLE -> {
                    Text(scene.situation, style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.semantics { heading() })
                    LivaArtwork(LivaPose.WAVE, Modifier.size(128.dp).align(Alignment.CenterHorizontally), eventKey = "${session.id}:example:$position")
                    MobilePhrase(scene.phrase, scene.translation)
                }
                MobileLessonPhase.QUESTION, MobileLessonPhase.REVIEW -> {
                    if (reviewing) Text("Vamos rever", color = tokens.accent, style = MaterialTheme.typography.labelLarge)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MobileWordText(MobileLessonLexicon.prompt(requireNotNull(item).prompt), style = MaterialTheme.typography.headlineMedium,
                            enabled = !busy,
                            modifier = Modifier.weight(1f).semantics { heading() })
                        LivaArtwork(LivaPose.THINK, Modifier.size(110.dp), eventKey = "${session.id}:question:${item.id}")
                    }
                    // Required stimulus stays with the question, without a translated answer.
                    when (position) {
                        0, 1 -> MobilePhrase(scene.phrase)
                        2 -> MobilePhrase("Good morning. ____ Priya, the new assistant.")
                        4 -> MobilePhrase(scene.phrase)
                    }
                    requireNotNull(item)
                    if (item.kind in listOf(ExerciseKind.CHOICE, ExerciseKind.LISTEN)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            item.options.forEachIndexed { index, option ->
                                Surface(onClick = { choice = index; if (!reviewing) onDraft(item.id, StudyAnswer.Choice(index)) },
                                    enabled = !busy, shape = RoundedCornerShape(16.dp),
                                    color = if (choice == index) tokens.soft else tokens.surface,
                                    border = BorderStroke(if (choice == index) 2.dp else 1.dp, if (choice == index) tokens.accent else tokens.line)) {
                                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(if (choice == index) "●" else "○", color = tokens.accent)
                                        MobileWordText(MobileLessonLexicon.option(option), style = MaterialTheme.typography.bodyLarge, enabled = !busy)
                                    }
                                }
                            }
                        }
                    } else if (item.kind == ExerciseKind.SPEAK) {
                        LocalVoiceControls(item, busy, onStartRecognition = { transcript = "" },
                            onTranscript = { transcript = it }, onWrittenAlternative = { onSkipSpeech(progress.revision) },
                            alternativeLabel = "Não posso falar agora")
                        if (transcript.isNotBlank()) {
                            Text("Foi entendido:", style = MaterialTheme.typography.labelLarge)
                            MobileWordText(MobileLessonLexicon.english(transcript), enabled = !busy)
                        }
                    } else OutlinedTextField(
                        value = text, onValueChange = { if (it.text.length <= 1000) {
                            text = it
                            if (!reviewing && it.composition == null) onDraft(item.id, StudyAnswer.Text(it.text))
                        } },
                        label = { Text(if (item.kind == ExerciseKind.GAP) "Expressão que falta" else "Sua resposta em inglês") },
                        modifier = Modifier.fillMaxWidth(), enabled = !busy, minLines = 2,
                    )
                    TextButton(onClick = { tooltips.active = null; help = true }, enabled = !busy) { Text("Preciso de ajuda") }
                }
                MobileLessonPhase.FEEDBACK, MobileLessonPhase.REVIEW_FEEDBACK -> {
                    val correct = if (reviewing) progress.reviewCorrect == true else session.lastAnswer?.correct == true
                    MobileLessonFeedbackPanel(item, correct, reviewing, "${session.id}:feedback:${progress.revision}", reviewScheduled = true)
                }
                MobileLessonPhase.SKIPPED -> {
                    LivaArtwork(LivaPose.GUIDE, Modifier.size(140.dp).align(Alignment.CenterHorizontally))
                    Text("Vamos seguir", style = MaterialTheme.typography.headlineMedium)
                    Text("A fala ficou para outra hora. Agora, reconheça uma expressão que você aprendeu.", style = MaterialTheme.typography.bodyLarge)
                }
                MobileLessonPhase.RESULT -> {
                    LivaArtwork(LivaPose.CELEBRATE, Modifier.size(170.dp).align(Alignment.CenterHorizontally), eventKey = session.id)
                    Text("Primeiro contato concluído!", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Surface(color = tokens.surface, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("${session.score ?: 0} de 5 acertos", style = MaterialTheme.typography.headlineSmall)
                            if (session.grantedMs > 0) Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MobileRewardClock(session.id, enteredBeforeResult)
                                Text("+${formatClockTime(session.grantedMs)} conquistados",
                                    style = MaterialTheme.typography.titleLarge, color = tokens.accent, modifier = Modifier.weight(1f))
                            } else Text(session.bonusIneligibleReason ?: "A recompensa pede quatro acertos nas cinco primeiras respostas.", color = tokens.muted)
                            Text("Você aprendeu a cumprimentar e dizer seu nome.", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
    }
    }
    if (help && item != null) MobileLessonDialog(onDismissRequest = { help = false },
        title = { Text("Uma pista") }, text = {
            MobileWordText(MobileLessonLexicon.help(position), modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp, lineHeight = 28.sp), highlightEnglish = true)
        },
        confirmButton = { TextButton(onClick = { help = false }) { Text("Voltar à questão") } })
}

@Composable
private fun MobilePhrase(phrase: String, translation: String? = null) {
    val tokens = LocalAcclivitasTokens.current
    Surface(color = tokens.soft, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            MobileWordText(MobileLessonLexicon.english(phrase), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold))
            translation?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = tokens.muted) }
        }
    }
}
