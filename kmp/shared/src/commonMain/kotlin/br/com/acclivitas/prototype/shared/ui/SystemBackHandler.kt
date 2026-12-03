package br.com.acclivitas.prototype.shared.ui

import androidx.compose.runtime.Composable

@Composable
internal expect fun SystemBackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit,
)
