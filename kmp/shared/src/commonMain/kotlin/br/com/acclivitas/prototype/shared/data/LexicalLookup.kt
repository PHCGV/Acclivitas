package br.com.acclivitas.prototype.shared.data

import br.com.pausa.core.LexicalHint
import br.com.pausa.core.StudyItem

/** Only authored front-side fields are available. Never reads reference/explanation as a dictionary. */
object LexicalLookup {
    fun field(item: StudyItem, field: String): String? = when {
        field == "prompt" -> item.prompt
        field == "context" -> item.context
        field.startsWith("option:") -> field.substringAfter(':').toIntOrNull()?.let { item.options.getOrNull(it) }
        else -> null
    }

    fun resolve(item: StudyItem, id: String): LexicalHint? = item.lexicalHints.singleOrNull { it.id == id }?.takeIf { hint ->
        val text = field(item, hint.field)
        text != null && hint.start >= 0 && hint.end <= text.length && hint.start < hint.end &&
            text.substring(hint.start, hint.end) == hint.surface && hint.translation.isNotBlank() &&
            !splitsSurrogate(text, hint.start) && !splitsSurrogate(text, hint.end)
    }

    /** Positions into a displayed substring of an authored field (presentation can split the prompt). */
    fun visible(item: StudyItem, field: String, displayed: String, fieldOffset: Int? = null): List<VisibleLexicalHint> {
        val raw = field(item, field) ?: return emptyList()
        if (displayed.isEmpty()) return emptyList()
        val offset = fieldOffset ?: raw.indexOf(displayed).takeIf {
            it >= 0 && it == raw.lastIndexOf(displayed)
        } ?: return emptyList()
        if (offset < 0 || offset + displayed.length > raw.length || raw.substring(offset, offset + displayed.length) != displayed) return emptyList()
        return item.lexicalHints.mapNotNull { resolve(item, it.id) }.filter {
            it.field == field && it.start >= offset && it.end <= offset + displayed.length
        }.map { VisibleLexicalHint(it, it.start - offset, it.end - offset) }
    }

    /** Written alternatives transform front-side text. Carry authored senses, not a new dictionary. */
    fun rebase(original: StudyItem, transformed: StudyItem): StudyItem {
        if (original.prompt == transformed.prompt) return transformed
        val promptHints = original.lexicalHints.filter { it.field == "prompt" }.mapNotNull {resolve(original,it.id)}
        val result = transformed.lexicalHints.filter {it.field != "prompt"}.toMutableList()
        for (hint in promptHints.distinctBy {it.surface to it.senseId}.sortedByDescending {it.surface.length}) {
            var from = 0
            while (from < transformed.prompt.length) {
                val at = transformed.prompt.indexOf(hint.surface,from)
                if (at < 0) break
                val end = at + hint.surface.length
                if (result.none {it.field == "prompt" && at < it.end && end > it.start})
                    result.add(hint.copy(id="prompt:$at:$end",start=at,end=end))
                from = end
            }
        }
        return transformed.copy(lexicalHints = result)
    }

    private fun splitsSurrogate(text: String, position: Int) = position in 1 until text.length &&
        text[position - 1].isHighSurrogate() && text[position].isLowSurrogate()
}

data class VisibleLexicalHint(val hint: LexicalHint, val start: Int, val end: Int)
