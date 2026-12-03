package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.presentation.presentStudyQuestion
import br.com.acclivitas.prototype.shared.data.RecordedAnswer
import br.com.acclivitas.prototype.shared.data.StudyPreparation
import br.com.acclivitas.prototype.shared.data.StudySession
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudyItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun ActivityAndFeedbackScreen(
    session: StudySession,
    item: StudyItem,
    displayIndex: Int,
    recordedAnswer: RecordedAnswer?,
    preparation: StudyPreparation?,
    preparationUnavailableReason: String?,
    busy: Boolean,
    actionError: String?,
    onRetryActionError: (() -> Unit)?,
    onDismissActionError: () -> Unit,
    onSaveDraftSync: suspend (sessionId: String, itemId: String, answer: StudyAnswer?) -> Boolean,
    onUseWrittenAlternative: () -> Unit,
    onSubmitAnswer: (sessionId: String, itemId: String, answer: StudyAnswer) -> Unit,
    onAcknowledgeFeedback: (sessionId: String, itemId: String) -> Unit,
    onExitToHome: () -> Unit,
    onLearningHelp: (suspend (br.com.acclivitas.prototype.shared.data.LearningHelp, String) -> String)? = null,
    reviewing: Boolean = false, reviewResult: Boolean? = null, acknowledgementLabel: String? = null,
) {
    val tokens = LocalAcclivitasTokens.current
    val mobile = session.sourceKind in listOf("LESSON", "REVIEW") && br.com.pausa.core.StudyCourse.entries.any { it.id == session.courseId }
    val topInk = if (mobile) tokens.ink else tokens.studyOnBlue
    val tooltips = remember { MobileTooltipState() }
    val fontScale = LocalDensity.current.fontScale
    val scope = rememberCoroutineScope()
    var showOptionsDialog by rememberSaveable(session.id, item.id, reviewing) { mutableStateOf(false) }
    var chooseWord by rememberSaveable(session.id, item.id, reviewing) { mutableStateOf(false) }
    var lookupBusy by remember { mutableStateOf(false) }
    var translation by remember(session.id,item.id) { mutableStateOf<Pair<String,String>?>(null) }
    var lookupError by remember(session.id,item.id) { mutableStateOf<String?>(null) }

    val draftForItem = session.currentDraft?.takeIf { it.itemId == item.id }
    var hasLocalEdits by rememberSaveable(session.id, item.id, reviewing) { mutableStateOf(false) }
    var selectedChoice by rememberSaveable(session.id, item.id, reviewing) {
        mutableStateOf((draftForItem?.answer as? StudyAnswer.Choice)?.index)
    }
    var typedText by rememberSaveable(session.id, item.id, reviewing, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue((draftForItem?.answer as? StudyAnswer.Text)?.value.orEmpty()))
    }
    var finalTranscript by rememberSaveable(session.id, item.id, reviewing) { mutableStateOf<String?>(null) }
    var cardRevealed by rememberSaveable(session.id, item.id, reviewing) { mutableStateOf(false) }
    var debounceJob by remember(session.id, item.id) { mutableStateOf<Job?>(null) }
    var flushingExit by remember(session.id, item.id) { mutableStateOf(false) }

    // Synchronize from persisted draft on reopen if user has not edited locally yet.
    LaunchedEffect(session.id, item.id, draftForItem) {
        if (recordedAnswer == null && !hasLocalEdits && draftForItem != null) {
            when (val draftAns = draftForItem.answer) {
                is StudyAnswer.Choice -> selectedChoice = draftAns.index
                is StudyAnswer.Text -> typedText = TextFieldValue(draftAns.value)
                else -> Unit
            }
        }
    }

    val presentation = remember(item) { presentStudyQuestion(item) }
    val isAnswered = recordedAnswer != null || reviewResult != null
    val isChoice = item.kind == ExerciseKind.CHOICE || item.kind == ExerciseKind.LISTEN

    fun currentPendingDraftAnswer(): StudyAnswer? = if (item.kind in listOf(ExerciseKind.SPEAK, ExerciseKind.FLASHCARD)) null else if (isChoice) {
        selectedChoice?.let { StudyAnswer.Choice(it) }
    } else {
        typedText.text.takeIf { it.isNotEmpty() }?.let { StudyAnswer.Text(it) }
    }

    fun scheduleTextDraftSave(newText: String) {
        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(250L)
            if (!isAnswered) {
                val answer = newText.takeIf { it.isNotEmpty() }?.let { StudyAnswer.Text(it) }
                onSaveDraftSync(session.id, item.id, answer)
            }
        }
    }

    fun flushAndExit() {
        if (flushingExit) return
        debounceJob?.cancel()
        val needsFlush = !isAnswered && (hasLocalEdits || draftForItem != null)
        if (!needsFlush) {
            onExitToHome()
            return
        }
        flushingExit = true
        scope.launch {
            try {
                val saved = onSaveDraftSync(session.id, item.id, currentPendingDraftAnswer())
                if (saved) {
                    onExitToHome()
                }
            } finally {
                flushingExit = false
            }
        }
    }

    fun consult(hint: br.com.pausa.core.LexicalHint, reveal: ((String) -> Unit)? = null) {
        if (lookupBusy || onLearningHelp == null) return
        tooltips.active = null
        lookupBusy = true
        debounceJob?.cancel()
        scope.launch {
            try {
                if (!isAnswered && !onSaveDraftSync(session.id,item.id,currentPendingDraftAnswer())) return@launch
                val text = onLearningHelp(br.com.acclivitas.prototype.shared.data.LearningHelp.WORD,hint.id)
                chooseWord = false
                if (reveal != null) reveal(text) else translation = hint.surface to text
            } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
            catch (e: Exception) { lookupError = e.message ?: "Não foi possível consultar. Tente novamente." }
            finally { lookupBusy = false }
        }
    }

    SystemBackHandler(enabled = !showOptionsDialog && !chooseWord && translation == null && !lookupBusy) {
        flushAndExit()
    }

    MobileTooltipHost(tooltips) {
    StudyBlueSurfaceScaffold(
        mobileLayout = mobile,
        actionError = actionError,
        onRetryActionError = onRetryActionError,
        onDismissActionError = onDismissActionError,
        topContent = {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (mobile) BackIconButton(onClick = ::flushAndExit, tint = topInk)
                LanguageFlag(languageCode = item.language ?: session.language)
                val sourceCaption = if (session.sourceKind == "REVIEW") "Revisar" else
                    br.com.pausa.core.StudyLanguage.entries.firstOrNull { it.code == item.language }?.label ?: "Estudo"
                Text(
                    text = if (reviewing) "Revisão · ${(session.preparation?.mobileProgress?.reviewIndex ?: 0) + 1}/${session.preparation?.mobileProgress?.reviewItemIds?.size ?: 1}"
                        else "$sourceCaption · ${displayIndex + 1}/${session.items.size}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight(650),
                    color = topInk,
                    modifier = Modifier.weight(1f),
                )
                OptionsOverflowButton(
                    onClick = { tooltips.active = null; showOptionsDialog = true },
                    tint = topInk,
                )
            }
            SegmentedProgressBar(
                completedSteps = if (reviewing) (session.preparation?.mobileProgress?.reviewIndex ?: 0) + if (isAnswered) 1 else 0
                    else displayIndex + if (isAnswered) 1 else 0,
                totalSteps = if (reviewing) session.preparation?.mobileProgress?.reviewItemIds?.size ?: session.items.size else session.items.size,
                fillColor = if (mobile) tokens.accent else PureWhite,
                trackColor = if (mobile) tokens.soft else PureWhite.copy(alpha = 0.28f),
            )
            if (!(mobile && isAnswered)) Text(
                text = presentation.title,
                fontFamily = curriculumFontFor(presentation.title),
                style = if (fontScale >= 1.5f) {
                    MaterialTheme.typography.headlineMedium
                } else {
                    MaterialTheme.typography.headlineLarge
                },
                color = topInk,
            )
        },
        bottomContent = {
            if (mobile && isAnswered) {
                val positive = reviewResult ?: (recordedAnswer?.correct == true)
                MobileLessonFeedbackPanel(item, positive, reviewing, "${session.id}:${item.id}:feedback:$reviewing",
                    verdictLabel = if (reviewing) { if (positive) "Correto" else "Ainda não" }
                        else recordedAnswer?.let { answerVerdictLabel(item, it) },
                    reviewScheduled = session.preparation?.mobileProgress != null,
                    givenAnswer = (recordedAnswer?.answer as? StudyAnswer.Choice)?.index?.let(item.options::getOrNull),
                    onConsult = if (onLearningHelp != null) ({ hint, reveal -> consult(hint, reveal) }) else null,
                    consultationEnabled = !busy && !lookupBusy)
            } else {
            StudyMediaBlock(item.media, "front")
            if (isAnswered || (item.kind == ExerciseKind.FLASHCARD && cardRevealed)) StudyMediaBlock(item.media, "back")
            if (!isAnswered && item.kind in listOf(ExerciseKind.LISTEN, ExerciseKind.SPEAK)) {
                LocalVoiceControls(item, busy, onStartRecognition = { finalTranscript = null },
                    onTranscript = { finalTranscript = it }, onWrittenAlternative = onUseWrittenAlternative)
            }
            if (presentation.support.isNotBlank()) Text(presentation.support, style = MaterialTheme.typography.bodyMedium,
                fontFamily = curriculumFontFor(presentation.support), color = tokens.muted)
            if (presentation.passage.isNotBlank()) ConsultableText(item,"prompt",presentation.passage,
                enabled = !busy && !lookupBusy && onLearningHelp != null,onSelect = { consult(it) },style = MaterialTheme.typography.titleMedium,
                onConsult = { hint, reveal -> consult(hint, reveal) }, fieldOffset = presentation.passageStart)
            if (onLearningHelp != null) {
                androidx.compose.material3.TextButton(onClick = { chooseWord = true },enabled = !busy && !lookupBusy) { Text("Consultar palavra") }
                if (lookupBusy) Text("Consultando…")
            }
            if (presentation.bank.isNotEmpty()) Text("Banco: ${presentation.bank.joinToString(" · ")}",
                style = MaterialTheme.typography.bodyMedium, fontFamily = curriculumFontFor(presentation.bank.joinToString()))
            if (item.kind == ExerciseKind.FLASHCARD) {
                Text("Tente lembrar antes de revelar o verso.", color = tokens.muted)
                if (cardRevealed || isAnswered) Surface(shape = AcclivitasDimens.CardShape, color = tokens.soft) {
                    Text(item.reference, fontFamily = curriculumFontFor(item.reference), style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.fillMaxWidth().padding(18.dp))
                }
            } else if (isChoice) {
                ChoiceAnswersBlock(
                    options = item.options,
                    correctIndex = item.correctIndex,
                    selectedIndex = if (isAnswered) (recordedAnswer?.answer as? StudyAnswer.Choice)?.index else selectedChoice,
                    isAnswered = isAnswered,
                    enabled = !isAnswered && !busy && !flushingExit && !lookupBusy,
                    onSelect = { index ->
                        hasLocalEdits = true
                        selectedChoice = index
                        debounceJob?.cancel()
                        debounceJob = scope.launch {
                            onSaveDraftSync(session.id, item.id, StudyAnswer.Choice(index))
                        }
                    },
                )
            } else if (item.kind == ExerciseKind.SPEAK) {
                val transcript = (recordedAnswer?.answer as? StudyAnswer.Spoken)?.transcript ?: finalTranscript
                Text(if (transcript != null) "Foi entendido: $transcript" else "Grave a frase para conferir a transcrição.",
                    style = MaterialTheme.typography.bodyLarge, fontFamily = curriculumFontFor(transcript.orEmpty()))
            } else {
                if (item.kind == ExerciseKind.GAP) {
                    Text(
                        text = "Digite a palavra da lacuna ou a frase completa.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.muted,
                    )
                }
                val displayedText = if (isAnswered) {
                    TextFieldValue((recordedAnswer?.answer as? StudyAnswer.Text)?.value ?: typedText.text)
                } else {
                    typedText
                }
                OutlinedTextField(
                    value = displayedText,
                    onValueChange = { next ->
                        if (!isAnswered && !flushingExit && next.text.length <= 10_000) {
                            hasLocalEdits = true
                            typedText = next
                            if (next.composition == null) scheduleTextDraftSave(next.text) else debounceJob?.cancel()
                        }
                    },
                    label = { Text("Sua resposta") },
                    readOnly = isAnswered,
                    enabled = !isAnswered && !lookupBusy,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (recordedAnswer != null) {
                FeedbackCard(
                    item = item,
                    recordedAnswer = recordedAnswer,
                    isLastItem = displayIndex == session.items.lastIndex,
                )
            }
            }
        },
        footerContent = {
            if (isAnswered) {
                Button(
                    onClick = { onAcknowledgeFeedback(session.id, item.id) },
                    enabled = !busy && !flushingExit && !lookupBusy,
                    shape = AcclivitasDimens.ButtonShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArrowRightGlyph(color = tokens.onAccent, modifier = Modifier.size(18.dp))
                        Text(
                            text = acknowledgementLabel ?: if (displayIndex == session.items.lastIndex) {
                                "Ver resultado"
                            } else {
                                "Próxima questão"
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            } else if (item.kind == ExerciseKind.FLASHCARD) {
                if (!cardRevealed) Button(onClick = { cardRevealed = true }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text("Revelar resposta")
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf(false to "Não lembrei", true to "Lembrei").forEach { (remembered, label) ->
                            Button(onClick = { onSubmitAnswer(session.id, item.id, StudyAnswer.SelfRating(remembered)) }, enabled = !busy,
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp)) { Text(label) }
                        }
                    }
                    Text("Autoavaliação sem nota e sem bônus de tempo.", color = tokens.muted)
                }
            } else {
                val canSubmit = if (isChoice) {
                    selectedChoice != null
                } else if (item.kind == ExerciseKind.SPEAK) {
                    !finalTranscript.isNullOrBlank()
                } else {
                    typedText.text.isNotBlank() && typedText.composition == null
                }
                Button(
                    onClick = {
                        val answer = if (isChoice) {
                            selectedChoice?.let { StudyAnswer.Choice(it) }
                        } else if (item.kind == ExerciseKind.SPEAK) {
                            finalTranscript?.let { StudyAnswer.Spoken(it, final = true) }
                        } else {
                            typedText.text.takeIf { it.isNotBlank() && typedText.composition == null }?.let { StudyAnswer.Text(it) }
                        }
                        if (answer != null) {
                            debounceJob?.cancel()
                            onSubmitAnswer(session.id, item.id, answer)
                        }
                    },
                    enabled = !busy && !flushingExit && !lookupBusy && canSubmit,
                    shape = AcclivitasDimens.ButtonShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Text(
                        text = if (busy) "Conferindo..." else "Conferir resposta",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        },
    )

    }
    if (showOptionsDialog) {
        val helpUnavailableReason = when {
            isAnswered -> "A correção desta atividade já está disponível."
            item.helpPt.isNullOrBlank() -> "Não há ajuda cadastrada para esta questão."
            else -> null
        }
        LessonOptionsDialog(
            preparation = preparation,
            preparationUnavailableReason = preparationUnavailableReason,
            helpPt = item.helpPt,
            onConsultWord = if (onLearningHelp != null) ({ showOptionsDialog = false; chooseWord = true }) else null,
            onBeforeHelp = { kind ->
                if (onLearningHelp != null) {
                    lookupBusy = true
                    debounceJob?.cancel()
                    try {
                        check(isAnswered || onSaveDraftSync(session.id,item.id,currentPendingDraftAnswer())) { "Não foi possível guardar a resposta." }
                        onLearningHelp(kind,"")
                    } finally { lookupBusy = false }
                }
            },
            helpUnavailableReason = helpUnavailableReason,
            onDismiss = { showOptionsDialog = false },
            onExitLesson = ::flushAndExit,
        )
    }
    if (chooseWord) WordChooser(item,onSelect={ consult(it) },onDismiss={chooseWord=false})
    translation?.let { (word,text) -> TranslationPanel(word,text) { translation=null } }
    lookupError?.let { message -> TranslationPanel("Consulta indisponível",message) { lookupError=null } }

}

@Composable
private fun ChoiceAnswersBlock(
    options: List<String>,
    correctIndex: Int,
    selectedIndex: Int?,
    isAnswered: Boolean,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val useTwoColumns = options.size <= 4 &&
            options.all { it.length <= 32 } &&
            fontScale < 1.5f &&
            maxWidth >= 320.dp
        val columns = if (useTwoColumns) 2 else 1

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            options.indices.chunked(columns).forEach { rowIndices ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowIndices.forEach { idx ->
                        val isChosen = selectedIndex == idx
                        val outcome: Boolean? = if (!isAnswered) {
                            null
                        } else {
                            when (idx) {
                                correctIndex -> true
                                selectedIndex -> false
                                else -> null
                            }
                        }
                        ChoiceOptionButton(
                            letter = ('A' + idx).toString(),
                            text = options[idx],
                            isChosen = isChosen,
                            outcome = outcome,
                            enabled = enabled,
                            onClick = { onSelect(idx) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (columns == 2 && rowIndices.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceOptionButton(
    letter: String,
    text: String,
    isChosen: Boolean,
    outcome: Boolean?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAcclivitasTokens.current
    val bgColor = when (outcome) {
        true -> tokens.goodBg
        false -> tokens.errorBg
        null -> if (isChosen) tokens.soft else tokens.surface
    }
    val borderColor = when (outcome) {
        true -> tokens.good
        false -> tokens.error
        null -> if (isChosen) tokens.accent else tokens.line
    }
    val textColor = when (outcome) {
        true -> tokens.good
        false -> tokens.error
        null -> tokens.ink
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = 60.dp)
            .semantics { selected = isChosen },
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        contentColor = textColor,
        border = BorderStroke(if (isChosen || outcome != null) 2.dp else 1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text(
                text = letter,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight(750),
                color = if (outcome == null) tokens.muted else textColor,
            )
            Text(
                text = text,
                fontFamily = curriculumFontFor(text),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            if (outcome == true) {
                CheckGlyph(color = tokens.good, modifier = Modifier.size(18.dp))
            } else if (outcome == false) {
                CrossGlyph(color = tokens.error, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun FeedbackCard(
    item: StudyItem,
    recordedAnswer: RecordedAnswer,
    isLastItem: Boolean,
) {
    val tokens = LocalAcclivitasTokens.current
    val positive = recordedAnswer.correct
    val bg = if (positive) tokens.goodBg else tokens.errorBg
    val fg = if (positive) tokens.good else tokens.error

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AcclivitasDimens.ButtonShape,
        color = bg,
        contentColor = tokens.ink,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LivaArtwork(
                    pose = if (positive) LivaPose.CORRECT else LivaPose.ERROR,
                    modifier = Modifier.size(54.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (positive) {
                            CheckGlyph(color = fg, modifier = Modifier.size(18.dp))
                        } else {
                            CrossGlyph(color = fg, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = answerVerdictLabel(item, recordedAnswer),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight(775),
                            color = fg,
                        )
                    }
                    Text(
                        text = "Referência · ${item.reference}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight(650),
                        color = tokens.ink,
                    )
                    if (isLastItem) {
                        Text(
                            text = "Última correção · leia antes de ver o resultado.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight(650),
                            color = fg,
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = fg.copy(alpha = 0.22f))

            ExpandableDetails(
                summary = "Ver explicação",
                accentColor = fg,
                textColor = tokens.ink,
            ) {
                Text(
                    text = item.explanation,
                    fontFamily = curriculumFontFor(item.explanation),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.ink,
                )
            }
        }
    }
}
