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
    onSelect: (LexicalHint) -> Unit, style: TextStyle = MaterialTheme.typography.bodyLarge) {
    val spans = remember(item,field,text) { LexicalLookup.visible(item,field,text) }
    var layout by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    val color = LocalAcclivitasTokens.current.accent
    val annotated = buildAnnotatedString {
        append(text)
        spans.forEach { addStyle(SpanStyle(color = color,textDecoration = TextDecoration.Underline),it.start,it.end) }
    }
    Text(annotated,style = style,fontFamily = curriculumFontFor(text),onTextLayout = {layout=it},
        modifier = Modifier.pointerInput(spans,enabled) {
            detectTapGestures(onTap = { position ->
                if (enabled) layout?.getOffsetForPosition(position)?.let { offset ->
                    spans.firstOrNull {offset in it.start until it.end}?.let {onSelect(it.hint)}
                }
            })
        }.semantics {
            if (enabled && spans.size == 1) onClick("Consultar ${spans.single().hint.surface}") {onSelect(spans.single().hint);true}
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
