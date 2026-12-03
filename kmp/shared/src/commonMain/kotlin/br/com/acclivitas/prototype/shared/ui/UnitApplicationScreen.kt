package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.data.*
import br.com.pausa.core.Profile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun UnitApplicationScreen(repository: UnitApplicationRepository, profile: Profile, unitId: String, onBack: () -> Unit) {
    var state by remember(profile, unitId) { mutableStateOf<UnitApplicationState?>(null) }
    var error by remember(profile, unitId) { mutableStateOf<String?>(null) }
    var draftText by rememberSaveable(profile, unitId) { mutableStateOf("") }
    var draftCriteria by rememberSaveable(profile, unitId) { mutableStateOf(listOf<Int>()) }
    var edited by rememberSaveable(profile, unitId) { mutableStateOf(false) }
    val response = UnitApplicationResponse(draftText, draftCriteria.toSet())
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    suspend fun load() {
        busy = true
        try {
            state = repository.load(profile, unitId)
            if (!edited) { draftText = state!!.response.text; draftCriteria = state!!.response.checkedCriteria.toList() }
            error = null
        }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (failure: Exception) { error = failure.message ?: "Não foi possível abrir a produção." }
        finally { busy = false }
    }
    LaunchedEffect(profile, unitId) { load() }
    SystemBackHandler(enabled = !busy, onBack = onBack)
    PageScrollContainer {
        BackIconButton(onClick = onBack, tint = LocalAcclivitasTokens.current.accent)
        Text("Aplicar o que aprendi", style = MaterialTheme.typography.headlineLarge)
        Text("Produção autoavaliada · sem nota ou bônus", style = MaterialTheme.typography.bodyMedium)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        val current = state
        if (current == null) {
            Button(onClick = { scope.launch { load() } }, enabled = !busy) { Text(if (busy) "Carregando" else "Tentar novamente") }
        } else {
            Text(current.unit.title, style = MaterialTheme.typography.titleLarge)
            Text(current.application.prompt, fontFamily = curriculumFontFor(current.application.prompt))
            ExpandableDetails(summary = "Ver exemplo") {
                Text(current.application.example, fontFamily = curriculumFontFor(current.application.example))
            }
            OutlinedTextField(value = response.text, onValueChange = {
                draftText = it.take(10_000); edited = true
            }, label = { Text("Sua produção") }, modifier = Modifier.fillMaxWidth(), enabled = !busy, minLines = 4)
            Text("Autoavaliação", style = MaterialTheme.typography.titleMedium)
            current.application.rubric.forEachIndexed { index, criterion ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                    value = index in response.checkedCriteria, enabled = !busy, role = Role.Checkbox,
                    onValueChange = { checked ->
                        draftCriteria = (if (checked) response.checkedCriteria + index else response.checkedCriteria - index).toList()
                        edited = true
                    }), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(checked = index in response.checkedCriteria, enabled = !busy, onCheckedChange = null)
                    Text(criterion, modifier = Modifier.weight(1f))
                }
            }
            Button(enabled = !busy && response.text.isNotBlank(), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), onClick = {
                scope.launch {
                    busy = true
                    try { state = repository.save(profile, unitId, response, current.progressKey); error = null }
                    catch (cancelled: CancellationException) { throw cancelled }
                    catch (failure: Exception) { error = failure.message ?: "Não foi possível salvar a produção." }
                    finally { busy = false }
                }
            }) { Text("Salvar produção") }
            if (current.saved && current.response == response) Text("Produção salva neste perfil.")
        }
    }
}
