package br.com.acclivitas.prototype.shared.simulation

import kotlinx.serialization.Serializable

@Serializable data class Exposure(val id: String, val language: String, val unitId: String, val surface: String,
    val text: List<String>, val examples: List<String> = emptyList())
@Serializable data class VisibleQuestion(val id: String, val language: String, val unitId: String, val prompt: String,
    val options: List<String> = emptyList())
@Serializable data class FinalPrompt(val id: String, val language: String, val unitId: String, val prompt: String,
    val requestedModels: Int = 2, val reverse: Boolean = false, val concepts: List<String> = emptyList())
@Serializable data class MemoryAnswer(val text: String? = null, val choiceIndex: Int? = null,
    val evidence: List<String> = emptyList(), val reason: String = "not_taught")

@Serializable private data class MemoryState(val language: String, val learner: String, val exposures: List<Exposure>)

/** Deliberately extractive novice model: no LLM, catalog, dictionary, file or scoring access. */
class ClosedLessonMemory(val language: String, val learner: String) {
    private val exposures = mutableListOf<Exposure>()
    private fun normalized(value: String) = java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFKC)
        .lowercase().replace(Regex("[\\p{P}\\p{Z}\\s]+"), " ").trim()
    private fun contains(text: String, part: String): Boolean {
        val a = normalized(text); val b = normalized(part)
        return b.isNotBlank() && (" $a ").contains(" $b ")
    }

    private fun namingPrefix(exposure: Exposure): String? {
        if (exposure.text.none { "nome" in it.lowercase() }) return null
        return exposure.examples.firstOrNull { candidate ->
            candidate.split(' ').size <= 4 && exposure.examples.any { it.startsWith("$candidate ") }
        }
    }

    fun observe(exposure: Exposure) {
        require(exposure.language == language) { "Cross-language exposure rejected" }
        if (exposures.none { it.id == exposure.id }) exposures += exposure
    }
    fun choose(question: VisibleQuestion, excluded: Set<Int> = emptySet()): MemoryAnswer {
        if (question.language != language) return MemoryAnswer(reason = "wrong_language")
        val lines = question.prompt.lines()
        val gapLine = lines.firstOrNull { "____" in it }
        val gapWithBank = gapLine != null && question.options.isNotEmpty() &&
            Regex("""\b(?:Banco|Bank):""", RegexOption.IGNORE_CASE).containsMatchIn(lines.first())
        if (question.options.isNotEmpty() && !gapWithBank) {
            data class Candidate(val index: Int, val score: Int, val evidence: List<String>)
            val supported = question.options.mapIndexedNotNull { index, option ->
                if (index in excluded) return@mapIndexedNotNull null
                val seen = exposures.filter { e -> (e.text + e.examples).any { contains(it, option) } }
                val context = contains(question.prompt, option)
                if (!context && seen.isEmpty()) return@mapIndexedNotNull null
                val local = seen.filter { it.unitId == question.unitId }
                Candidate(index, (if (context) 100 else 0) + (if (local.isNotEmpty()) 20 else 0) + seen.size.coerceAtMost(5),
                    (if (context) listOf("question:" + question.id) else emptyList()) + (local.ifEmpty { seen }).map { it.id })
            }
            val best = supported.maxOfOrNull { it.score } ?: return MemoryAnswer()
            val candidates = supported.filter { it.score == best }
            val selected = candidates.first()
            return MemoryAnswer(question.options[selected.index], selected.index, selected.evidence, if (candidates.size == 1) "supported_extract" else "ambiguous_supported_guess")
        }
        val suppliedWord = Regex("Use a palavra: (.+)").find(question.prompt)?.groupValues?.get(1)?.trim()
        if (suppliedWord != null) return MemoryAnswer(suppliedWord, evidence = listOf("question:" + question.id), reason = "supplied_word")
        if (gapLine != null) {
            val line = gapLine.substringAfter(": ", gapLine)
            val before = line.substringBefore("____").trimStart()
            val after = line.substringAfter("____")
            if (before.isNotBlank() || after.isNotBlank()) {
                val pattern = Regex(Regex.escape(before) + "(.+?)" + Regex.escape(after), RegexOption.IGNORE_CASE)
                val matches = exposures.flatMap { e -> (e.text + e.examples).mapNotNull { text ->
                    pattern.find(text)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotBlank() }?.let { it to e.id }
                } }
                if (matches.map { normalized(it.first) }.distinct().size == 1) {
                    val text = matches.first().first
                    val evidence = matches.map { it.second }.distinct()
                    val reason = "gap_in_previously_shown_sentence"
                    if (!gapWithBank) return MemoryAnswer(text, evidence = evidence, reason = reason)
                    val choice = question.options.indexOfFirst { normalized(it) == normalized(text) }
                    if (choice >= 0 && choice !in excluded) {
                        return MemoryAnswer(question.options[choice], choice, evidence, reason)
                    }
                }
            }
            if (gapWithBank) return MemoryAnswer()
        }
        if (lines.last().trim().equals("Qual é o nome de quem fala?", ignoreCase = true)) {
            val passage = lines.drop(1).dropLast(1).joinToString("\n")
            for (exposure in exposures) {
                val prefix = namingPrefix(exposure) ?: continue
                val pattern = Regex("""(?<!\p{L})(?i:${Regex.escape(prefix)})\s+(\p{Lu}[\p{L}\p{M}'’-]*)""")
                val names = pattern.findAll(passage).map { it.groupValues[1] }.distinct().toList()
                if (names.size == 1) {
                    return MemoryAnswer(names.single(), evidence = listOf("question:" + question.id, exposure.id),
                        reason = "name_extracted_with_taught_pattern")
                }
            }
            return MemoryAnswer()
        }
        // Copying is permitted only when the task explicitly supplies the text. It is not language acquisition.
        if (Regex("(?i)copie|transcreva|escreva a frase como aparece|escreva a express[aã]o de refer[eê]ncia").containsMatchIn(question.prompt)) {
            val supplied = question.prompt.substringAfterLast('\n').substringAfter(": ", question.prompt.substringAfterLast('\n')).trim()
            if (supplied != question.prompt && supplied.isNotBlank()) return MemoryAnswer(supplied, evidence = listOf("question:" + question.id), reason = "explicit_copy")
        }
        // A name slot is available only if the lesson explicitly taught a naming prefix plus a filled example.
        val name = Regex("nome [eé] ([\\p{L}-]+)", RegexOption.IGNORE_CASE).find(question.prompt)?.groupValues?.get(1)
        if (name != null) for (e in exposures) {
            val prefix = namingPrefix(e) ?: continue
            return MemoryAnswer("$prefix $name.", evidence = listOf(e.id), reason = "explicitly_taught_name_slot")
        }
        return MemoryAnswer()
    }
    fun finalAnswer(question: FinalPrompt): MemoryAnswer {
        if (question.language != language) return MemoryAnswer(reason = "wrong_language")
        val available = exposures.filter { it.unitId == question.unitId && it.surface == "model" &&
                (question.concepts.isEmpty() || it.text.firstOrNull() in question.concepts) }
            .flatMap { e -> e.examples.map { it to e.id } }.distinctBy { normalized(it.first) }
        if (available.size < question.requestedModels) return MemoryAnswer(reason = "insufficient_taught_models")
        val selected = (if (question.reverse) available.reversed() else available).take(question.requestedModels)
        return MemoryAnswer(selected.joinToString("\n") { it.first }, evidence = selected.map { it.second }.distinct(), reason = "taught_models_recombined")
    }
    fun snapshot() = kotlinx.serialization.json.Json.encodeToString(MemoryState(language, learner, exposures))
    companion object {
        fun restore(value: String): ClosedLessonMemory {
            val state = kotlinx.serialization.json.Json.decodeFromString<MemoryState>(value)
            return ClosedLessonMemory(state.language, state.learner).apply { state.exposures.forEach(::observe) }
        }
    }
}
