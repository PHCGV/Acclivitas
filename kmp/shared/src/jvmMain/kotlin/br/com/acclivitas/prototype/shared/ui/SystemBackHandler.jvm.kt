package br.com.acclivitas.prototype.shared.ui

import androidx.compose.runtime.Composable

@Composable
internal actual fun SystemBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    // JVM target is only used for persistence tests without an Android/system back dispatcher.
}
