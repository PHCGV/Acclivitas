package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.*
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.data.LexicalLookup
import br.com.pausa.core.LexicalHint
import br.com.pausa.core.StudyItem

@Composable
internal fun ConsultableText(item: StudyItem, field: String, text: String, enabled: Boolean,
    onSelect: (LexicalHint) -> Unit, style: TextStyle = MaterialTheme.typography.bodyLarge,
    onConsult: ((LexicalHint, (String) -> Unit) -> Unit)? = null, fieldOffset: Int? = null) {
    val spans = remember(item,field,text,fieldOffset) { LexicalLookup.visible(item,field,text,fieldOffset) }
    val content = br.com.acclivitas.prototype.shared.data.MobileLessonText(text, spans.map {
        br.com.acclivitas.prototype.shared.data.MobileWordSense(it.start, it.end, it.hint.surface, it.hint.translation)
    })
    MobileWordText(content, style = style, enabled = enabled, locale = item.locale,
        onConsult = { word, reveal ->
            spans.firstOrNull { it.start == word.start }?.hint?.let { hint ->
                if (onConsult != null) onConsult(hint, reveal) else onSelect(hint)
            }
        })
}

@Composable
internal fun WordChooser(item: StudyItem, onSelect: (LexicalHint) -> Unit, onDismiss: () -> Unit) {
    val hints = item.lexicalHints.mapNotNull { LexicalLookup.resolve(item,it.id) }
    AlertDialog(onDismissRequest=onDismiss,title={Text("Consultar palavra")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text("Escolha uma palavra do exercício.")
            if(hints.isEmpty()) Text("Tradução ainda não disponível para este trecho.")
            hints.distinctBy {it.surface to it.translation}.forEach { hint ->
                TextButton(onClick={onSelect(hint)},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {Text(hint.surface,fontFamily=curriculumFontFor(hint.surface))}
            }
        }
    },confirmButton={TextButton(onClick=onDismiss){Text("Fechar")}})
}

@Composable
internal fun TranslationPanel(word: String, translation: String, onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest=onDismiss,title={Text(word,fontFamily=curriculumFontFor(word))},
        text={Column(Modifier.verticalScroll(rememberScrollState())){Text(translation,style=MaterialTheme.typography.titleLarge)}},
        confirmButton={TextButton(onClick=onDismiss,modifier=Modifier.heightIn(min=48.dp)){Text("Fechar")}})
}
