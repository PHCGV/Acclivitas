package br.com.acclivitas.prototype.shared.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.acclivitas.prototype.shared.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Composable
internal actual fun FreePracticeEntry(
    language: String, label: String, catalog: CurriculumCatalog, enabled: Boolean, owner: String, legacyGenerations: List<String>,
) {
    var open by remember(language, owner, legacyGenerations.firstOrNull().takeIf { owner == "DEMO" }) { mutableStateOf(false) }
    OutlinedButton({ open = true }, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = enabled) {
        Text("Estudo livre · sem nota ou minutos")
    }
    if (!open) return
    var goBack by remember { mutableStateOf<(() -> Unit)?>(null) }
    Dialog({ goBack?.invoke() ?: run { open = false } },
        DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().imePadding().padding(horizontal = 18.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Estudo livre · $label", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    TextButton({ open = false }, Modifier.heightIn(min = 48.dp)) { Text("Sair") }
                }
                PracticeLoader(language, catalog, owner, legacyGenerations, setBack = { goBack = it })
            }
        }
    }
}

@Composable
private fun PracticeLoader(
    language: String, catalog: CurriculumCatalog, owner: String, legacyGenerations: List<String>,
    setBack: ((() -> Unit)?) -> Unit,
) {
    val context = LocalContext.current
    val store = remember { AndroidFreePracticeStore(context.getSharedPreferences("free-practice-v1", Context.MODE_PRIVATE)) }
    var loaded by remember { mutableStateOf<CompetencyCandidateUnit?>(null) }
    var journal by remember { mutableStateOf(FreeJournal()) }
    var previous by remember { mutableStateOf<List<FreeJournal>>(emptyList()) }
    var importing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(language, owner) {
        try {
            val unit = requireNotNull(withContext(Dispatchers.IO) { catalog.competencyCandidate(language) })
            when (val result = withContext(Dispatchers.IO) {
                store.load(owner, legacyGenerations, unit, System.currentTimeMillis())
            }) {
                is PracticeLoad.Ready -> journal = result.journal
                is PracticeLoad.PreviousRecords -> previous = result.journals
            }
            loaded = unit
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        }
    }
    val current = loaded
    when {
        failed -> Text("Não foi possível abrir a unidade. Saia e tente novamente. O registro anterior foi preservado.")
        current == null -> Text("Abrindo unidade offline…")
        previous.isNotEmpty() -> Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PracticeTitle("Escolha o progresso que deseja retomar")
            Text("Encontramos mais de um diário desta unidade. Os registros originais continuarão salvos.")
            previous.forEachIndexed { index, candidate ->
                val responses = candidate.attempts.values.count { it.initial != null }
                val drafts = candidate.attempts.values.count { it.initial == null && it.draft.isNotBlank() }
                val step = (candidate.position + 1).coerceAtMost(current.sequence.size + 1)
                OutlinedButton({
                    importing = true
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) { store.selectPrevious(owner, legacyGenerations, current, candidate) }
                            journal = candidate
                            previous = emptyList()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            failed = true
                        } finally {
                            importing = false
                        }
                    }
                }, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = !importing) {
                    Text("Diário ${index + 1} · Etapa $step · $responses respostas · $drafts rascunhos")
                }
            }
        }
        else -> {
            var preview by remember { mutableStateOf(false) }
            fun save(next: FreeJournal) {
                store.save(owner, legacyGenerations, current, next)
                journal = next
            }
            val back = journal.backFromActivity()
            SideEffect { setBack(when {
                preview -> { { preview = false } }
                back != null -> { { save(back) } }
                else -> null
            }) }
            DisposableEffect(Unit) { onDispose { setBack(null) } }
            PracticePage(current, journal, preview, { preview = it }, ::save)
        }
    }
}

@Composable
private fun PracticePage(
    unit: CompetencyCandidateUnit, record: FreeJournal, preview: Boolean,
    setPreview: (Boolean) -> Unit, save: (FreeJournal) -> Unit,
) {
    val id = record.current(unit)
    val base = unit.sequence.getOrNull(record.position)
    val group = unit.alternatives.firstOrNull { base in it.taskIds && base !in record.choices }
    val chooser = group != null && record.helper == null
    val attempt = record.attempts[id] ?: FreeAttempt()
    val activeReview = record.extra in record.reviewIds(unit)
    if (activeReview && !record.reviewAvailable(unit, System.currentTimeMillis())) {
        LaunchedEffect(record.extra) { save(record.copy(extra = null)) }
        return
    }
    key(id, chooser, attempt.initial != null) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("A1 · Prática experimental sem nota ou minutos", color = LocalAcclivitasTokens.current.muted)
            if (id == null) {
                PracticeReport(unit, record, preview, setPreview, save)
                return@Column
            }
            if (chooser) {
                PracticeTitle("Como quer praticar?")
                Text("Escolha uma forma de responder a esta situação.")
                group.taskIds.forEach { option ->
                    OutlinedButton({ save(record.choose(unit, option)) }, Modifier.fillMaxWidth()) {
                        Text(if (unit.prompt(option)?.plannedModality == CandidateModality.READING) "Ler e escolher" else "Escrever")
                    }
                }
                return@Column
            }
            if (record.extra == null && record.helper == null) {
                Text("Etapa ${record.position + 1} de ${unit.sequence.size + 1}", style = MaterialTheme.typography.labelLarge)
            }
            val teaching = unit.teaching(id)
            if (teaching != null) {
                PracticeTitle(teaching.title)
                teaching.blocks.forEach { PracticeBlock(it) }
                WritingSupport(unit, teaching)
                Button({ save(record.advance(unit, id)) }, Modifier.fillMaxWidth()) { Text("Continuar prática") }
                return@Column
            }
            val prompt = unit.prompt(id)
            if (prompt == null && id != unit.synthesis.id) {
                Text("Atividade indisponível. Seu registro foi preservado.")
                return@Column
            }
            LaunchedEffect(id) {
                if (attempt.presentedAt == 0L) save(record.update(id) { it.copy(presentedAt = System.currentTimeMillis()) })
            }
            if (record.helper != null || record.extra != null) {
                TextButton({ record.backFromActivity()?.let(save) }, Modifier.heightIn(min = 48.dp)) {
                    Text(if (record.helper != null) "Voltar à questão em andamento" else "Voltar ao resumo")
                }
            }
            if (attempt.initial == null) PracticeTitle(prompt?.promptPt ?: unit.synthesis.promptPt)
            else {
                PracticeTitle("Sua primeira resposta")
                Text(prompt?.promptPt ?: unit.synthesis.promptPt, style = MaterialTheme.typography.titleMedium)
            }
            Text(prompt?.scenarioPt ?: unit.synthesis.scenarioPt)
            prompt?.stimulusText?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.titleLarge, fontFamily = curriculumFontFor(it))
            }
            fun edit(change: (FreeAttempt) -> FreeAttempt) = save(record.update(id, change))
            if (attempt.initial == null) {
                if (prompt?.format == CandidateTaskFormat.CHOICE) {
                    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        prompt.options.forEach { option ->
                            val selected = attempt.draft == option
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    .selectable(selected, role = Role.RadioButton, onClick = { edit { it.copy(draft = option) } })
                                    .padding(vertical = 8.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = selected, onClick = null)
                                Text(option, Modifier.padding(start = 8.dp), fontFamily = curriculumFontFor(option))
                            }
                        }
                    }
                } else {
                    val length = attempt.draft.length
                    var field by remember {
                        mutableStateOf(TextFieldValue(attempt.draft, TextRange(
                            attempt.selectionStart?.coerceIn(0, length) ?: length,
                            attempt.selectionEnd?.coerceIn(0, length) ?: length,
                        )))
                    }
                    OutlinedTextField(field, { value ->
                        if (value.text.length <= (prompt?.maxCharacters ?: 1500)) {
                            field = value
                            edit { it.copy(draft = value.text, composing = value.composition != null,
                                selectionStart = value.selection.start, selectionEnd = value.selection.end) }
                        }
                    }, Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = curriculumFontFor(scriptSample(prompt?.responseLanguage ?: unit.language) + field.text),
                        ), label = { Text("Sua resposta") },
                        supportingText = { Text("Use dados fictícios. O rascunho fica neste aparelho.") })
                    if (attempt.composing) {
                        if (field.composition != null) PracticeNotice("Finalize a composição no teclado antes de registrar.")
                        else TextButton({ edit { it.copy(composing = false) } }, Modifier.heightIn(min = 48.dp)) { Text("Confirmar texto retomado") }
                    }
                }
                var timeError by remember { mutableStateOf(false) }
                Button({
                    val now = System.currentTimeMillis()
                    if (activeReview && !record.reviewAvailable(unit, now)) save(record.copy(extra = null))
                    else if (record.canSubmit(id, now)) save(record.submit(id, now))
                    else timeError = true
                }, Modifier.fillMaxWidth(), enabled = !attempt.composing && attempt.presentedAt > 0 && attempt.draft.isNotBlank()) {
                    Text("Registrar resposta")
                }
                if (timeError) PracticeNotice("Confira a data e a hora do aparelho. Seu rascunho foi salvo.")
            } else {
                Text(attempt.initial, fontFamily = curriculumFontFor(attempt.initial))
                Text("Resposta registrada para sua comparação. Sem correção automática.")
            }
            if (prompt != null) {
                SupportPanel(unit, id, record, attempt, save)
            } else {
                unit.synthesis.criteria.forEach { Text("• $it") }
                if (attempt.initial != null) {
                    when {
                        !attempt.reflected -> OutlinedButton({ edit { it.copy(reflected = true) } }) { Text("Revisei os critérios") }
                        !attempt.revealed -> OutlinedButton({ edit { it.copy(revealed = true) } }) { Text("Ver uma possibilidade") }
                        else -> unit.synthesis.model.forEach { PracticeBlock(it) }
                    }
                }
            }
            if (attempt.initial != null) {
                Button({ save(record.advance(unit, id)) }, Modifier.fillMaxWidth()) {
                    Text(when {
                        record.helper != null -> "Concluir ajuda"
                        record.extra != null || prompt == null -> "Ver resumo"
                        record.position == unit.sequence.lastIndex -> unit.synthesisEntry.labelPt
                        else -> "Continuar prática"
                    })
                }
            }
        }
    }
}

@Composable
private fun PracticeTitle(title: String, takeFocus: Boolean = true) {
    val focus = remember { FocusRequester() }
    Text(title, Modifier.focusRequester(focus).focusable().semantics { heading() },
        style = MaterialTheme.typography.headlineSmall, fontFamily = curriculumFontFor(title))
    // runCatching: requestFocus lança se o nó ainda não estiver ligado ao FocusRequester.
    if (takeFocus) LaunchedEffect(title) { runCatching { focus.requestFocus() } }
}

private fun scriptSample(language: String): String = when (language.take(2)) {
    "ja" -> "あ"
    "ko" -> "가"
    else -> ""
}

@Composable
private fun PracticeNotice(message: String) {
    Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
private fun PracticeBlock(block: CandidateBlock) {
    if (block.text.isNotBlank()) Text(block.text, style = if (block.language.startsWith("pt"))
        MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleLarge,
        fontFamily = curriculumFontFor(block.text))
}

@Composable
private fun WritingSupport(unit: CompetencyCandidateUnit, teaching: CandidateTeaching) {
    val intro = teaching.scriptIntroduction ?: return
    val catalog = unit.writingReadiness ?: return
    val japanese = unit.language == "ja"
    if (!japanese && unit.language != "ko") return
    val ids = intro[if (japanese) "introduceGlyphIds" else "introduceJamoIds"]?.jsonArray
        ?.map { it.jsonPrimitive.content }?.toSet().orEmpty()
    val symbols = catalog[if (japanese) "glyphCatalog" else "jamoCatalog"]?.jsonArray
        ?.map { it.jsonObject }?.filter { it["id"]?.jsonPrimitive?.content in ids }.orEmpty()
    if (symbols.isEmpty()) return
    var show by remember { mutableStateOf(false) }
    OutlinedButton({ show = !show }, Modifier.heightIn(min = 48.dp)) {
        Text(if (show) "Fechar apoio de escrita" else if (japanese) "Ver sinais deste trecho" else "Ver letras deste trecho")
    }
    if (show) {
        symbols.forEach { symbol ->
            val surface = symbol.getValue("surface").jsonPrimitive.content
            val explanation = symbol[if (japanese) "readingSupport" else "meaningPt"]?.jsonPrimitive?.content
            Text(listOfNotNull(surface, explanation).joinToString(" · "),
                fontFamily = curriculumFontFor(surface))
        }
    }
}

@Composable
private fun SupportPanel(
    unit: CompetencyCandidateUnit, id: String, record: FreeJournal, attempt: FreeAttempt, save: (FreeJournal) -> Unit,
) {
    val focus = remember { FocusRequester() }
    var seen by remember { mutableStateOf(attempt.hint to attempt.revealed) }
    LaunchedEffect(attempt.hint, attempt.revealed) {
        val current = attempt.hint to attempt.revealed
        if (current != seen) {
            seen = current
            // Nível sem orientação própria cai no ramo do botão, sem alvo ligado: não pode derrubar o app.
            if (attempt.hint > 0) runCatching { focus.requestFocus() }
        }
    }
    fun show(level: Int, reveal: Boolean = false) {
        save(record.update(id) {
            it.copy(hint = level, revealed = reveal, assistedBefore = it.assistedBefore || it.initial == null)
        })
    }
    when (val part = unit.support(id, attempt.hint, attempt.revealed)) {
        null -> OutlinedButton({
            if (attempt.initial == null) show(1) else save(record.skipToComparison(id))
        }, Modifier.heightIn(min = 48.dp)) {
            Text(if (attempt.initial == null) "Preciso de ajuda" else "Comparar resposta")
        }
        is CandidateSupportAccess.RevealRequired -> {
            Text(part.notice, Modifier.focusRequester(focus).focusable())
            OutlinedButton({ show(attempt.hint, true) }, Modifier.heightIn(min = 48.dp)) { Text(part.actionLabel) }
        }
        is CandidateSupportAccess.Available -> {
            Text(part.title, Modifier.focusRequester(focus).focusable().semantics { heading() },
                style = MaterialTheme.typography.titleMedium)
            part.blocks.forEach { PracticeBlock(it) }
            part.nextLevel?.let { level -> OutlinedButton({ show(level) }, Modifier.heightIn(min = 48.dp)) { Text("Próxima orientação") } }
        }
    }
    if (attempt.initial != null && attempt.hint in 1..3) {
        OutlinedButton({ save(record.skipToComparison(id)) }, Modifier.heightIn(min = 48.dp)) { Text("Comparar resposta") }
    }
    if (attempt.hint > 0 && attempt.initial == null) {
        unit.routes.firstOrNull { it["originTaskId"]?.jsonPrimitive?.content == id }?.let { route ->
            val target = route.getValue("helperTaskId").jsonPrimitive.content
            if (unit.prompt(target) != null) {
                TextButton({ save(record.copy(helper = target)) }, Modifier.heightIn(min = 48.dp)) { Text(route.getValue("labelPt").jsonPrimitive.content) }
            }
        }
        Text("O que dificultou? (opcional)", style = MaterialTheme.typography.labelLarge)
        listOf("Enunciado", "Vocabulário", "Como escrever", "Teclado", "Outro motivo").forEach { reason ->
            FilterChip(attempt.reason == reason, {
                save(record.update(id) { it.copy(reason = reason.takeUnless { it == attempt.reason }) })
            }, { Text(reason) }, Modifier.heightIn(min = 48.dp))
        }
    }
}

@Composable
private fun PracticeReport(
    unit: CompetencyCandidateUnit, record: FreeJournal, preview: Boolean, setPreview: (Boolean) -> Unit,
    save: (FreeJournal) -> Unit,
) {
    val context = LocalContext.current
    val report = record.summary(unit)
    var error by remember { mutableStateOf(false) }
    PracticeTitle("Resumo da prática")
    Text(report)
    OutlinedButton({ setPreview(!preview) }) { Text(if (preview) "Fechar prévia" else "Prévia de compartilhamento") }
    if (preview) {
        Text(report)
        Text("Somente o resumo acima será enviado ao aplicativo que você escolher.")
        Button({
            try {
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, report)
                }, "Compartilhar resumo"))
            } catch (_: android.content.ActivityNotFoundException) { error = true }
        }) { Text("Escolher aplicativo") }
        if (error) PracticeNotice("Nenhum aplicativo disponível. O resumo continua neste aparelho.")
    }
    // Só o primeiro título da página (resumo) recebe o foco; "Revisão" é seção seguinte.
    PracticeTitle("Revisão", takeFocus = false)
    val now = System.currentTimeMillis()
    val due = record.canReview(unit, now)
    if (!due) {
        Text("Volte sete dias depois de registrar a mensagem final. Reabra a unidade para verificar o prazo.")
    } else if (!record.reviewAvailable(unit, now)) {
        Text("Desde a mensagem final, você praticou este conteúdo novamente?")
        listOf("Sim", "Não", "Prefiro não informar").forEach { answer ->
            OutlinedButton({ save(record.copy(intermediateStudy = answer, reviewOpenedAt = now)) }) {
                Text(answer)
            }
        }
    }
    Text("Estas atividades são práticas. Não medem retenção.")
    val reviews = if (record.reviewAvailable(unit, now)) record.reviewIds(unit) else emptyList()
    (reviews + unit.optionalPracticeIds).forEachIndexed { index, id ->
        val done = record.attempts[id]?.initial != null
        OutlinedButton({ save(record.copy(extra = id)) }, Modifier.fillMaxWidth()) {
            val action = if (done) "Ver resposta" else if (id in reviews) "Revisar" else "Prática opcional"
            Text("$action ${index + 1} · ${unit.prompt(id)?.promptPt.orEmpty()}")
        }
    }
}
