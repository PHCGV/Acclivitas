package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
internal fun DecksScreen(
    busy: Boolean,
    actionError: String?,
    onRetryActionError: (() -> Unit)?,
    onDismissActionError: () -> Unit,
    onOpenReview: () -> Unit,
    decks: List<br.com.acclivitas.prototype.shared.decks.DeckInfo> = emptyList(),
    onImport: (() -> Unit)? = null,
    onAnkiWeb: (() -> Unit)? = null,
    onStudyDeck: (String) -> Unit = {},
    curriculumAvailable: Boolean = false,
) {
    val tokens = LocalAcclivitasTokens.current

    PageScrollContainer(applySafeDrawingPadding = false) {
        Text(
            text = "Baralhos",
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
            modifier = Modifier.fillMaxWidth().heightIn(min = 170.dp),
            shape = AcclivitasDimens.CardShape,
            color = tokens.soft,
            border = BorderStroke(1.dp, tokens.line),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                LivaArtwork(
                    pose = LivaPose.WAVE,
                    modifier = Modifier.size(84.dp),
                )
                Text(
                    text = if (decks.isEmpty()) "Seu primeiro baralho" else "Seus baralhos",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight(775),
                    color = tokens.ink,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (onImport != null) "Importe um arquivo .apkg e estude com seus próprios cards." else "A importação não está disponível neste dispositivo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.muted,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Button(
                onClick = { onImport?.invoke() },
                enabled = !busy && onImport != null,
                shape = AcclivitasDimens.ButtonShape,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            ) {
                Text(
                    text = "Importar baralho",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Text(
                text = if (onImport != null) "Arquivo local com prévia antes de gravar." else "Importação local ainda não suportada nesta versão.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(
                onClick = { onAnkiWeb?.invoke() },
                enabled = !busy && onAnkiWeb != null,
                shape = AcclivitasDimens.ButtonShape,
                border = BorderStroke(1.dp, tokens.line),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DecksGlyph(color = tokens.muted, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Explorar AnkiWeb",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            Text(
                text = if (onAnkiWeb != null) "Abre o navegador do sistema. Requer internet." else "Catálogo AnkiWeb indisponível neste protótipo offline.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        decks.forEach { deck ->
            Surface(shape = AcclivitasDimens.CardShape, color = tokens.surface, border = BorderStroke(1.dp, tokens.line)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(deck.name, style = MaterialTheme.typography.titleLarge)
                    Text("${deck.itemCount} cards · " + if (deck.mode == br.com.pausa.core.EvaluationMode.SELF) "Autoavaliação · sem bônus" else "Respostas verificáveis", color = tokens.muted)
                    Button(onClick = { onStudyDeck(deck.id) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Estudar ${deck.name}") }
                }
            }
        }
        OutlinedButton(
            onClick = onOpenReview,
            enabled = !busy,
            shape = AcclivitasDimens.ButtonShape,
            border = BorderStroke(1.dp, tokens.line),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = tokens.surface,
                contentColor = tokens.accent,
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    ReviewCardsGlyph(color = tokens.accent, modifier = Modifier.size(20.dp))
                    Text(
                        text = if (curriculumAvailable) "Revisar o idioma atual" else "Revisar amostra em inglês",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                ArrowRightGlyph(color = tokens.accent)
            }
        }
    }
}
