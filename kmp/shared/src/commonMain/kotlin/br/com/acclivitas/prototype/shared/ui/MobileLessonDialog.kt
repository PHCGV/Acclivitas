package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** A tooltip inside a dialog gets the same outside-touch and back rules as the lesson. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MobileLessonDialog(onDismissRequest: () -> Unit, title: @Composable () -> Unit,
    text: @Composable () -> Unit, confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null) {
    val tooltips = remember { MobileTooltipState() }
    BasicAlertDialog(onDismissRequest = { if (tooltips.active != null) tooltips.active = null else onDismissRequest() }) {
        MobileTooltipHost(tooltips) {
            Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    ProvideTextStyle(MaterialTheme.typography.headlineSmall) { title() }
                    ProvideTextStyle(MaterialTheme.typography.bodyMedium) { text() }
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        dismissButton?.invoke()
                        confirmButton()
                    }
                }
            }
        }
    }
}
