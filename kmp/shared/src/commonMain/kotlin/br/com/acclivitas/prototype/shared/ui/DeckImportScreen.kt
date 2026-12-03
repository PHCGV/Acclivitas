package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.decks.*
import br.com.pausa.core.EvaluationMode

@Composable
internal fun DeckImportScreen(state: DeckImportState, onPublish: (DeckImportOptions) -> Unit, onCancel: () -> Unit) {
    val tokens = LocalAcclivitasTokens.current
    val preview = state.preview
    var verified by rememberSaveable(preview?.id) { mutableStateOf(false) }
    var frontField by rememberSaveable(preview?.id) { mutableStateOf<String?>(null) }
    var answerField by rememberSaveable(preview?.id) { mutableStateOf<String?>(null) }
    var selectingField by remember { mutableStateOf<String?>(null) }
    SystemBackHandler(enabled = state.phase != DeckImportPhase.COMMITTING, onBack = onCancel)
    PageScrollContainer {
        Text("Importar baralho", style = MaterialTheme.typography.headlineLarge)
        if (preview != null) {
            Text(preview.name, style = MaterialTheme.typography.titleLarge)
            Text("${preview.cardCount} cards · ${preview.mediaCount} mídias · ${preview.profile.name}", color = tokens.muted)
            if (preview.replacesExisting) Text("Este arquivo atualiza um baralho existente. As sessões anteriores ficam preservadas.")
            preview.warnings.forEach { Text(it, color = tokens.muted) }
            Text("Prévia", style = MaterialTheme.typography.titleMedium)
            preview.samples.forEach { card ->
                Surface(shape = AcclivitasDimens.CardShape, color = tokens.soft) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(card.front.ifBlank { "Frente com mídia" }, fontFamily = curriculumFontFor(card.front))
                        HorizontalDivider()
                        Text(card.back.ifBlank { "Verso com mídia" }, fontFamily = curriculumFontFor(card.back))
                    }
                }
            }
            Text("Campos de estudo", style = MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick = { selectingField = "front" }, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                Text("Frente: ${frontField ?: "modelo do card"}")
            }
            OutlinedButton(onClick = { selectingField = "answer" }, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                Text("Resposta: ${answerField ?: "verso do card"}")
            }
            Text("Como estudar", style = MaterialTheme.typography.titleMedium)
            Row {
                RadioButton(selected = !verified, onClick = { verified = false }, enabled = !state.busy)
                TextButton(onClick = { verified = false }, enabled = !state.busy) { Text("Autoavaliação · sem bônus") }
            }
            Row {
                RadioButton(selected = verified, onClick = { verified = true }, enabled = !state.busy && preview.canVerify)
                TextButton(onClick = { verified = true }, enabled = !state.busy && preview.canVerify) { Text("Resposta escrita verificável") }
            }
            Text("No modo verificável, o campo escolhido é a referência literal. Confira as respostas antes de estudar. O bônus exige cinco cards distintos e quatro resultados positivos.", color = tokens.muted)
            if (state.phase == DeckImportPhase.PREVIEW) Button(onClick = {
                onPublish(DeckImportOptions(if (verified) EvaluationMode.VERIFIED else EvaluationMode.SELF, frontField, answerField))
            }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(if (preview.replacesExisting) "Atualizar baralho" else "Confirmar importação") }
        }
        if (state.busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(when (state.phase) {
                DeckImportPhase.PREPARING -> "Lendo o arquivo · ${state.bytesRead / 1024} KiB"
                DeckImportPhase.COMMITTING -> "Concluindo a gravação…"
                else -> "Guardando cards e mídias…"
            })
        }
        state.message?.let { Text(it, color = if (state.phase == DeckImportPhase.COMPLETED) tokens.good else tokens.error) }
        if (state.phase != DeckImportPhase.COMMITTING) OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.phase == DeckImportPhase.COMPLETED) "Ver meus baralhos" else "Cancelar importação")
        }
    }
    if (selectingField != null && preview != null) AlertDialog(
        onDismissRequest = { selectingField = null }, title = { Text("Escolher campo") },
        text = {
            Column {
                TextButton(onClick = { if (selectingField == "front") frontField = null else answerField = null; selectingField = null }) { Text("Usar modelo do card") }
                preview.fields.forEach { field -> TextButton(onClick = {
                    if (selectingField == "front") frontField = field else answerField = field
                    selectingField = null
                }) { Text(field) } }
            }
        }, confirmButton = { TextButton(onClick = { selectingField = null }) { Text("Fechar") } },
    )
}
