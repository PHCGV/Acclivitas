package br.com.acclivitas.prototype.shared.ui

import kotlinx.coroutines.launch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import br.com.acclivitas.prototype.shared.data.StudyPreparation
import br.com.pausa.core.AccessDecision
import br.com.pausa.core.Profile

internal fun formatClockTime(ms: Long): String {
    val seconds = (ms.coerceAtLeast(0L) + 999L) / 1000L
    val mins = (seconds / 60L).toString().padStart(2, '0')
    val secs = (seconds % 60L).toString().padStart(2, '0')
    return "$mins:$secs"
}

internal fun formatGrantDuration(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    return if (safeMs >= 60_000L && safeMs % 60_000L == 0L) {
        val mins = safeMs / 60_000L
        if (mins == 1L) "1 minuto" else "$mins minutos"
    } else {
        val secs = (safeMs + 999L) / 1000L
        if (secs == 1L) "1 segundo" else "$secs segundos"
    }
}

internal fun formatMinuteOfDay(minute: Int): String {
    val clamped = minute.coerceIn(0, 24 * 60 - 1)
    val h = (clamped / 60).toString().padStart(2, '0')
    val m = (clamped % 60).toString().padStart(2, '0')
    return "$h:$m"
}

internal fun profileModeLabel(profile: Profile): String = when (profile) {
    Profile.DEMO -> "Demonstração"
    Profile.NORMAL -> "Normal"
}

internal fun bonusCapDescription(profile: Profile, rewardCount: Int): String = when (profile) {
    Profile.DEMO -> "$rewardCount/6 bônus neste ciclo de demonstração"
    Profile.NORMAL -> "$rewardCount/6 bônus hoje"
}

internal fun accessDecisionLabel(decision: AccessDecision, isSimulated: Boolean = true): String =
    if (isSimulated) {
        when (decision) {
            AccessDecision.PAUSED -> "Controle simulado pausado"
            AccessDecision.UNSELECTED -> "Nenhum app simulado selecionado"
            AccessDecision.FOCUS -> "Horário de foco ativo (simulado)"
            AccessDecision.EXHAUSTED -> "Saldo simulado esgotado"
            AccessDecision.ALLOWED -> "Controle simulado ativo"
        }
    } else {
        when (decision) {
            AccessDecision.PAUSED -> "Controle pausado"
            AccessDecision.UNSELECTED -> "Nenhum app selecionado"
            AccessDecision.FOCUS -> "Horário de foco ativo"
            AccessDecision.EXHAUSTED -> "Saldo esgotado"
            AccessDecision.ALLOWED -> "Controle ativo"
        }
    }

@Composable
internal fun AcclivitasBrandMark(modifier: Modifier = Modifier.size(36.dp)) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = BrandBlue,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val w = size.width
            val h = size.height
            // Institutional red band accent strictly inside the brand mark.
            drawRoundRect(
                color = BrandRed,
                topLeft = Offset(0f, h * 0.70f),
                size = Size(w, h * 0.24f),
                cornerRadius = CornerRadius(h * 0.10f, h * 0.10f),
            )
            // Stylized clean hand silhouette in white.
            val palmTop = h * 0.24f
            drawRoundRect(
                color = PureWhite,
                topLeft = Offset(w * 0.22f, palmTop),
                size = Size(w * 0.56f, h * 0.40f),
                cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
            )
            val fingerWidth = w * 0.11f
            listOf(0.24f, 0.38f, 0.52f, 0.66f).forEach { fx ->
                drawRoundRect(
                    color = PureWhite,
                    topLeft = Offset(w * fx, h * 0.06f),
                    size = Size(fingerWidth, h * 0.28f),
                    cornerRadius = CornerRadius(fingerWidth / 2f, fingerWidth / 2f),
                )
            }
        }
    }
}

@Composable
internal fun CheckGlyph(color: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.20f, size.height * 0.52f)
            lineTo(size.width * 0.42f, size.height * 0.74f)
            lineTo(size.width * 0.82f, size.height * 0.28f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = size.minDimension * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
internal fun CrossGlyph(color: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.14f, cap = StrokeCap.Round)
        drawLine(
            color = color,
            start = Offset(size.width * 0.25f, size.height * 0.25f),
            end = Offset(size.width * 0.75f, size.height * 0.75f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.75f, size.height * 0.25f),
            end = Offset(size.width * 0.25f, size.height * 0.75f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
internal fun BackGlyph(color: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.65f, size.height * 0.20f)
            lineTo(size.width * 0.32f, size.height * 0.50f)
            lineTo(size.width * 0.65f, size.height * 0.80f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = size.minDimension * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
internal fun MoreVertGlyph(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension * 0.09f
        val cx = size.width / 2f
        listOf(0.24f, 0.50f, 0.76f).forEach { ry ->
            drawCircle(color = color, radius = radius, center = Offset(cx, size.height * ry))
        }
    }
}

@Composable
internal fun ClockGlyph(color: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.10f
        drawCircle(
            color = color,
            radius = size.minDimension * 0.40f,
            style = Stroke(width = strokeWidth),
        )
        drawLine(
            color = color,
            start = center,
            end = Offset(center.x, center.y - size.minDimension * 0.22f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = center,
            end = Offset(center.x + size.minDimension * 0.17f, center.y + size.minDimension * 0.08f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
internal fun OptionsOverflowButton(
    onClick: () -> Unit,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Opções da lição" },
    ) {
        MoreVertGlyph(color = tint)
    }
}

@Composable
internal fun BackIconButton(
    onClick: () -> Unit,
    tint: Color,
    contentDescription: String = "Voltar",
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { this.contentDescription = contentDescription },
    ) {
        BackGlyph(color = tint)
    }
}

@Composable
internal fun ActionErrorBanner(
    message: String,
    onRetry: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = tokens.errorBg,
        contentColor = tokens.error,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, tokens.error.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CrossGlyph(color = tokens.error, modifier = Modifier.size(18.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onRetry != null) {
                    OutlinedButton(
                        onClick = onRetry,
                        shape = AcclivitasDimens.ButtonShape,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Tentar novamente")
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    shape = AcclivitasDimens.ButtonShape,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Fechar")
                }
            }
        }
    }
}

@Composable
internal fun StudyBlueSurfaceScaffold(
    mobileLayout: Boolean = false,
    actionError: String? = null,
    onRetryActionError: (() -> Unit)? = null,
    onDismissActionError: (() -> Unit)? = null,
    footerContent: (@Composable ColumnScope.() -> Unit)? = null,
    topContent: @Composable ColumnScope.() -> Unit,
    bottomContent: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current
    val scrollState = rememberScrollState()
    if (mobileLayout) {
        Scaffold(containerColor = tokens.paper, bottomBar = {
            if (footerContent != null) Surface(color = tokens.paper, shadowElevation = 8.dp) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp), content = footerContent)
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).statusBarsPadding().verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                topContent()
                if (actionError != null && onDismissActionError != null) ActionErrorBanner(actionError, onRetryActionError, onDismissActionError)
                bottomContent()
            }
        }
        return
    }
    var topHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.studyBlue)
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val minSurfaceHeight = with(density) {
            (constraints.maxHeight - topHeightPx).coerceAtLeast(0).toDp()
        }
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(scrollState),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.studyBlue)
                    .onSizeChanged { topHeightPx = it.height }
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = topContent,
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minSurfaceHeight),
                color = tokens.surface,
                contentColor = tokens.ink,
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            ) {
                if (footerContent != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = minSurfaceHeight)
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (actionError != null && onDismissActionError != null) {
                                ActionErrorBanner(
                                    message = actionError,
                                    onRetry = onRetryActionError,
                                    onDismiss = onDismissActionError,
                                )
                            }
                            bottomContent()
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            content = footerContent,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (actionError != null && onDismissActionError != null) {
                            ActionErrorBanner(
                                message = actionError,
                                onRetry = onRetryActionError,
                                onDismiss = onDismissActionError,
                            )
                        }
                        bottomContent()
                    }
                }
            }
        }
    }
}

@Composable
internal fun SegmentedProgressBar(
    completedSteps: Int,
    totalSteps: Int,
    fillColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    val safeTotal = totalSteps.coerceAtLeast(1)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        for (index in 0 until safeTotal) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (index < completedSteps) fillColor else trackColor),
            )
        }
    }
}

@Composable
internal fun ExpandableDetails(
    summary: String,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    accentColor: Color = LocalAcclivitasTokens.current.accent,
    textColor: Color = LocalAcclivitasTokens.current.ink,
    content: @Composable ColumnScope.() -> Unit,
) {
    var expanded by remember(summary) { mutableStateOf(initiallyExpanded) }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AcclivitasDimens.MinTouchTarget)
                .clip(AcclivitasDimens.SmallShape)
                .clickable(role = Role.Button) { expanded = !expanded }
                .semantics {
                    stateDescription = if (expanded) "Expandido" else "Recolhido"
                }
                .padding(horizontal = 2.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TriangleArrowGlyph(color = textColor, expanded = expanded)
            Text(
                text = summary,
                style = MaterialTheme.typography.labelLarge,
                color = accentColor,
                fontWeight = FontWeight(750),
            )
        }
        if (expanded) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content,
            )
        }
    }
}

@Composable
internal fun PageScrollContainer(
    modifier: Modifier = Modifier,
    paddingHorizontal: Dp = AcclivitasDimens.PageSpace,
    applySafeDrawingPadding: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current
    val baseModifier = modifier
        .fillMaxSize()
        .background(tokens.paper)
    val paddedModifier = if (applySafeDrawingPadding) {
        baseModifier.safeDrawingPadding().imePadding()
    } else {
        baseModifier.imePadding()
    }
    Box(
        modifier = paddedModifier,
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(PaddingValues(start = paddingHorizontal, end = paddingHorizontal, top = 13.dp, bottom = 20.dp)),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

private enum class OptionsDialogPage { MENU, LESSON_EXPLANATION, HELP_PT }

@Composable
internal fun LessonOptionsDialog(
    preparation: StudyPreparation?,
    preparationUnavailableReason: String?,
    helpPt: String?,
    helpUnavailableReason: String?,
    onDismiss: () -> Unit,
    onExitLesson: () -> Unit,
    onConsultWord: (() -> Unit)? = null,
    onBeforeHelp: suspend (br.com.acclivitas.prototype.shared.data.LearningHelp) -> Unit = {},
) {
    val tokens = LocalAcclivitasTokens.current
    var page by remember { mutableStateOf(OptionsDialogPage.MENU) }
    val helpScope = androidx.compose.runtime.rememberCoroutineScope()
    var requestingHelp by remember { mutableStateOf(false) }
    var helpError by remember { mutableStateOf<String?>(null) }
    fun openHelp(target: OptionsDialogPage, kind: br.com.acclivitas.prototype.shared.data.LearningHelp) {
        if (requestingHelp) return
        requestingHelp = true
        helpScope.launch {
            try { onBeforeHelp(kind); page = target; helpError = null }
            catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
            catch (e: Exception) { helpError = e.message ?: "Ajuda indisponível." }
            finally { requestingHelp = false }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(24.dp),
            color = tokens.surface,
            contentColor = tokens.ink,
            border = BorderStroke(1.dp, tokens.line),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (page != OptionsDialogPage.MENU) {
                        BackIconButton(
                            onClick = { page = OptionsDialogPage.MENU },
                            tint = tokens.ink,
                            contentDescription = "Voltar às opções",
                        )
                    }
                    Text(
                        text = when (page) {
                            OptionsDialogPage.MENU -> "Opções da lição"
                            OptionsDialogPage.LESSON_EXPLANATION -> "Rever a explicação da lição"
                            OptionsDialogPage.HELP_PT -> "Ajuda em português"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "Fechar opções" },
                    ) {
                        CrossGlyph(color = tokens.ink, modifier = Modifier.size(18.dp))
                    }
                }

                helpError?.let { Text(it,color=tokens.error) }
                if (requestingHelp) Text("Abrindo ajuda…")
                when (page) {
                    OptionsDialogPage.MENU -> {
                        if (onConsultWord != null) {
                            OptionDialogRow("Consultar palavra",!requestingHelp,null,onConsultWord)
                            HorizontalDivider(color=tokens.line)
                        }
                        val explanationEnabled = preparation != null && preparationUnavailableReason == null
                        OptionDialogRow(
                            label = "Rever a explicação da lição",
                            enabled = explanationEnabled && !requestingHelp,
                            disabledReason = preparationUnavailableReason,
                            onClick = { openHelp(OptionsDialogPage.LESSON_EXPLANATION,br.com.acclivitas.prototype.shared.data.LearningHelp.EXPLANATION) },
                        )
                        HorizontalDivider(color = tokens.line)

                        val helpEnabled = !helpPt.isNullOrBlank() && helpUnavailableReason == null
                        OptionDialogRow(
                            label = "Ajuda em português",
                            enabled = helpEnabled && !requestingHelp,
                            disabledReason = helpUnavailableReason,
                            onClick = { openHelp(OptionsDialogPage.HELP_PT,br.com.acclivitas.prototype.shared.data.LearningHelp.PORTUGUESE) },
                        )
                        HorizontalDivider(color = tokens.line)

                        OptionDialogRow(
                            label = "Sair da lição",
                            enabled = true,
                            disabledReason = null,
                            onClick = {
                                onDismiss()
                                onExitLesson()
                            },
                        )
                    }

                    OptionsDialogPage.LESSON_EXPLANATION -> {
                        val prep = preparation
                        if (prep != null) {
                            Text(
                                text = prep.title,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = prep.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.muted,
                            )
                            prep.notes.forEach { note ->
                                Surface(
                                    color = tokens.soft,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = note,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text("Voltar à lição")
                        }
                    }

                    OptionsDialogPage.HELP_PT -> {
                        Text(
                            text = helpPt.orEmpty(),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text("Voltar à atividade")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionDialogRow(
    label: String,
    enabled: Boolean,
    disabledReason: String?,
    onClick: () -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TextButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) tokens.ink else tokens.muted,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (!enabled && !disabledReason.isNullOrBlank()) {
            Text(
                text = disabledReason,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
    }
}

@Composable
internal fun StartupFailureScreen(
    errorMessage: String,
    onRetry: (() -> Unit)?,
) {
    val tokens = LocalAcclivitasTokens.current
    PageScrollContainer {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AcclivitasBrandMark()
            Text(
                text = "Acclivitas",
                style = MaterialTheme.typography.headlineLarge,
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = tokens.errorBg,
            contentColor = tokens.error,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, tokens.error.copy(alpha = 0.4f)),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Não foi possível carregar os dados locais",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "Seus dados salvos não foram apagados.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        if (onRetry != null) {
            Button(
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Tentar novamente")
            }
        }
    }
}

@Composable
internal fun StartupLoadingScreen() {
    val tokens = LocalAcclivitasTokens.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.paper)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AcclivitasBrandMark(modifier = Modifier.size(48.dp))
            Text(
                text = "Acclivitas",
                style = MaterialTheme.typography.headlineMedium,
                color = tokens.ink,
            )
            Text(
                text = "Preparando seus estudos…",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.muted,
            )
        }
    }
}
