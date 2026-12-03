package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.presentation.MobileRewardPreview

@Composable
internal fun LessonRewardBadge(preview: MobileRewardPreview) {
    val tokens = LocalAcclivitasTokens.current
    val duration = if (preview.amountMs % 60_000L == 0L) "${preview.amountMs / 60_000} min" else "${preview.amountMs / 1000} s"
    TooltipControl(title = null, meaning = preview.detail) { modifier, toggle ->
        TextButton(onClick = toggle, modifier = modifier.heightIn(min = 48.dp).semantics {
            contentDescription = "Condição do tempo da lição"
        }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ClockGlyph(tokens.accent, Modifier.size(22.dp))
                Text(if (preview.amountMs <= 0) "Sem bônus" else if (preview.alreadyGranted) "$duration ✓" else "+$duration")
            }
        }
    }
}
