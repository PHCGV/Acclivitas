package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.data.StudySnapshot
import br.com.acclivitas.prototype.shared.monitor.MonitorAuthorization
import br.com.acclivitas.prototype.shared.monitor.NativeAuthorizationStatus
import br.com.acclivitas.prototype.shared.monitor.SelectableApp
import br.com.pausa.core.AccessDecision
import br.com.pausa.core.FocusWindow
import br.com.pausa.core.Profile
import br.com.pausa.core.monitor.ObservedUsageCursor

private val SimulatedSampleApps = listOf(
    "com.example.social" to "Rede social (simulada)",
    "com.example.video" to "Vídeos curtos (simulado)",
)

internal enum class BalanceSubPanel {
    ROOT,
    APPS,
    FOCUS,
    DIAGNOSTICS,
}

@Composable
internal fun BalanceManagementScreen(
    snapshot: StudySnapshot,
    busy: Boolean,
    actionError: String?,
    lastConsumeNote: String?,
    onRetryActionError: (() -> Unit)?,
    onDismissActionError: () -> Unit,
    onBack: () -> Unit,
    onChangeProfile: (Profile) -> Unit,
    onToggleSimulationActive: (Boolean) -> Unit,
    onToggleSelectedApp: (String) -> Unit,
    onConsumeSimulatedTime: (String) -> Unit,
    onSaveFocusWindow: (FocusWindow) -> Unit,
    onStartStudyFromSimulatedPause: (String) -> Unit,
    insideShell: Boolean = true,
    monitorAuthorization: MonitorAuthorization = MonitorAuthorization.Simulated,
    selectableApps: List<SelectableApp> = emptyList(),
    onOpenAuthorizationSettings: (() -> Unit)? = null,
    onRefreshAuthorization: (() -> Unit)? = null,
) {
    val tokens = LocalAcclivitasTokens.current
    val fontScale = LocalDensity.current.fontScale
    val budget = snapshot.budget
    val isSimulated = snapshot.isSimulatedMonitor
    val policyActive = if (isSimulated) {
        snapshot.settings.simulatedPolicy.active
    } else {
        snapshot.settings.nativePolicy?.active ?: false
    }
    val selectedApps = if (isSimulated) {
        snapshot.settings.simulatedPolicy.selectedApps
    } else {
        snapshot.settings.nativePolicy?.selectedApps ?: emptySet()
    }
    val focusWindow = if (isSimulated) {
        snapshot.settings.simulatedPolicy.focusWindow
    } else {
        snapshot.settings.nativePolicy?.focusWindow ?: snapshot.settings.simulatedPolicy.focusWindow
    }
    val hasOpaqueAppleTokens = !isSimulated && (snapshot.settings.nativePolicy?.opaqueSelectionCount ?: 0) > 0
    val hasSelection = selectedApps.isNotEmpty() || hasOpaqueAppleTokens
    var subPanel by rememberSaveable { mutableStateOf(BalanceSubPanel.ROOT) }

    SystemBackHandler(enabled = !busy) {
        if (subPanel != BalanceSubPanel.ROOT) {
            subPanel = BalanceSubPanel.ROOT
        } else {
            onBack()
        }
    }

    val headerTitle = when (subPanel) {
        BalanceSubPanel.ROOT -> "Redes"
        BalanceSubPanel.APPS -> "Aplicativos"
        BalanceSubPanel.FOCUS -> "Horário de foco"
        BalanceSubPanel.DIAGNOSTICS -> "Diagnóstico"
    }

    PageScrollContainer(applySafeDrawingPadding = !insideShell) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BackIconButton(
                onClick = {
                    if (subPanel != BalanceSubPanel.ROOT) {
                        subPanel = BalanceSubPanel.ROOT
                    } else {
                        onBack()
                    }
                },
                tint = tokens.ink,
            )
            Text(
                text = headerTitle,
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

        when (subPanel) {
            BalanceSubPanel.ROOT -> {
                BalanceSummaryCard(
                    remainingMs = budget.remainingMs,
                    rewardCount = budget.rewardCount,
                    profile = budget.profile,
                    normalQuotaMinutes = snapshot.settings.normalQuotaMinutes,
                    decision = snapshot.accessDecision,
                    isSimulated = isSimulated,
                    fontScale = fontScale,
                )

                ProfileSegmentedSelector(
                    activeProfile = budget.profile,
                    busy = busy,
                    onChangeProfile = onChangeProfile,
                )

                Text(
                    text = if (isSimulated) {
                        if (budget.profile == Profile.DEMO) {
                            "Demonstração (simulado): 60 s iniciais, +30 s por aprovação, até 6 bônus por ciclo."
                        } else {
                            "Normal (simulado): ${snapshot.settings.normalQuotaMinutes} min por período, +5 min por aprovação, até 6 bônus."
                        }
                    } else {
                        if (budget.profile == Profile.DEMO) {
                            "Demonstração: 60 s iniciais, +30 s por aprovação, até 6 bônus por ciclo."
                        } else {
                            "Normal: ${snapshot.settings.normalQuotaMinutes} min por período, +5 min por aprovação, até 6 bônus."
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted,
                )

                if (!isSimulated) {
                    NativeAuthorizationCard(
                        authorization = monitorAuthorization,
                        busy = busy,
                        onOpenSettings = onOpenAuthorizationSettings,
                        onRefresh = onRefreshAuthorization,
                    )
                }

                Button(
                    onClick = {
                        when {
                            policyActive -> onToggleSimulationActive(false)
                            hasSelection -> onToggleSimulationActive(true)
                            else -> subPanel = BalanceSubPanel.APPS
                        }
                    },
                    enabled = !busy,
                    shape = AcclivitasDimens.ButtonShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = AcclivitasDimens.MinTouchTarget),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val simSuffix = if (isSimulated) " (simulado)" else ""
                        when {
                            policyActive -> {
                                PauseGlyph(color = tokens.onAccent, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Pausar controle$simSuffix",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                            hasSelection -> {
                                CheckGlyph(color = tokens.onAccent, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (isSimulated) "Ativar controle (simulado)" else "Ativar controle",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                            else -> {
                                TuneGlyph(color = tokens.onAccent, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Configurar acesso$simSuffix",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }

                BalanceNavigationRow(
                    title = "Aplicativos",
                    subtitle = when {
                        hasOpaqueAppleTokens -> "${snapshot.settings.nativePolicy?.opaqueSelectionCount ?: 0} selecionados (Apple)"
                        selectedApps.isEmpty() -> "Escolha ao menos um"
                        else -> "${selectedApps.size} selecionados"
                    },
                    enabled = !busy,
                    onClick = { subPanel = BalanceSubPanel.APPS },
                    icon = { DecksGlyph(color = tokens.accent, modifier = Modifier.size(20.dp)) },
                )

                BalanceNavigationRow(
                    title = "Horário de foco",
                    subtitle = if (focusWindow.enabled) {
                        "Ativo · ${formatMinuteOfDay(focusWindow.startMinute)}–${formatMinuteOfDay(focusWindow.endMinute)}"
                    } else {
                        if (isSimulated) "Desativado (simulado)" else "Desativado"
                    },
                    enabled = !busy,
                    onClick = { subPanel = BalanceSubPanel.FOCUS },
                    icon = { FlagGlyph(color = tokens.accent, modifier = Modifier.size(20.dp)) },
                )

                BalanceNavigationRow(
                    title = "Diagnóstico",
                    subtitle = if (isSimulated) {
                        "Testar consumo e retorno (simulado)"
                    } else {
                        "Estado observado e permissões"
                    },
                    enabled = !busy,
                    onClick = { subPanel = BalanceSubPanel.DIAGNOSTICS },
                    icon = { TuneGlyph(color = tokens.accent, modifier = Modifier.size(20.dp)) },
                )
            }

            BalanceSubPanel.APPS -> {
                BalanceAppsPanel(
                    isSimulated = isSimulated,
                    selectableApps = selectableApps,
                    selectedApps = selectedApps,
                    policyActive = policyActive,
                    busy = busy,
                    onToggleSelectedApp = onToggleSelectedApp,
                    onTogglePolicyActive = onToggleSimulationActive,
                    onRefreshApps = onRefreshAuthorization,
                )
            }

            BalanceSubPanel.FOCUS -> {
                FocusWindowCard(
                    isSimulated = isSimulated,
                    currentFocus = focusWindow,
                    busy = busy,
                    onSaveFocusWindow = onSaveFocusWindow,
                )
            }

            BalanceSubPanel.DIAGNOSTICS -> {
                BalanceDiagnosticsPanel(
                    isSimulated = isSimulated,
                    remainingMs = budget.remainingMs,
                    decision = snapshot.accessDecision,
                    selectedApps = selectedApps,
                    lastConsumeNote = lastConsumeNote,
                    monitorAuthorization = monitorAuthorization,
                    observerCursor = snapshot.observerCursor,
                    busy = busy,
                    onConsumeSimulatedTime = onConsumeSimulatedTime,
                    onStartStudyFromSimulatedPause = onStartStudyFromSimulatedPause,
                    onRefreshAuthorization = onRefreshAuthorization,
                )
            }
        }
    }
}

@Composable
private fun BalanceSummaryCard(
    remainingMs: Long,
    rewardCount: Int,
    profile: Profile,
    normalQuotaMinutes: Int,
    decision: AccessDecision,
    isSimulated: Boolean,
    fontScale: Float,
) {
    val tokens = LocalAcclivitasTokens.current
    val statusDotColor = when (decision) {
        AccessDecision.ALLOWED -> tokens.good
        AccessDecision.FOCUS -> tokens.accent
        AccessDecision.EXHAUSTED -> tokens.error
        AccessDecision.PAUSED, AccessDecision.UNSELECTED -> tokens.muted
    }
    val referenceCapacityMs = if (profile == Profile.DEMO) {
        maxOf(60_000L, remainingMs)
    } else {
        maxOf(normalQuotaMinutes.toLong() * 60_000L, remainingMs, 60_000L)
    }
    val progressFraction = if (remainingMs <= 0L) {
        0f
    } else {
        (remainingMs.toFloat() / referenceCapacityMs.toFloat()).coerceIn(0.05f, 1f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AcclivitasDimens.CardShape,
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.line),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ClockGlyph(color = tokens.accent, modifier = Modifier.size(18.dp))
                Text(
                    text = "Saldo de redes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight(750),
                    color = tokens.ink,
                )
            }
            Text(
                text = formatClockTime(remainingMs),
                style = if (fontScale >= 1.5f) {
                    MaterialTheme.typography.displaySmall
                } else {
                    MaterialTheme.typography.displayMedium
                },
                color = tokens.ink,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusDotColor),
                    )
                    Text(
                        text = accessDecisionLabel(decision, isSimulated = isSimulated),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight(650),
                        color = tokens.muted,
                    )
                }
                Text(
                    text = "$rewardCount/6 bônus",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.muted,
                )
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
                            .background(tokens.accent),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileSegmentedSelector(
    activeProfile: Profile,
    busy: Boolean,
    onChangeProfile: (Profile) -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AcclivitasDimens.ButtonShape,
        color = tokens.soft,
        border = BorderStroke(1.dp, tokens.line),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Profile.entries.forEach { profile ->
                val isSelected = activeProfile == profile
                Surface(
                    color = if (isSelected) tokens.surface else tokens.soft,
                    contentColor = if (isSelected) tokens.accent else tokens.muted,
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = if (isSelected) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = AcclivitasDimens.MinTouchTarget)
                        .clip(RoundedCornerShape(16.dp))
                        .selectable(
                            selected = isSelected,
                            enabled = !busy,
                            role = Role.Tab,
                            onClick = { if (!isSelected) onChangeProfile(profile) },
                        )
                        .semantics { this.selected = isSelected },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = profileModeLabel(profile),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight(750) else FontWeight(650),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceNavigationRow(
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
        contentColor = tokens.ink,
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
                Box(contentAlignment = Alignment.Center) {
                    icon()
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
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
private fun NativeAuthorizationCard(
    authorization: MonitorAuthorization,
    busy: Boolean,
    onOpenSettings: (() -> Unit)?,
    onRefresh: (() -> Unit)?,
) {
    val tokens = LocalAcclivitasTokens.current
    val (title, description, badgeColor) = when (authorization) {
        MonitorAuthorization.Simulated -> Triple(
            "Modo simulado",
            "Autorização nativa não solicitada.",
            tokens.muted,
        )
        is MonitorAuthorization.Native -> when (authorization.status) {
            NativeAuthorizationStatus.CONNECTED -> Triple(
                "Serviço conectado",
                "Observação ativa no sistema. O retorno continua sujeito ao saldo e horário de foco.",
                tokens.good,
            )
            NativeAuthorizationStatus.ENABLED_DISCONNECTED -> Triple(
                "Habilitado, aguardando conexão",
                "A permissão consta nas configurações, mas o serviço ainda não está conectado.",
                tokens.reward,
            )
            NativeAuthorizationStatus.DISABLED -> Triple(
                "Permissão desativada",
                "Ative o serviço de acessibilidade nas configurações para observar e restringir os apps selecionados.",
                tokens.error,
            )
            NativeAuthorizationStatus.UNAVAILABLE -> Triple(
                "Controle indisponível",
                "O serviço do sistema não está disponível neste ambiente. O estudo permanece acessível.",
                tokens.error,
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = tokens.soft,
        border = BorderStroke(1.dp, tokens.line),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight(750),
                color = badgeColor,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
            )
            if (onOpenSettings != null) {
                OutlinedButton(
                    onClick = onOpenSettings,
                    enabled = !busy,
                    shape = AcclivitasDimens.ButtonShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("Abrir configurações do sistema")
                }
            }
            if (onRefresh != null) {
                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !busy,
                    shape = AcclivitasDimens.ButtonShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("Verificar permissão")
                }
            }
        }
    }
}

@Composable
private fun BalanceAppsPanel(
    isSimulated: Boolean,
    selectableApps: List<SelectableApp>,
    selectedApps: Set<String>,
    policyActive: Boolean,
    busy: Boolean,
    onToggleSelectedApp: (String) -> Unit,
    onTogglePolicyActive: (Boolean) -> Unit,
    onRefreshApps: (() -> Unit)?,
) {
    val tokens = LocalAcclivitasTokens.current
    val appsToDisplay = if (isSimulated) {
        SimulatedSampleApps.map { (id, label) -> SelectableApp(id = id, label = label, isLaunchable = false) }
    } else {
        selectableApps
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.line),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = if (isSimulated) "Aplicativos simulados" else "Aplicativos instalados",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight(750),
            )
            Text(
                text = if (isSimulated) {
                    "Escolha aplicativos de exemplo apenas para esta simulação local. Nenhum app instalado no aparelho é inspecionado."
                } else {
                    "Selecione quais aplicativos instalados serão acompanhados e restritos quando o saldo zerar."
                },
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
            )
            if (!isSimulated && onRefreshApps != null) {
                OutlinedButton(
                    onClick = onRefreshApps,
                    enabled = !busy,
                    shape = AcclivitasDimens.ButtonShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("Atualizar lista de aplicativos")
                }
            }
            if (appsToDisplay.isEmpty()) {
                Text(
                    text = "Nenhum aplicativo elegível encontrado neste ambiente.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.muted,
                )
            }
            appsToDisplay.forEach { app ->
                val selected = app.id in selectedApps
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = selected,
                            enabled = !busy,
                            role = Role.Checkbox,
                            onValueChange = { onToggleSelectedApp(app.id) },
                        )
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Checkbox(checked = selected, onCheckedChange = null, enabled = !busy)
                    app.icon?.let { icon ->
                        Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(36.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = app.label, style = MaterialTheme.typography.bodyLarge)
                        Text(text = app.id, style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                    }
                }
            }
            Button(
                onClick = { onTogglePolicyActive(!policyActive) },
                enabled = !busy && (policyActive || selectedApps.isNotEmpty()),
                shape = AcclivitasDimens.ButtonShape,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(
                    when {
                        policyActive && isSimulated -> "Pausar controle (simulado)"
                        policyActive -> "Pausar controle"
                        isSimulated -> "Ativar controle simulado"
                        else -> "Ativar controle"
                    },
                )
            }
            if (!policyActive && selectedApps.isEmpty()) {
                Text(
                    text = if (isSimulated) {
                        "Selecione ao menos um aplicativo simulado para ativar."
                    } else {
                        "Selecione ao menos um aplicativo para ativar."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted,
                )
            }
        }
    }
}

@Composable
private fun BalanceDiagnosticsPanel(
    isSimulated: Boolean,
    remainingMs: Long,
    decision: AccessDecision,
    selectedApps: Set<String>,
    lastConsumeNote: String?,
    monitorAuthorization: MonitorAuthorization,
    observerCursor: ObservedUsageCursor?,
    busy: Boolean,
    onConsumeSimulatedTime: (String) -> Unit,
    onStartStudyFromSimulatedPause: (String) -> Unit,
    onRefreshAuthorization: (() -> Unit)?,
) {
    val tokens = LocalAcclivitasTokens.current
    val targetApp = selectedApps.firstOrNull()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = tokens.soft,
        contentColor = tokens.ink,
        border = BorderStroke(1.dp, tokens.line),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = if (isSimulated) "Controle simulado (SIMULATED)" else "Controle nativo observado",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight(750),
            )
            Text(
                text = if (isSimulated) {
                    "Esta tela controla apenas a política simulada local do protótipo. Nenhuma permissão real de Acessibilidade ou Tempo de Uso é solicitada."
                } else {
                    "Estado observado: $monitorAuthorization. Saldo e restrições seguem a decisão transacional do repositório."
                },
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.line),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = formatClockTime(remainingMs),
                style = MaterialTheme.typography.headlineMedium,
                color = tokens.ink,
            )
            Text(
                text = accessDecisionLabel(decision, isSimulated = isSimulated),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight(650),
                color = tokens.accent,
            )

            if (isSimulated) {
                OutlinedButton(
                    onClick = { if (targetApp != null) onConsumeSimulatedTime(targetApp) },
                    enabled = !busy && targetApp != null,
                    shape = AcclivitasDimens.ButtonShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("Simular uso de 15s na rede")
                }

                if (targetApp == null) {
                    Text(
                        text = "Selecione ao menos um aplicativo simulado em Aplicativos para testar consumo ou retorno.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted,
                    )
                }

                if (lastConsumeNote != null) {
                    Text(
                        text = lastConsumeNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted,
                    )
                }

                if (targetApp != null) {
                    Button(
                        onClick = { onStartStudyFromSimulatedPause(targetApp) },
                        enabled = !busy,
                        shape = AcclivitasDimens.ButtonShape,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text("Simular estudo a partir de pausa ($targetApp)")
                    }
                }
            } else {
                Text(
                    text = if (observerCursor != null) {
                        "Cursor persistido: epoch ${observerCursor.observerEpoch}, seq ${observerCursor.lastSequence}"
                    } else {
                        "Cursor persistido: nenhuma sessão de observação conectada ainda."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted,
                )
                if (onRefreshAuthorization != null) {
                    OutlinedButton(
                        onClick = onRefreshAuthorization,
                        enabled = !busy,
                        shape = AcclivitasDimens.ButtonShape,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text("Atualizar estado observado")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusWindowCard(
    isSimulated: Boolean,
    currentFocus: FocusWindow,
    busy: Boolean,
    onSaveFocusWindow: (FocusWindow) -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current
    var enabled by rememberSaveable(currentFocus.enabled) { mutableStateOf(currentFocus.enabled) }
    var startMinute by rememberSaveable(currentFocus.startMinute) { mutableIntStateOf(currentFocus.startMinute) }
    var endMinute by rememberSaveable(currentFocus.endMinute) { mutableIntStateOf(currentFocus.endMinute) }

    val presets = listOf(
        Triple("09:00–10:00", 9 * 60, 10 * 60),
        Triple("14:00–15:00", 14 * 60, 15 * 60),
        Triple("22:00–07:00", 22 * 60, 7 * 60),
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.line),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isSimulated) "Horário de foco (simulado)" else "Horário de foco",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight(750),
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    enabled = !busy,
                    modifier = Modifier.semantics { contentDescription = "Ativar horário de foco" },
                )
            }
            Text(
                text = if (isSimulated) {
                    "Durante o foco ativo, o acesso simulado é restrito e o saldo é preservado (mínimo 15 minutos)."
                } else {
                    "Durante o foco ativo, os aplicativos selecionados ficam restritos e o saldo é preservado (mínimo 15 minutos)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.forEach { (label, s, e) ->
                    FilterChip(
                        selected = startMinute == s && endMinute == e,
                        onClick = {
                            startMinute = s
                            endMinute = e
                        },
                        enabled = !busy,
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = { Text(label) },
                    )
                }
            }
            Text(
                text = "Selecionado: ${formatMinuteOfDay(startMinute)}–${formatMinuteOfDay(endMinute)}",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
            )
            Button(
                onClick = {
                    onSaveFocusWindow(FocusWindow.create(enabled = enabled, startMinute = startMinute, endMinute = endMinute))
                },
                enabled = !busy,
                shape = AcclivitasDimens.ButtonShape,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Salvar horário de foco")
            }
        }
    }
}
