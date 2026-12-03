package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.data.*
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyRules
import br.com.acclivitas.prototype.shared.data.PrototypeSampleCatalog
import br.com.acclivitas.prototype.shared.data.ReturnOutcome
import br.com.acclivitas.prototype.shared.data.StudyCatalog
import br.com.acclivitas.prototype.shared.data.StudyCatalogEntry
import br.com.acclivitas.prototype.shared.data.StudyPreparation
import br.com.acclivitas.prototype.shared.data.StudySession
import br.com.acclivitas.prototype.shared.data.StudySnapshot
import br.com.pausa.core.Profile
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudySource

@Composable
internal fun SessionChoiceScreen(
    snapshot: StudySnapshot,
    originAppId: String?,
    busy: Boolean,
    actionError: String?,
    onRetryActionError: (() -> Unit)?,
    onDismissActionError: () -> Unit,
    onBack: () -> Unit,
    onStartStudy: (countForBalance: Boolean) -> Unit,
    source: StudySource = StudySource.Lesson(PrototypeSampleCatalog.DEFAULT_LESSON_ID),
    writtenAlternatives: Boolean = false,
    voiceAvailable: Boolean = false,
    useVoice: Boolean = false,
    onChangeUseVoice: (Boolean) -> Unit = {},
    sourceTitle: String = if (source is StudySource.Review) "Revisar" else "Lição 1",
    balanceEligible: Boolean = true,
    curriculumLesson: Boolean = false, courseId: String? = null, courseVersion: String? = null,
    sourceDescription: String? = null,
) {
    val tokens = LocalAcclivitasTokens.current
    val budget = snapshot.budget
    val capped = budget.rewardCount >= 6
    val shortBonusLabel = formatShortGrantDuration(budget.profile.bonusMs)
    val longBonusLabel = formatGrantDuration(budget.profile.bonusMs)
    val isReview = source is StudySource.Review
    var lastStartCountForBalance by rememberSaveable(source, originAppId) { mutableStateOf(true) }
    fun start(countForBalance: Boolean) { lastStartCountForBalance = countForBalance; onStartStudy(countForBalance) }

    if (curriculumLesson && source is StudySource.Lesson && courseId != null && courseVersion != null) {
        MobileTooltipHost {
            MobileLessonDialog(onDismissRequest = onBack, title = { Text(sourceTitle) }, text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    sourceDescription?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                    Text("Aprenda com exemplos e depois pratique em cinco atividades.")
                    if (actionError != null) {
                        Text(actionError, color = tokens.error)
                        androidx.compose.material3.TextButton(onClick = onRetryActionError ?: { start(lastStartCountForBalance) }, enabled = !busy) { Text("Tentar novamente") }
                    }
                    if (voiceAvailable) Row(Modifier.fillMaxWidth().toggleable(value = useVoice, enabled = !busy,
                        role = Role.Checkbox, onValueChange = onChangeUseVoice), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = useVoice, onCheckedChange = null)
                        Text("Usar áudio e microfone")
                    } else Text("As atividades seguem por escrito, sem avaliação oral.", style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                }
            }, confirmButton = {
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LessonRewardBadge(br.com.acclivitas.prototype.shared.presentation.curriculumRewardPreview(snapshot,
                        source.id, courseId, courseVersion, originAppId))
                    Button(onClick = { start(true) }, enabled = !busy) {
                        Text(if (br.com.acclivitas.prototype.shared.presentation.curriculumResumableSession(snapshot,
                                source.id, courseId, courseVersion, originAppId) != null) "Continuar" else "Começar")
                    }
                }
            }, dismissButton = {
                Row {
                    androidx.compose.material3.TextButton(onClick = { start(false) }, enabled = !busy) { Text("Só estudar") }
                    androidx.compose.material3.TextButton(onClick = onBack, enabled = !busy) { Text("Voltar") }
                }
            })
        }
        return
    }

    SystemBackHandler(enabled = !busy, onBack = onBack)

    StudyBlueSurfaceScaffold(
        actionError = actionError,
        onRetryActionError = onRetryActionError,
        onDismissActionError = onDismissActionError,
        topContent = {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BackIconButton(onClick = onBack, tint = tokens.studyOnBlue)
                Text(
                    text = sourceTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.studyOnBlue,
                )
            }
            Text(
                text = "Como quer estudar?",
                style = MaterialTheme.typography.headlineLarge,
                color = tokens.studyOnBlue,
            )
            Text(
                text = if (source is StudySource.Deck) {
                    "Pratique com seus cards locais."
                } else if (isReview) {
                    "Revise cinco atividades em sequência."
                } else {
                    "Aprenda com apoio e depois pratique em cinco atividades."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.studyBlueSoft,
            )
            if (originAppId != null) {
                Text(
                    text = if (snapshot.isSimulatedMonitor) {
                        "Origem simulada: $originAppId"
                    } else {
                        "Origem: $originAppId"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.studyBlueSoft,
                )
            }
        },
        bottomContent = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.soft,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            ClockGlyph(
                                color = if (capped) tokens.muted else tokens.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (!balanceEligible) "Estudo sem bônus" else if (capped) {
                                when (budget.profile) {
                                    Profile.DEMO -> "Teto do ciclo atingido"
                                    Profile.NORMAL -> "Teto diário atingido"
                                }
                            } else {
                                "+$shortBonusLabel"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight(775),
                            color = if (capped) tokens.muted else tokens.ink,
                        )
                        Text(
                            text = if (!balanceEligible) "Autoavaliação ou menos de cinco cards distintos." else if (capped) {
                                "${budget.rewardCount}/6 bônus já concedidos."
                            } else {
                                "4 de 5 resultados positivos"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.muted,
                        )
                    }
                }

                Button(
                    onClick = { onStartStudy(true) },
                    enabled = !busy && !capped && balanceEligible,
                    shape = AcclivitasDimens.ButtonShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Text(
                        text = "Ganhar tempo",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = tokens.line)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.soft,
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        BookGlyph(color = tokens.accent, modifier = Modifier.size(20.dp))
                    }
                }
                OutlinedButton(
                    onClick = { onStartStudy(false) },
                    enabled = !busy,
                    shape = AcclivitasDimens.ButtonShape,
                    border = BorderStroke(1.dp, tokens.line),
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                ) {
                    Text(
                        text = "Só estudar",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.ink,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().toggleable(value = useVoice && voiceAvailable,
                    enabled = voiceAvailable && !busy, role = Role.Checkbox, onValueChange = onChangeUseVoice).padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Checkbox(
                    checked = useVoice && voiceAvailable,
                    onCheckedChange = null,
                    enabled = voiceAvailable && !busy,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (voiceAvailable) "Posso falar agora" else if (writtenAlternatives) "Atividades por escrito" else "Posso falar agora (indisponível)",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.muted,
                    )
                    Text(
                        text = if (useVoice && voiceAvailable) "Áudio e fala no aparelho. Confira a transcrição antes de confirmar." else if (writtenAlternatives) "Escuta e fala usam alternativas escritas nesta sessão. Não há avaliação oral." else "Microfone e atividades faladas ainda não estão disponíveis neste protótipo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted,
                    )
                }
            }

            ExpandableDetails(summary = "Como funciona o saldo?") {
                Text(
                    text = "Modo ${profileModeLabel(budget.profile)}: ao concluir contando para o saldo com 4 de 5 acertos, você recebe +$longBonusLabel (${bonusCapDescription(budget.profile, budget.rewardCount)}).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.muted,
                )
                Text(
                    text = "Saldo atual: ${formatClockTime(budget.remainingMs)}. Em \"Só estudar\", o progresso de estudo continua livre sem alterar seu tempo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.muted,
                )
            }
        },
    )
}

@Composable
internal fun StudyFlowScreen(
    session: StudySession,
    catalog: StudyCatalog,
    busy: Boolean,
    actionError: String?,
    claimOutcome: ReturnOutcome?,
    onRetryActionError: (() -> Unit)?,
    onDismissActionError: () -> Unit,
    onSaveDraftSync: suspend (sessionId: String, itemId: String, answer: StudyAnswer?) -> Boolean,
    onUseWrittenAlternative: (sessionId: String, itemId: String) -> Unit,
    onSubmitAnswer: (sessionId: String, itemId: String, answer: StudyAnswer) -> Unit,
    onAcknowledgeFeedback: (sessionId: String, itemId: String) -> Unit,
    onClaimReturn: (sessionId: String) -> Unit,
    onExitToHome: () -> Unit,
    isSimulatedMonitor: Boolean = true,
    backendLabel: String = "SIMULATED",
    preparationAlreadyCompleted: Boolean = false,
    learningEvidence: br.com.acclivitas.prototype.shared.data.LearningEvidenceRepository? = null,
    onAdvanceCurriculum: ((Int) -> Unit)? = null,
    onReviewCurriculum: ((Int, StudyAnswer) -> Unit)? = null,
    onUseWrittenReview: ((Int) -> Unit)? = null,
) {
    val mobile = session.preparation?.mobileProgress
    val presentation = session.preparation?.mobilePresentation
    if (mobile != null || presentation != null) {
        val valid = runCatching {
            checkNotNull(mobile)
            checkNotNull(presentation)
            val facts = MobileCurriculumFacts(
                MobileCurriculumScope(session.id, session.profile.name, session.generation,
                    checkNotNull(session.courseId), checkNotNull(session.courseVersion), checkNotNull(session.language),
                    checkNotNull(session.sourceId), presentation.contentHash), session.items.map { it.id },
                session.answers.map { it.itemId }, session.answers.filter { !it.correct }.map { it.itemId },
                session.isCompleted, session.feedbackAcknowledgedCount,
                session.items.filter { it.kind in listOf(ExerciseKind.SPEAK, ExerciseKind.LISTEN) && br.com.pausa.core.StudyRules.forWrittenStudy(it) != null }.map { it.id }.toSet())
            MobileCurriculum.validate(presentation, mobile, facts,
                ::curriculumSha256)
            check(mobile.phase != MobileCurriculumPhase.QUESTION ||
                session.answers.size == session.feedbackAcknowledgedCount)
        }.isSuccess
        if (!valid) {
            PageScrollContainer {
                Text("Não foi possível recuperar esta etapa. Seu histórico foi preservado.")
                Button(onClick = onExitToHome) { Text("Voltar à trilha") }
            }
            return
        }
    }
    val matchedEntry = remember(session.id, session.sourceKind, session.sourceId, session.courseId, session.courseVersion, catalog) {
        resolveMatchingCatalogEntry(session, catalog)
    }
    var prepDismissed by rememberSaveable(session.id) {
        mutableStateOf(
            preparationAlreadyCompleted || session.answers.isNotEmpty() ||
                session.currentDraft != null ||
                session.isCompleted ||
                (session.preparation ?: matchedEntry?.preparation) == null,
        )
    }
    var showReviewAnswers by rememberSaveable(session.id) { mutableStateOf(false) }
    val enteredBeforeResult = rememberSaveable(session.id) { !session.isResultReady }
    var clockConsumed by rememberSaveable(session.id) { mutableStateOf(false) }

    LaunchedEffect(session.answers.size, session.currentDraft, session.isCompleted) {
        if (session.answers.isNotEmpty() || session.currentDraft != null || session.isCompleted) {
            prepDismissed = true
        }
    }

    val preparation = session.preparation ?: matchedEntry?.preparation
    val preparationUnavailableReason = when {
        preparation != null -> null
        matchedEntry == null -> "Explicação indisponível para a versão registrada desta sessão (${session.courseVersion ?: "sem versão"})."
        matchedEntry.preparation == null -> "Não há explicação inicial cadastrada para esta amostra."
        else -> null
    }

    when {
        mobile?.phase in listOf(MobileCurriculumPhase.REVIEW,
            MobileCurriculumPhase.REVIEW_FEEDBACK) -> {
            val progress = requireNotNull(mobile)
            val original = session.items.first { it.id == progress.reviewItemIds[progress.reviewIndex] }
            val item = if (progress.reviewWrittenAlternative) LexicalLookup.rebase(original,
                requireNotNull(StudyRules.forWrittenStudy(original))) else original
            key(session.id, original.id, "review", progress.reviewWrittenAlternative) {
                ActivityAndFeedbackScreen(session = session, item = item, displayIndex = session.items.indexOf(original),
                    recordedAnswer = null, preparation = preparation, preparationUnavailableReason = preparationUnavailableReason,
                    busy = busy, actionError = actionError, onRetryActionError = onRetryActionError,
                    onDismissActionError = onDismissActionError, onSaveDraftSync = { _, _, _ -> true },
                    onUseWrittenAlternative = { onUseWrittenReview?.invoke(progress.revision) },
                    onSubmitAnswer = { _, _, answer -> onReviewCurriculum?.invoke(progress.revision, answer) },
                    onAcknowledgeFeedback = { _, _ -> onAdvanceCurriculum?.invoke(progress.revision) },
                    onExitToHome = onExitToHome,
                    onLearningHelp = learningEvidence?.let { evidence -> { kind, lexicalId -> evidence.sessionHelp(session.id, original.id, kind, lexicalId) } },
                    reviewing = true, reviewResult = progress.reviewCorrect,
                    acknowledgementLabel = if (progress.reviewIndex == progress.reviewItemIds.lastIndex) "Ver resultado" else "Próxima revisão")
            }
        }
        session.isResultReady && showReviewAnswers -> {
            ReviewAnswersScreen(
                session = session,
                onBackToResult = { showReviewAnswers = false },
                onBackToHome = onExitToHome,
            )
        }

        session.isResultReady -> {
            ResultScreen(
                session = session,
                busy = busy,
                actionError = actionError,
                claimOutcome = claimOutcome,
                onRetryActionError = onRetryActionError,
                onDismissActionError = onDismissActionError,
                onClaimReturn = { onClaimReturn(session.id) },
                onOpenReviewAnswers = { clockConsumed = true; showReviewAnswers = true },
                onBackToHome = onExitToHome,
                isSimulatedMonitor = isSimulatedMonitor,
                backendLabel = backendLabel,
                animateReward = enteredBeforeResult && !clockConsumed && session.grantedMs > 0,
                onClockConsumed = { clockConsumed = true },
            )
        }

        !prepDismissed && preparation != null -> {
            PreparationScreen(
                session = session,
                preparation = preparation,
                actionError = actionError,
                onRetryActionError = onRetryActionError,
                onDismissActionError = onDismissActionError,
                onStartActivities = { prepDismissed = true },
                onExitToHome = onExitToHome,
            )
        }

        else -> {
            val displayIndex = if (session.answers.size > session.feedbackAcknowledgedCount) {
                session.feedbackAcknowledgedCount
            } else {
                session.answers.size.coerceAtMost(session.items.lastIndex)
            }
            val item = session.items[displayIndex]
            val recordedAnswer = session.answers.getOrNull(displayIndex)

            key(session.id, item.id, item.kind) {
                ActivityAndFeedbackScreen(
                    onLearningHelp = learningEvidence?.let { evidence -> { kind, lexicalId -> evidence.sessionHelp(session.id,item.id,kind,lexicalId) } },
                    session = session,
                    item = item,
                    displayIndex = displayIndex,
                    recordedAnswer = recordedAnswer,
                    preparation = preparation,
                    preparationUnavailableReason = preparationUnavailableReason,
                    busy = busy,
                    actionError = actionError,
                    onRetryActionError = onRetryActionError,
                    onDismissActionError = onDismissActionError,
                    onSaveDraftSync = onSaveDraftSync,
                    onUseWrittenAlternative = { onUseWrittenAlternative(session.id, item.id) },
                    onSubmitAnswer = onSubmitAnswer,
                    onAcknowledgeFeedback = onAcknowledgeFeedback,
                    onExitToHome = onExitToHome,
                    acknowledgementLabel = if (mobile != null && session.isCompleted && session.answers.any { !it.correct }) "Rever questões" else null,
                )
            }
        }
    }
}

private fun resolveMatchingCatalogEntry(
    session: StudySession,
    catalog: StudyCatalog,
): StudyCatalogEntry? {
    val source = when (session.sourceKind) {
        "LESSON" -> session.sourceId?.let { StudySource.Lesson(it) }
        "DECK" -> session.sourceId?.let { StudySource.Deck(it) }
        "REVIEW" -> StudySource.Review
        else -> null
    } ?: return null

    val entry = catalog.findEntry(source) ?: return null
    val matchesCourse = entry.courseId == session.courseId && entry.courseVersion == session.courseVersion
    return entry.takeIf { matchesCourse }
}

private data class PreparationExample(
    val expression: String,
    val meaning: String?,
)

private fun parsePreparationExamples(notes: List<String>): List<PreparationExample> =
    notes.flatMap { rawNote ->
        rawNote.split(" · ").mapNotNull { segment ->
            val trimmed = segment.trim()
            if (trimmed.isEmpty()) return@mapNotNull null
            val parts = trimmed.split(" = ", limit = 2)
            if (parts.size == 2) {
                PreparationExample(
                    expression = parts[0].trim(),
                    meaning = parts[1].trim(),
                )
            } else {
                PreparationExample(expression = trimmed, meaning = null)
            }
        }
    }

@Composable
private fun PreparationScreen(
    session: StudySession,
    preparation: StudyPreparation,
    actionError: String?,
    onRetryActionError: (() -> Unit)?,
    onDismissActionError: () -> Unit,
    onStartActivities: () -> Unit,
    onExitToHome: () -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current
    var showOptionsDialog by rememberSaveable(session.id) { mutableStateOf(false) }
    val examples = remember(preparation.notes) { parsePreparationExamples(preparation.notes) }

    SystemBackHandler(enabled = !showOptionsDialog, onBack = onExitToHome)

    StudyBlueSurfaceScaffold(
        actionError = actionError,
        onRetryActionError = onRetryActionError,
        onDismissActionError = onDismissActionError,
        topContent = {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Comece do zero",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.studyOnBlue,
                    modifier = Modifier.weight(1f),
                )
                LivaArtwork(
                    pose = LivaPose.WAVE,
                    modifier = Modifier.size(52.dp),
                )
                OptionsOverflowButton(
                    onClick = { showOptionsDialog = true },
                    tint = tokens.studyOnBlue,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (preparation.isSyntheticSample) "Amostra · Inglês · A1" else
                        "${br.com.pausa.core.StudyLanguage.entries.firstOrNull { it.code == session.language }?.label ?: "Estudo"} · Preparação",
                    fontFamily = curriculumFontFor(preparation.summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.studyBlueSoft,
                )
                Text(
                    text = "Preparação",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.studyBlueSoft,
                    fontWeight = FontWeight(650),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(PureWhite.copy(alpha = 0.28f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.16f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(PureWhite),
                )
            }
        },
        bottomContent = {
            Text(
                text = preparation.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight(775),
                color = tokens.ink,
            )
            Text(
                text = preparation.summary,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.muted,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                examples.forEach { example ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = AcclivitasDimens.ButtonShape,
                        color = tokens.soft,
                        contentColor = tokens.ink,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = example.expression,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight(775),
                                color = tokens.ink,
                            )
                            if (example.meaning != null) {
                                Text(
                                    text = example.meaning,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = tokens.muted,
                                )
                            }
                        }
                    }
                }
            }
        },
        footerContent = {
            Button(
                onClick = onStartActivities,
                shape = AcclivitasDimens.ButtonShape,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) {
                Text(
                    text = "Ir para a atividade",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Text(
                text = "Preparação sem nota e sem bônus de tempo.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
            )
        },
    )

    if (showOptionsDialog) {
        LessonOptionsDialog(
            preparation = preparation,
            preparationUnavailableReason = "Você já está vendo a explicação inicial desta lição.",
            helpPt = null,
            helpUnavailableReason = "A ajuda por questão fica disponível após iniciar as atividades.",
            onDismiss = { showOptionsDialog = false },
            onExitLesson = onExitToHome,
        )
    }
}

private fun formatShortGrantDuration(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    return if (safeMs >= 60_000L && safeMs % 60_000L == 0L) {
        "${safeMs / 60_000L} min"
    } else {
        "${(safeMs + 999L) / 1000L} s"
    }
}
