package br.com.acclivitas.prototype.shared.ui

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.data.CurriculumCatalog
import br.com.acclivitas.prototype.shared.data.PrototypeSampleCatalog
import br.com.acclivitas.prototype.shared.data.StudySession
import br.com.acclivitas.prototype.shared.data.StudySnapshot
import br.com.acclivitas.prototype.shared.presentation.AppearancePreferences
import br.com.acclivitas.prototype.shared.presentation.LivaVariant
import br.com.acclivitas.prototype.shared.presentation.countSampleLessonGoalProgress

@Composable
internal fun ProfileScreen(
    snapshot: StudySnapshot,
    appearance: AppearancePreferences,
    busy: Boolean,
    actionError: String?,
    onRetryActionError: (() -> Unit)?,
    onDismissActionError: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenLanguages: () -> Unit,
    onOpenBalanceManagement: () -> Unit,
    curriculum: CurriculumCatalog? = null,
) {
    val tokens = LocalAcclivitasTokens.current
    val fontScale = LocalDensity.current.fontScale
    val completedSessions = snapshot.sessions.filter { it.isCompleted }
    val totalGrantedMs = snapshot.bonusGrants.sumOf { it.grantedMs }
    val recentSessions = snapshot.sessions.sortedByDescending { it.createdAtMs }.take(5)
    val course = curriculum?.courses?.firstOrNull { it.language == snapshot.settings.learningLanguage }
    val totalLessons = course?.units?.sumOf { it.lessons.size } ?: 1
    val sampleLessonGoalProgress = course?.let { c -> snapshot.completions.count { it.courseVersion == c.version } }
        ?: countSampleLessonGoalProgress(snapshot)
    val lessonCompleted = sampleLessonGoalProgress >= totalLessons
    val activeLessonSession = snapshot.activeSession?.takeIf {
        !it.isResultReady && it.sourceKind == "LESSON"
    }
    val lessonProgressFraction = if (course != null) (sampleLessonGoalProgress.toFloat() / totalLessons.coerceAtLeast(1)).coerceIn(0f, 1f) else when {
        lessonCompleted -> 1f
        activeLessonSession != null ->
            (activeLessonSession.answers.size.toFloat() / activeLessonSession.items.size.coerceAtLeast(1).toFloat())
                .coerceIn(0f, 1f)
        else -> 0f
    }
    val periodLessonProgress = sampleLessonGoalProgress

    PageScrollContainer(applySafeDrawingPadding = false) {
        Text(
            text = "Perfil",
            style = MaterialTheme.typography.headlineLarge,
            color = tokens.ink,
        )

        if (actionError != null) {
            ActionErrorBanner(
                message = actionError,
                onRetry = onRetryActionError,
                onDismiss = onDismissActionError,
            )
        }

        // Compact identity card matching HTML hierarchy without fake online PII
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = AcclivitasDimens.CardShape,
            color = tokens.soft,
            border = BorderStroke(1.dp, tokens.line),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LivaAvatarDisc(
                    pose = LivaPose.WAVE,
                    variant = appearance.livaVariant,
                    discSize = 60.dp,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Você",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight(775),
                        color = tokens.ink,
                    )
                    Text(
                        text = "Perfil local",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.muted,
                    )
                }
            }
        }

        // Top action rows matching HTML Perfil: Liva -> AppearanceScreen & Meta da amostra
        ProfileRowCard(
            title = "Liva",
            subtitle = "Representação ${if (appearance.livaVariant == LivaVariant.TWO_D) "2D" else "3D"} · Tema ${appearance.theme.label}",
            enabled = !busy,
            onClick = onOpenAppearance,
            icon = { PersonGlyph(color = tokens.accent, modifier = Modifier.size(20.dp)) },
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = AcclivitasDimens.ButtonShape,
            color = tokens.surface,
            border = BorderStroke(1.dp, tokens.line),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tokens.soft,
                    modifier = Modifier.size(36.dp),
                ) {
                    BoxWithIconCenter { FlagGlyph(color = tokens.accent, modifier = Modifier.size(20.dp)) }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (curriculum == null) "Meta da amostra" else "Progresso na trilha",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight(750),
                        color = tokens.ink,
                    )
                    Text(
                        text = if (curriculum == null) "$periodLessonProgress/1 lição · fixa nesta amostra" else "$sampleLessonGoalProgress/$totalLessons lições",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.muted,
                    )
                }
            }
        }

        // Language progress section matching HTML hierarchy
        Text(
            text = "Progresso por idioma",
            style = MaterialTheme.typography.headlineMedium,
            color = tokens.ink,
        )
        Text(
            text = "Modo ${profileModeLabel(snapshot.budget.profile)}",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.muted,
        )

        Surface(
            onClick = onOpenLanguages,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            shape = AcclivitasDimens.CardShape,
            color = tokens.surface,
            border = BorderStroke(1.dp, tokens.line),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LanguageFlag(languageCode = course?.language ?: "en")
                    Text(
                        text = course?.label ?: "Inglês",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight(750),
                        color = tokens.ink,
                        modifier = Modifier.weight(1f),
                    )
                    ChevronRightGlyph(color = tokens.muted, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = if (course != null) "$sampleLessonGoalProgress de $totalLessons lições" else when {
                        lessonCompleted -> "1 de 1 lição"
                        activeLessonSession != null ->
                            "0 de 1 lição · ${activeLessonSession.answers.size}/${activeLessonSession.items.size} atividades"
                        else -> "0 de 1 lição"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.muted,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(tokens.soft),
                ) {
                    if (lessonProgressFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(lessonProgressFraction)
                                .height(6.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (lessonCompleted) tokens.good else tokens.accent),
                        )
                    }
                }
            }
        }

        // Secondary local controls & history below language progress
        ProfileRowCard(
            title = if (snapshot.isSimulatedMonitor) "Modo e controle simulado" else "Modo e controle nativo",
            subtitle = "Modo ${profileModeLabel(snapshot.budget.profile)} · Saldo ${formatClockTime(snapshot.budget.remainingMs)}",
            enabled = !busy,
            onClick = onOpenBalanceManagement,
            icon = { ClockGlyph(color = tokens.accent, modifier = Modifier.size(20.dp)) },
        )

        ExpandableDetails(
            summary = "Histórico local (${recentSessions.size})",
            accentColor = tokens.accent,
            textColor = tokens.ink,
        ) {
            if (fontScale >= 1.7f) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(
                        value = completedSessions.size.toString(),
                        label = "Sessões concluídas",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    StatTile(
                        value = if (totalGrantedMs > 0L) formatGrantDuration(totalGrantedMs) else "0 s",
                        label = "Tempo conquistado",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatTile(
                        value = completedSessions.size.toString(),
                        label = "Sessões concluídas",
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        value = if (totalGrantedMs > 0L) formatGrantDuration(totalGrantedMs) else "0 s",
                        label = "Tempo conquistado",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (recentSessions.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = AcclivitasDimens.ButtonShape,
                    color = tokens.soft,
                    border = BorderStroke(1.dp, tokens.line),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LivaArtwork(pose = LivaPose.THINK, modifier = Modifier.size(64.dp))
                        Text(
                            text = "Nenhuma sessão ainda",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.ink,
                        )
                        Text(
                            text = "Conclua uma lição ou revisão para registrar seu histórico local.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.muted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentSessions.forEach { session ->
                        HistorySessionRow(session = session)
                    }
                }
            }
        }

        ExpandableDetails(
            summary = "Privacidade e sobre esta versão",
            accentColor = tokens.accent,
            textColor = tokens.ink,
        ) {
            Text(
                text = "Dados guardados apenas neste aparelho, sem conta online ou telemetria externa.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
            )
            Text(
                text = if (curriculum != null) {
                    "Sete idiomas disponíveis offline, com progresso por versão. Conteúdo em revisão editorial. O estudo não depende de ativar o controle de redes."
                } else if (snapshot.isSimulatedMonitor) {
                    "Protótipo focado na amostra offline de Inglês A1 (Lição 1 e Revisão) com controle simulado local (${accessDecisionLabel(snapshot.accessDecision, isSimulated = true)}); trilha completa multi-idiomas e permissões de sistema ainda não fazem parte desta versão."
                } else {
                    "Protótipo focado na amostra offline de Inglês A1 (Lição 1 e Revisão) com controle nativo observado (${accessDecisionLabel(snapshot.accessDecision, isSimulated = false)})."
                },
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
            )
        }
    }
}

@Composable
private fun BoxWithIconCenter(content: @Composable () -> Unit) {
    Box(contentAlignment = Alignment.Center) {
        content()
    }
}

@Composable
private fun ProfileRowCard(
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
        shape = AcclivitasDimens.ButtonShape,
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.line),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tokens.soft,
                modifier = Modifier.size(36.dp),
            ) {
                BoxWithIconCenter(icon)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight(750),
                    color = tokens.ink,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.muted,
                )
            }
            ChevronRightGlyph(color = tokens.muted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAcclivitasTokens.current
    Surface(
        modifier = modifier,
        shape = AcclivitasDimens.ButtonShape,
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.line),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = tokens.ink,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
            )
        }
    }
}

@Composable
private fun HistorySessionRow(session: StudySession) {
    val tokens = LocalAcclivitasTokens.current
    val sourceLabel = if (session.courseId != PrototypeSampleCatalog.COURSE_ID) {
        "${session.language?.uppercase() ?: "Estudo"} · ${session.items.firstOrNull()?.topic ?: session.sourceKind}"
    } else when (session.sourceKind) {
        "REVIEW" -> "Revisão · Cumprimentos iniciais"
        else -> "Lição 1 · Cumprimentos iniciais"
    }
    val statusText = if (session.isCompleted) {
        val scorePart = "${session.score ?: 0}/${session.items.size} acertos"
        val grantPart = if (session.grantedMs > 0L) " · +${formatGrantDuration(session.grantedMs)}" else ""
        "$scorePart$grantPart"
    } else {
        "Em andamento · ${session.answers.size}/${session.items.size} respondidas"
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AcclivitasDimens.ButtonShape,
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.line),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = sourceLabel,
                style = MaterialTheme.typography.titleMedium,
                color = tokens.ink,
                fontWeight = FontWeight(650),
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
            )
        }
    }
}
