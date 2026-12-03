package br.com.acclivitas.prototype.shared.ui

import androidx.compose.runtime.Composable

@Composable
internal actual fun SystemBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    // iOS does not provide a system back dispatcher in ComposeUIViewController; visible back/options controls remain active.
}
