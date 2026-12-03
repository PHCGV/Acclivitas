package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.data.GuidedEntry
import br.com.acclivitas.prototype.shared.data.GuidedState
import br.com.acclivitas.prototype.shared.data.GuidedTarget
import br.com.acclivitas.prototype.shared.data.HangulSyllableComposer

@Composable
internal fun FoundationMapScreen(state: GuidedState, onContinue: () -> Unit, onBack: () -> Unit) {
    val tokens = LocalAcclivitasTokens.current
    var reviewed by rememberSaveable(state.progressKey) { mutableStateOf<String?>(null) }
    val groups = state.plan.entries.withIndex().groupBy { it.value.writingStage ?: it.value.title }
    val names = mapOf("systems" to "Entender a escrita", "hiragana" to "Hiragana", "katakana" to "Katakana",
        "kanji" to "Kanji em palavras", "letters" to "Conhecer os jamo", "blocks" to "Montar blocos",
        "final" to "Consoante final", "words" to "Ler palavras", "phrases" to "Entrar nas frases")
    SystemBackHandler(enabled = true, onBack = onBack)
    PageScrollContainer {
        BackIconButton(onClick = onBack, tint = tokens.accent)
        Text("Da forma ao sentido", style = MaterialTheme.typography.headlineLarge)
        Text("Observar · praticar · lembrar", style = MaterialTheme.typography.titleMedium, color = tokens.muted)
        Text("${state.nextIndex}/${state.plan.entries.size} práticas concluídas · sem nota ou bônus",
            style = MaterialTheme.typography.bodyMedium)
        for ((id, entries) in groups) {
            val done = entries.last().index < state.nextIndex
            val current = state.nextIndex in entries.first().index..entries.last().index
            Surface(shape = AcclivitasDimens.CardShape, color = if (current) tokens.soft else tokens.surface,
                border = BorderStroke(if (current) 2.dp else 1.dp, if (current) tokens.accent else tokens.line),
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(names[id] ?: id, style = MaterialTheme.typography.titleLarge)
                    Text(when { done -> "✓ Concluída"; current -> "Etapa atual"; else -> "Conclua a etapa anterior" },
                        color = if (done) tokens.good else tokens.muted)
                    OutlinedButton(onClick = { if (done) reviewed = if (reviewed == id) null else id else onContinue() },
                        enabled = done || current, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(when { done -> "Rever explicação"; current -> "Continuar etapa"; else -> "Aguardando etapa anterior" })
                    }
                    if (reviewed == id && done) entries.distinctBy { it.value.title }.forEach { (_, entry) ->
                        Text(entry.title, style = MaterialTheme.typography.titleMedium)
                        Text(entry.note, fontFamily = curriculumFontFor(entry.note))
                        WritingExplorer(entry, (state.target as? GuidedTarget.Foundation)?.language)
                        entry.examples.forEach { Text(it.joinToString(" · "), fontFamily = curriculumFontFor(it.joinToString())) }
                    }
                }
            }
        }
        if (state.complete) Button(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Voltar à trilha")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WritingExplorer(entry: GuidedEntry, language: String?) {
    val symbols = entry.examples.filter { it.firstOrNull()?.length == 1 }
    if (language == "ja" && symbols.isNotEmpty() && (entry.writingStage in listOf("systems", "hiragana", "katakana") || entry.writingAlphabet)) {
        var selected by rememberSaveable(entry.id) { mutableStateOf(symbols.first().first()) }
        val example = symbols.first { it.first() == selected }
        Text(selected, style = MaterialTheme.typography.displayLarge, fontFamily = curriculumFontFor(selected))
        Text(example.drop(1).joinToString(" · "), style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            symbols.forEach { symbol -> FilterChip(selected == symbol.first(), onClick = { selected = symbol.first() },
                label = { Text(symbol.first(), fontFamily = curriculumFontFor(symbol.first())) }, modifier = Modifier.heightIn(min = 48.dp)) }
        }
    } else if (language == "ko" && entry.writingStage in listOf("systems", "letters", "blocks")) {
        val vowels = listOf("ㅏ", "ㅗ", "ㅣ")
        var selectedVowel by rememberSaveable(entry.id) { mutableStateOf(vowels.first()) }
        val syllable = HangulSyllableComposer.compose("ㅎ", selectedVowel).orEmpty()
        val position = if (selectedVowel == "ㅗ") "A vogal fica abaixo." else "A vogal fica à direita."
        Text(syllable, style = MaterialTheme.typography.displayLarge, fontFamily = curriculumFontFor(syllable))
        Text("ㅎ + $selectedVowel → $syllable", style = MaterialTheme.typography.titleLarge,
            fontFamily = curriculumFontFor("ㅎ + $selectedVowel → $syllable"))
        Text(position)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            vowels.forEach { vowel -> FilterChip(selectedVowel == vowel, onClick = { selectedVowel = vowel },
                label = { Text(vowel, fontFamily = curriculumFontFor(vowel)) }, modifier = Modifier.heightIn(min = 48.dp)) }
        }
    }
}
