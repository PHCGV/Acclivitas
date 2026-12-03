package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.data.RecordedAnswer
import br.com.acclivitas.prototype.shared.data.ReturnOutcome
import br.com.acclivitas.prototype.shared.data.StudySession
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudyItem

@Composable
internal fun ResultScreen(
    session: StudySession,
    busy: Boolean,
    actionError: String?,
    claimOutcome: ReturnOutcome?,
    onRetryActionError: (() -> Unit)?,
    onDismissActionError: () -> Unit,
    onClaimReturn: () -> Unit,
    onOpenReviewAnswers: () -> Unit,
    onBackToHome: () -> Unit,
    isSimulatedMonitor: Boolean = true,
    backendLabel: String = "SIMULATED",
    animateReward: Boolean = false, onClockConsumed: ((String) -> Unit)? = null,
) {
    val tokens = LocalAcclivitasTokens.current
    val mobile = session.sourceKind in listOf("LESSON", "REVIEW") && br.com.pausa.core.StudyCourse.entries.any { it.id == session.courseId }
    val topInk = if (mobile) tokens.ink else tokens.studyOnBlue
    val topMuted = if (mobile) tokens.muted else tokens.studyBlueSoft
    val fontScale = LocalDensity.current.fontScale
    val score = session.score ?: 0
    val total = session.items.size
    val selfRated = session.evaluationMode == br.com.pausa.core.EvaluationMode.SELF
    val resultPose = when {
        score >= 4 -> LivaPose.CELEBRATE
        score >= 3 -> LivaPose.GUIDE
        else -> LivaPose.THINK
    }

    SystemBackHandler(enabled = !busy, onBack = onBackToHome)

    StudyBlueSurfaceScaffold(
        mobileLayout = mobile,
        actionError = actionError,
        onRetryActionError = onRetryActionError,
        onDismissActionError = onDismissActionError,
        topContent = {
            Text(
                text = "Sessão concluída",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight(650),
                color = topInk,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 132.dp)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
            ) {
                LivaArtwork(
                    pose = resultPose,
                    modifier = Modifier.size(if (fontScale >= 1.5f) 88.dp else 118.dp),
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$score/$total",
                        style = if (fontScale >= 1.5f) {
                            MaterialTheme.typography.displaySmall
                        } else {
                            MaterialTheme.typography.displayLarge
                        },
                        color = topInk,
                    )
                    Text(
                        text = if (selfRated) "cards lembrados" else "acertos",
                        style = MaterialTheme.typography.labelLarge,
                        color = topMuted,
                    )
                }
            }
        },
        bottomContent = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = if (session.grantedMs > 0L) tokens.rewardBg else tokens.soft,
                contentColor = if (session.grantedMs > 0L) tokens.reward else tokens.ink,
                border = BorderStroke(1.dp, tokens.line),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.surface,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (session.grantedMs > 0L) MobileRewardClock("${session.id}:${session.grantedMs}", animateReward,
                                Modifier.size(36.dp), onPlaybackConsumed = onClockConsumed)
                            else ClockGlyph(color = tokens.muted, modifier = Modifier.size(20.dp))
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (session.grantedMs > 0L) {
                                "+${formatShortDurationLabel(session.grantedMs)} para redes"
                            } else {
                                "Nenhum tempo concedido"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight(750),
                        )
                        Text(
                            text = if (session.grantedMs > 0L) {
                                "+${formatGrantDuration(session.grantedMs)} concedidos ao saldo · ${profileModeLabel(session.profile)}"
                            } else {
                                session.bonusIneligibleReason ?: "Esta sessão não concedeu bônus."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (session.grantedMs > 0L) tokens.reward else tokens.muted,
                        )
                    }
                }
            }

            if (session.originAppId != null) {
                val isSimulated = claimOutcome?.isSimulated ?: isSimulatedMonitor
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = tokens.surface,
                    border = BorderStroke(1.dp, tokens.line),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (isSimulated) "Monitor: SIMULATED" else "Monitor: ${backendLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.accent,
                        )
                        val outcomeMessage = when {
                            claimOutcome != null -> formatReturnOutcome(claimOutcome)
                            session.returnHandled -> if (session.returnAuthorized) {
                                if (isSimulated) {
                                    "Autorização simulada registrada para ${session.originAppId} (apenas simulação; nenhum aplicativo real foi aberto)."
                                } else {
                                    session.returnMessage ?: "Retorno autorizado registrado para ${session.originAppId}."
                                }
                            } else {
                                session.returnMessage ?: "Retorno já encerrado."
                            }
                            else -> if (isSimulated) {
                                "Origem simulada associada: ${session.originAppId}. Toque em Concluir para verificar o retorno simulado."
                            } else {
                                "Origem associada: ${session.originAppId}. Toque em Concluir para validar e abrir o aplicativo."
                            }
                        }
                        Text(
                            text = outcomeMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.muted,
                        )
                    }
                }

                val alreadyClaimed = session.returnHandled || claimOutcome != null
                Button(
                    onClick = onClaimReturn,
                    enabled = !busy && !alreadyClaimed,
                    shape = AcclivitasDimens.ButtonShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Text(
                        text = if (alreadyClaimed) {
                            if (isSimulated) "Concluído (simulado)" else "Concluído"
                        } else {
                            "Concluir"
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                OutlinedButton(
                    onClick = onOpenReviewAnswers,
                    shape = AcclivitasDimens.ButtonShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Text(
                        text = "Ver respostas",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                TextButton(
                    onClick = onBackToHome,
                    shape = AcclivitasDimens.ButtonShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(
                        text = if (mobile) "Voltar à trilha" else "Voltar para Hoje",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                Button(
                    onClick = onBackToHome,
                    shape = AcclivitasDimens.ButtonShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArrowRightGlyph(color = tokens.onAccent, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (mobile) "Voltar à trilha" else "Voltar para Hoje",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                OutlinedButton(
                    onClick = onOpenReviewAnswers,
                    shape = AcclivitasDimens.ButtonShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Text(
                        text = "Ver respostas",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        },
    )
}

private fun formatShortDurationLabel(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    return if (safeMs >= 60_000L && safeMs % 60_000L == 0L) {
        "${safeMs / 60_000L} min"
    } else {
        "${(safeMs + 999L) / 1000L} s"
    }
}

private fun formatReturnOutcome(outcome: ReturnOutcome): String = if (outcome.authorized) {
    if (outcome.isSimulated) {
        "Retorno simulado autorizado para ${outcome.authorizedAppId ?: "rede"} (SIMULATED · nenhum aplicativo real foi aberto)."
    } else {
        outcome.message ?: "Retorno autorizado para ${outcome.authorizedAppId ?: "rede"}."
    }
} else {
    outcome.message ?: if (outcome.isSimulated) {
        "Retorno simulado não autorizado (${outcome.status.name})."
    } else {
        "Retorno não autorizado (${outcome.status.name})."
    }
}

@Composable
internal fun ReviewAnswersScreen(
    session: StudySession,
    onBackToResult: () -> Unit,
    onBackToHome: () -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current
    val answersByItemId = remember(session.answers) { session.answers.associateBy { it.itemId } }

    SystemBackHandler(enabled = true, onBack = onBackToResult)

    PageScrollContainer {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BackIconButton(onClick = onBackToResult, tint = tokens.ink)
            Text(
                text = "Respostas e explicações",
                style = MaterialTheme.typography.headlineMedium,
                color = tokens.ink,
                modifier = Modifier.weight(1f),
            )
        }

        session.items.forEachIndexed { index, item ->
            val recorded = answersByItemId[item.id]
            val positive = recorded?.correct == true
            val badgeBg = if (positive) tokens.goodBg else tokens.errorBg
            val badgeFg = if (positive) tokens.good else tokens.error

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = tokens.surface,
                border = BorderStroke(1.dp, tokens.line),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = badgeBg,
                            contentColor = badgeFg,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (positive) {
                                    CheckGlyph(color = badgeFg, modifier = Modifier.size(16.dp))
                                } else {
                                    CrossGlyph(color = badgeFg, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = recorded?.let { answerVerdictLabel(item, it) } ?: "Sem resposta",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                        Text(
                            text = "Questão ${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.muted,
                        )
                    }

                    Text(
                        text = item.prompt,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight(750),
                    )
                    Text(
                        text = "Sua resposta: ${formatAnswerText(item, recorded)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "Referência: ${item.reference}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight(650),
                    )
                    Text(
                        text = item.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted,
                    )
                }
            }
        }

        Button(
            onClick = onBackToResult,
            shape = AcclivitasDimens.ButtonShape,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
            Text(
                text = "Voltar ao resultado",
                style = MaterialTheme.typography.labelLarge,
            )
        }

        OutlinedButton(
            onClick = onBackToHome,
            shape = AcclivitasDimens.ButtonShape,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(
                text = "Ir para Hoje",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

private fun formatAnswerText(
    item: StudyItem,
    recorded: RecordedAnswer?,
): String {
    val answer = recorded?.answer ?: return "—"
    return when (answer) {
        is StudyAnswer.Choice -> item.options.getOrNull(answer.index) ?: "Opção ${answer.index + 1}"
        is StudyAnswer.Text -> answer.value
        is StudyAnswer.Spoken -> answer.transcript
        is StudyAnswer.SelfRating -> if (answer.remembered) "Lembrei" else "Não lembrei"
    }
}
