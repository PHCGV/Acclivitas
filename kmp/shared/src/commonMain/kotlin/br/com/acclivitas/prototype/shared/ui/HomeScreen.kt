package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.data.CurriculumCatalog
import br.com.acclivitas.prototype.shared.presentation.nextCurriculumLesson
import br.com.acclivitas.prototype.shared.data.localDateTimeFromEpochMillis
import br.com.acclivitas.prototype.shared.data.PrototypeSampleCatalog
import br.com.acclivitas.prototype.shared.data.StudySession
import br.com.acclivitas.prototype.shared.data.StudySnapshot
import br.com.acclivitas.prototype.shared.presentation.countSampleLessonGoalProgress
import br.com.pausa.core.FocusWindow
import kotlinx.datetime.LocalDate

@Composable
internal fun HomeScreen(
    snapshot: StudySnapshot,
    busy: Boolean,
    actionError: String?,
    onRetryActionError: (() -> Unit)?,
    onDismissActionError: () -> Unit,
    onContinueStudy: () -> Unit,
    onOpenBalanceManagement: () -> Unit,
    onOpenLanguages: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenReview: () -> Unit = {},
    curriculum: CurriculumCatalog? = null,
) {
    val tokens = LocalAcclivitasTokens.current
    val fontScale = LocalDensity.current.fontScale
    val active = snapshot.activeSession?.takeIf { !it.isResultReady && it.sourceKind == "LESSON" }
    val budget = snapshot.budget
    val focusWindow = if (snapshot.isSimulatedMonitor) {
        snapshot.settings.simulatedPolicy.focusWindow
    } else {
        snapshot.settings.nativePolicy?.focusWindow ?: snapshot.settings.simulatedPolicy.focusWindow
    }
    val dueReviewCount = countDueReviews(snapshot)
    val course = curriculum?.courses?.firstOrNull { it.language == snapshot.settings.learningLanguage }
    val next = course?.let { nextCurriculumLesson(it, snapshot.settings.learningLevel, snapshot) }
    val nextUnit = course?.units?.firstOrNull { unit -> unit.lessons.any { it.id == next?.id } }
    val sampleGoalProgress = if (curriculum == null) countSampleLessonGoalProgress(snapshot) else {
        if (snapshot.completions.any { localDateTimeFromEpochMillis(it.completedAtMs).date.toString() == snapshot.currentLocalDate }) 1 else 0
    }

    PageScrollContainer(applySafeDrawingPadding = false) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LivaAvatarDisc(
                pose = LivaPose.WAVE,
                discSize = 42.dp,
                onClick = onOpenProfile,
                contentDescription = "Abrir perfil",
            )
            Text(
                text = "Acclivitas",
                style = MaterialTheme.typography.headlineLarge,
                color = tokens.ink,
                modifier = Modifier.weight(1f),
            )
        }

        if (actionError != null) {
            ActionErrorBanner(
                message = actionError,
                onRetry = onRetryActionError,
                onDismiss = onDismissActionError,
            )
        }

        EqualHeightFeatureCards(
            spacing = AcclivitasDimens.SectionGap,
            minCardHeight = AcclivitasDimens.HomeFeatureMinHeight,
        ) {
            HomeLessonHeroCard(
                active = active,
                lessonTitle = nextUnit?.title ?: if (curriculum != null) "Continue praticando" else PrototypeSampleCatalog.defaultLesson.title,
                lessonLabel = next?.title ?: "Lição 1",
                languageCode = course?.language ?: "en",
                courseLabel = course?.let { "${it.label} · ${snapshot.settings.learningLevel}" } ?: "Inglês · A1",
                busy = busy,
                fontScale = fontScale,
                onOpenLanguages = onOpenLanguages,
                onContinueStudy = onContinueStudy,
            )
            HomeBalanceCard(
                remainingMs = budget.remainingMs,
                focusWindow = focusWindow,
                isSimulatedMonitor = snapshot.isSimulatedMonitor,
                busy = busy,
                fontScale = fontScale,
                onOpenBalanceManagement = onOpenBalanceManagement,
            )
        }

        ScreenTimeCard(fontScale = fontScale)

        HomeSummaryRow(
            dueReviewCount = dueReviewCount,
            sampleGoalProgress = sampleGoalProgress,
            isSample = curriculum == null,
            busy = busy,
            fontScale = fontScale,
            onOpenReview = onOpenReview,
        )

        if (sampleGoalProgress == 1) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = AcclivitasDimens.ButtonShape,
                color = tokens.goodBg,
                contentColor = tokens.good,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CheckGlyph(color = tokens.good, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (curriculum == null) "Lição 1 concluída no modo ${profileModeLabel(budget.profile)}." else "Meta de hoje concluída.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight(650),
                    )
                }
            }
        }
    }
}

@Composable
private fun EqualHeightFeatureCards(
    spacing: Dp,
    minCardHeight: Dp,
    content: @Composable () -> Unit,
) {
    Layout(content = content) { measurables, constraints ->
        val spacingPx = spacing.roundToPx()
        val minHeightPx = minCardHeight.roundToPx()
        val maxIntrinsic = measurables.maxOfOrNull {
            it.maxIntrinsicHeight(constraints.maxWidth)
        } ?: 0
        val targetHeight = maxOf(minHeightPx, maxIntrinsic)
        val equalConstraints = constraints.copy(
            minHeight = targetHeight,
            maxHeight = Constraints.Infinity,
        )
        val placeables = measurables.map { it.measure(equalConstraints) }
        val totalHeight = placeables.sumOf { it.height } +
            spacingPx * (placeables.size - 1).coerceAtLeast(0)
        layout(constraints.maxWidth, totalHeight) {
            var y = 0
            placeables.forEach { placeable ->
                placeable.placeRelative(0, y)
                y += placeable.height + spacingPx
            }
        }
    }
}

@Composable
private fun HomeLessonHeroCard(
    active: StudySession?,
    lessonTitle: String, lessonLabel: String, languageCode: String, courseLabel: String,
    busy: Boolean,
    fontScale: Float,
    onOpenLanguages: () -> Unit,
    onContinueStudy: () -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current
    val singleColumnHeader = fontScale >= 1.5f
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AcclivitasDimens.CardShape,
        color = tokens.heroStart,
        contentColor = tokens.heroText,
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(tokens.heroStart, tokens.heroEnd)))
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (singleColumnHeader) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        LanguageCoursePill(
                            busy = busy,
                            onClick = onOpenLanguages,
                            languageCode = languageCode, courseLabel = courseLabel,
                            modifier = Modifier.weight(1f),
                        )
                        LivaHeroPortrait(
                            pose = LivaPose.WAVE,
                            size = 72.dp,
                        )
                    }
                    Text(
                        text = lessonTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.heroText,
                    )
                    Text(
                        text = buildHomeLessonSubtitle(active).replace("Lição 1", lessonLabel),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.heroSoft,
                        fontWeight = FontWeight(650),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        LanguageCoursePill(busy = busy, onClick = onOpenLanguages, languageCode = languageCode, courseLabel = courseLabel)
                        Text(
                            text = lessonTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.heroText,
                        )
                        Text(
                            text = buildHomeLessonSubtitle(active).replace("Lição 1", lessonLabel),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.heroSoft,
                            fontWeight = FontWeight(650),
                        )
                    }

                    LivaHeroPortrait(
                        pose = LivaPose.WAVE,
                        size = 97.dp,
                    )
                }
            }

            Button(
                onClick = onContinueStudy,
                enabled = !busy,
                shape = AcclivitasDimens.ButtonShape,
                border = BorderStroke(1.dp, Color(0xFFEBF5FE)),
                modifier = Modifier.fillMaxWidth().heightIn(min = AcclivitasDimens.MinTouchTarget),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF6FAFF),
                    contentColor = Color(0xFF193B5C),
                ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Continuar lição",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    ArrowRightGlyph(color = Color(0xFF193B5C))
                }
            }
        }
    }
}

@Composable
private fun LanguageCoursePill(
    busy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    languageCode: String = "en", courseLabel: String = "Inglês · A1",
) {
    val tokens = LocalAcclivitasTokens.current
    Surface(
        onClick = onClick,
        enabled = !busy,
        color = Color.Transparent,
        contentColor = tokens.heroSoft,
        shape = AcclivitasDimens.SmallShape,
        modifier = modifier.heightIn(min = 36.dp),
    ) {
        Row(
            modifier = Modifier.padding(end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LanguageFlag(languageCode = languageCode)
            Text(
                text = courseLabel,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.heroSoft,
            )
            ChevronRightGlyph(
                color = tokens.heroSoft,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun HomeBalanceCard(
    remainingMs: Long,
    focusWindow: FocusWindow,
    isSimulatedMonitor: Boolean,
    busy: Boolean,
    fontScale: Float,
    onOpenBalanceManagement: () -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current
    Surface(
        onClick = onOpenBalanceManagement,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth(),
        shape = AcclivitasDimens.CardShape,
        color = tokens.soft,
        contentColor = tokens.ink,
        border = BorderStroke(1.dp, tokens.line),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "Tempo para redes",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.muted,
                    )
                    Text(
                        text = formatClockTime(remainingMs),
                        style = if (fontScale >= 1.5f) {
                            MaterialTheme.typography.displaySmall
                        } else {
                            MaterialTheme.typography.displayMedium
                        },
                        color = tokens.ink,
                    )
                    Text(
                        text = if (isSimulatedMonitor) "Controle simulado" else "Controle nativo",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted,
                        fontWeight = FontWeight(650),
                    )
                    if (focusWindow.enabled) {
                        Text(
                            text = "Foco até ${formatMinuteOfDay(focusWindow.endMinute)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.accent,
                            fontWeight = FontWeight(650),
                        )
                    }
                }
                if (fontScale < 1.8f) {
                    Surface(
                        shape = CircleShape,
                        color = tokens.surface,
                        modifier = Modifier.size(54.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            ClockGlyph(color = tokens.accent, modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }

            Surface(
                shape = AcclivitasDimens.ButtonShape,
                color = tokens.surface,
                border = BorderStroke(1.dp, tokens.line),
                modifier = Modifier.fillMaxWidth().heightIn(min = AcclivitasDimens.MinTouchTarget),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Gerenciar redes",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.accent,
                    )
                    ArrowRightGlyph(color = tokens.accent)
                }
            }
        }
    }
}

@Composable
private fun ScreenTimeCard(fontScale: Float) {
    val tokens = LocalAcclivitasTokens.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AcclivitasDimens.CardShape,
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.line),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Seu tempo hoje",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight(775),
                color = tokens.ink,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(116.dp)) {
                        val strokePx = 2.5.dp.toPx()
                        val radius = (size.minDimension - strokePx) / 2f
                        drawCircle(color = tokens.soft, radius = radius)
                        drawCircle(color = tokens.line, radius = radius, style = Stroke(width = strokePx))
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f).heightIn(min = 128.dp),
                    shape = AcclivitasDimens.ButtonShape,
                    color = tokens.soft,
                    border = BorderStroke(1.dp, tokens.line),
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 128.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LivaArtwork(
                            pose = LivaPose.WAVE,
                            modifier = Modifier
                                .size(124.dp)
                                .graphicsLayer(scaleX = 1.06f, scaleY = 1.06f),
                        )
                    }
                }
            }

            if (fontScale >= 1.5f) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScreenTimeLegendItem(
                        label = "Redes sociais",
                        dotColor = tokens.pieSocial,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ScreenTimeLegendItem(
                        label = "Aprendizado no Acclivitas",
                        dotColor = tokens.accent,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ScreenTimeLegendItem(
                        label = "Redes sociais",
                        dotColor = tokens.pieSocial,
                        modifier = Modifier.weight(1f),
                    )
                    ScreenTimeLegendItem(
                        label = "Aprendizado no Acclivitas",
                        dotColor = tokens.accent,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Text(
                text = "Medição do tempo de redes e duração de estudo ainda não está disponível neste protótipo.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
            )
        }
    }
}

@Composable
private fun ScreenTimeLegendItem(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAcclivitasTokens.current
    Surface(
        modifier = modifier,
        shape = AcclivitasDimens.SmallShape,
        color = tokens.soft,
        border = BorderStroke(1.dp, tokens.line),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted,
                    fontWeight = FontWeight(750),
                )
            }
            Text(
                text = "—",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight(775),
                color = tokens.ink,
            )
            Text(
                text = "Não medido",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
            )
        }
    }
}

@Composable
private fun HomeSummaryRow(
    dueReviewCount: Int,
    isSample: Boolean,
    sampleGoalProgress: Int,
    busy: Boolean,
    fontScale: Float,
    onOpenReview: () -> Unit,
) {
    if (fontScale >= 1.6f) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            HomeReviewTile(
                dueReviewCount = dueReviewCount,
                busy = busy,
                onClick = onOpenReview,
                modifier = Modifier.fillMaxWidth(),
            )
            HomeGoalCard(
                progress = sampleGoalProgress,
                isSample = isSample,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            HomeReviewTile(
                dueReviewCount = dueReviewCount,
                busy = busy,
                onClick = onOpenReview,
                modifier = Modifier.weight(1f),
            )
            HomeGoalCard(
                progress = sampleGoalProgress,
                isSample = isSample,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HomeReviewTile(
    dueReviewCount: Int,
    busy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAcclivitasTokens.current
    Surface(
        onClick = onClick,
        enabled = !busy,
        modifier = modifier.heightIn(min = 96.dp),
        shape = AcclivitasDimens.CardShape,
        color = tokens.soft,
        contentColor = tokens.ink,
        border = BorderStroke(1.dp, tokens.line),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.surface,
                    border = BorderStroke(1.dp, tokens.line),
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        ReviewCardsGlyph(color = tokens.accent, modifier = Modifier.size(21.dp))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.surface,
                    border = BorderStroke(1.dp, tokens.line),
                ) {
                    Text(
                        text = dueReviewCount.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Revisar",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight(775),
                    color = tokens.ink,
                )
                ArrowRightGlyph(color = tokens.accent, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun HomeGoalCard(
    progress: Int,
    isSample: Boolean,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAcclivitasTokens.current
    val target = 1
    val fraction = (progress.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    Surface(
        modifier = modifier.heightIn(min = 96.dp),
        shape = AcclivitasDimens.CardShape,
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.line),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isSample) "Meta da amostra" else "Meta de hoje",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.muted,
                )
                Text(
                    text = "$progress/$target",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.accent,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(tokens.soft),
            ) {
                if (fraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(6.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(tokens.accent),
                    )
                }
            }
            Text(
                text = if (isSample) "Lição da amostra · Inglês A1" else "Concluir uma lição",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
            )
        }
    }
}

private fun countDueReviews(snapshot: StudySnapshot): Int {
    val today = runCatching { LocalDate.parse(snapshot.currentLocalDate) }.getOrNull() ?: return 0
    return snapshot.progress.count { record ->
        val due = record.verified.due
        due != null && due <= today
    }
}

private fun buildHomeLessonSubtitle(active: StudySession?): String = when {
    active == null -> "Lição 1"
    active.awaitingFinalFeedbackAck -> "Lição 1 · última correção pendente"
    else -> {
        val hasDraftNote = if (active.currentDraft != null) " · rascunho salvo" else ""
        "Lição 1 · ${active.answers.size}/${active.items.size} respondidas$hasDraftNote"
    }
}
