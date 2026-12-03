package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.presentation.AppearancePreferences
import br.com.acclivitas.prototype.shared.presentation.LivaVariant
import br.com.acclivitas.prototype.shared.presentation.ThemePreference

@Composable
internal fun AppearanceScreen(
    appearance: AppearancePreferences,
    busy: Boolean,
    actionError: String?,
    onRetryActionError: (() -> Unit)?,
    onDismissActionError: () -> Unit,
    onBack: () -> Unit,
    onSelectLivaVariant: (LivaVariant) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current

    SystemBackHandler(enabled = !busy, onBack = onBack)

    PageScrollContainer(applySafeDrawingPadding = true) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BackIconButton(onClick = onBack, tint = tokens.ink)
            Text(
                text = "Aparência",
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

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = AcclivitasDimens.CardShape,
            color = tokens.surface,
            border = BorderStroke(1.dp, tokens.line),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Liva",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight(750),
                            color = tokens.ink,
                        )
                        Text(
                            text = "Escolha a representação 2D ou 3D",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.muted,
                        )
                    }
                    LivaAvatarDisc(
                        pose = LivaPose.WAVE,
                        variant = appearance.livaVariant,
                        discSize = 48.dp,
                    )
                }
                SegmentedOptionRow(
                    options = LivaVariant.entries.map { it to it.label },
                    selectedOption = appearance.livaVariant,
                    onSelect = onSelectLivaVariant,
                )

                Text(
                    text = "Tema",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight(750),
                    color = tokens.ink,
                )
                SegmentedOptionRow(
                    options = ThemePreference.entries.map { it to it.label },
                    selectedOption = appearance.theme,
                    onSelect = onSelectTheme,
                )
            }
        }

        ExpandableDetails(summary = "Gestos da Liva") {
            var selectedPose by remember { mutableStateOf(LivaPose.WAVE) }
            var event by remember { mutableIntStateOf(0) }
            LivaArtwork(pose = selectedPose, modifier = Modifier.size(160.dp), eventKey = event)
            Text("O movimento acompanha as preferências de acessibilidade do sistema.", style = MaterialTheme.typography.bodySmall)
            LivaPose.entries.forEach { pose ->
                TextButton(onClick = { selectedPose = pose; event++ }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(pose.label)
                }
            }
        }

        Text(
            text = "Preferências visuais salvas localmente neste aparelho; não alteram sessões de estudo, rascunhos nem saldo.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.muted,
        )
    }
}

@Composable
private fun <T> SegmentedOptionRow(
    options: List<Pair<T, String>>,
    selectedOption: T,
    onSelect: (T) -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current
    val fontScale = LocalDensity.current.fontScale
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AcclivitasDimens.ButtonShape,
        color = tokens.soft,
        border = BorderStroke(1.dp, tokens.line),
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
        ) {
            val stackVertically = maxWidth / fontScale < 210.dp && options.size > 2
            if (stackVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    options.forEach { (value, label) ->
                        SegmentedButtonItem(
                            label = label,
                            isSelected = value == selectedOption,
                            onClick = { onSelect(value) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    options.forEach { (value, label) ->
                        SegmentedButtonItem(
                            label = label,
                            isSelected = value == selectedOption,
                            onClick = { onSelect(value) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentedButtonItem(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAcclivitasTokens.current
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = AcclivitasDimens.MinTouchTarget)
            .semantics {
                selected = isSelected
                role = Role.RadioButton
            },
        shape = RoundedCornerShape(17.dp),
        color = if (isSelected) tokens.surface else Color.Transparent,
        contentColor = if (isSelected) tokens.accent else tokens.muted,
        border = if (isSelected) BorderStroke(1.dp, tokens.line) else null,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isSelected) tokens.accent else tokens.muted,
                textAlign = TextAlign.Center,
            )
        }
    }
}
