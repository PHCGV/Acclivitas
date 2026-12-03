package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

internal enum class ShellTab(val label: String) {
    HOJE("Hoje"),
    IDIOMAS("Idiomas"),
    BARALHOS("Baralhos"),
    PERFIL("Perfil"),
}

@Composable
internal fun AppShellScaffold(
    selectedTab: ShellTab?,
    onSelectTab: (ShellTab) -> Unit,
    content: @Composable () -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current
    Scaffold(
        containerColor = tokens.paper,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            AcclivitasBottomNavBar(
                selectedTab = selectedTab,
                onSelectTab = onSelectTab,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            content()
        }
    }
}

@Composable
private fun AcclivitasBottomNavBar(
    selectedTab: ShellTab?,
    onSelectTab: (ShellTab) -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current
    val fontScale = LocalDensity.current.fontScale
    Surface(
        color = tokens.surface,
        contentColor = tokens.ink,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = tokens.line)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                    )
                    .padding(horizontal = 7.dp, vertical = 5.dp),
            ) {
                val twoRows = maxWidth / fontScale < 240.dp
                val tabs = ShellTab.entries
                if (twoRows) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        tabs.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                pair.forEach { tab ->
                                    NavBarItem(
                                        tab = tab,
                                        isSelected = tab == selectedTab,
                                        onClick = { onSelectTab(tab) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        tabs.forEach { tab ->
                            NavBarItem(
                                tab = tab,
                                isSelected = tab == selectedTab,
                                onClick = { onSelectTab(tab) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavBarItem(
    tab: ShellTab,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAcclivitasTokens.current
    val tint = if (isSelected) tokens.accent else tokens.muted
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = AcclivitasDimens.NavBarMinHeight)
            .semantics {
                selected = isSelected
                role = Role.Tab
            },
        shape = AcclivitasDimens.ButtonShape,
        color = if (isSelected) tokens.soft else Color.Transparent,
        contentColor = tint,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
        ) {
            when (tab) {
                ShellTab.HOJE -> HomeGlyph(color = tint)
                ShellTab.IDIOMAS -> BookGlyph(color = tint)
                ShellTab.BARALHOS -> DecksGlyph(color = tint)
                ShellTab.PERFIL -> PersonGlyph(color = tint)
            }
            Text(
                text = tab.label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}
