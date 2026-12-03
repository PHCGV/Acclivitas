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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.data.PrototypeSampleCatalog
import br.com.acclivitas.prototype.shared.data.StudySnapshot
import br.com.acclivitas.prototype.shared.presentation.countSampleLessonGoalProgress

@Composable
internal fun LanguagesScreen(
    snapshot: StudySnapshot,
    busy: Boolean,
    actionError: String?,
    onRetryActionError: (() -> Unit)?,
    onDismissActionError: () -> Unit,
    onContinueStudy: () -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current
    val fontScale = LocalDensity.current.fontScale
    val activeLessonSession = snapshot.activeSession?.takeIf {
        !it.isResultReady && it.sourceKind == "LESSON"
    }
    val completed = countSampleLessonGoalProgress(snapshot) == 1
    val progressFraction = when {
        completed -> 1f
        activeLessonSession != null ->
            (activeLessonSession.answers.size.toFloat() / activeLessonSession.items.size.coerceAtLeast(1).toFloat())
                .coerceIn(0f, 1f)
        else -> 0f
    }

    PageScrollContainer(applySafeDrawingPadding = false) {
        Text(
            text = "Idiomas",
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

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = AcclivitasDimens.ButtonShape,
            color = tokens.soft,
            border = BorderStroke(1.dp, tokens.accent),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LanguageFlag(languageCode = "en")
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Inglês · A1",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight(750),
                        color = tokens.ink,
                    )
                    Text(
                        text = "Selecionado · Amostra offline disponível",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted,
                    )
                }
                CheckGlyph(color = tokens.accent, modifier = Modifier.size(20.dp))
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = AcclivitasDimens.CardShape,
            color = tokens.surface,
            border = BorderStroke(1.dp, tokens.line),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val lessonStatusText = when {
                    completed -> "Concluída no modo ${profileModeLabel(snapshot.budget.profile)}"
                    activeLessonSession != null ->
                        "${activeLessonSession.answers.size}/${activeLessonSession.items.size} atividades respondidas"
                    else -> "5 atividades · Estudo offline"
                }
                val lessonStatusColor = if (completed) tokens.good else tokens.muted

                if (fontScale >= 1.5f) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Lição 1",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.accent,
                            )
                            LivaArtwork(
                                pose = if (completed) LivaPose.CORRECT else LivaPose.GUIDE,
                                modifier = Modifier.size(44.dp),
                            )
                        }
                        Text(
                            text = PrototypeSampleCatalog.defaultLesson.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.ink,
                        )
                        Text(
                            text = lessonStatusText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = lessonStatusColor,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Lição 1",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.accent,
                            )
                            Text(
                                text = PrototypeSampleCatalog.defaultLesson.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = tokens.ink,
                            )
                            Text(
                                text = lessonStatusText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = lessonStatusColor,
                            )
                        }
                        LivaArtwork(
                            pose = if (completed) LivaPose.CORRECT else LivaPose.GUIDE,
                            modifier = Modifier.size(64.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(tokens.soft),
                ) {
                    if (progressFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .height(6.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (completed) tokens.good else tokens.accent),
                        )
                    }
                }

                Button(
                    onClick = onContinueStudy,
                    enabled = !busy,
                    shape = AcclivitasDimens.ButtonShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = AcclivitasDimens.MinTouchTarget),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accent,
                        contentColor = tokens.onAccent,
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
                        ArrowRightGlyph(color = tokens.onAccent)
                    }
                }
            }
        }

        Text(
            text = "Amostra offline · Inglês A1 (Lição 1).",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.muted,
        )
    }
}
