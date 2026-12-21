package br.com.acclivitas.prototype.shared.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.jsonPrimitive

/** Private practice record. Never mapped to StudySession, a grade or a budget operation. */
@Serializable
internal data class FreeAttempt(
    val draft: String = "",
    val selectionStart: Int? = null,
    val selectionEnd: Int? = null,
    val composing: Boolean = false,
    val initial: String? = null,
    val hint: Int = 0,
    val revealed: Boolean = false,
    val assistedBefore: Boolean = false,
    val reason: String? = null,
    val presentedAt: Long = 0,
    val answeredAt: Long? = null,
    val reflected: Boolean = false,
)

@Serializable
internal data class FreeJournal(
    val position: Int = 0,
    val choices: Map<String, String> = emptyMap(),
    val attempts: Map<String, FreeAttempt> = emptyMap(),
    val helper: String? = null,
    val extra: String? = null,
    val intermediateStudy: String? = null,
    val reviewOpenedAt: Long? = null,
) {
    fun current(unit: CompetencyCandidateUnit): String? {
        helper?.let { return it }
        extra?.let { return it }
        val id = unit.sequence.getOrNull(position) ?: return when (position) {
            unit.sequence.size -> unit.synthesis.id
            else -> null
        }
        return choices[id] ?: id
    }

    fun choose(unit: CompetencyCandidateUnit, choice: String): FreeJournal {
        val id = unit.sequence[position]
        require(id !in choices && unit.alternatives.any { id in it.taskIds && choice in it.taskIds })
        return copy(choices = choices + (id to choice))
    }

    fun update(id: String, change: (FreeAttempt) -> FreeAttempt): FreeJournal {
        val old = attempts[id] ?: FreeAttempt()
        val next = change(old)
        require(old.initial == null || (old.initial == next.initial && old.answeredAt == next.answeredAt))
        return copy(attempts = attempts + (id to next))
    }

    fun canSubmit(id: String, now: Long): Boolean = attempts[id]?.let {
        !it.composing && it.presentedAt > 0 && now >= it.presentedAt && it.draft.isNotBlank() && it.initial == null
    } == true

    fun submit(id: String, now: Long): FreeJournal {
        require(canSubmit(id, now))
        return update(id) { it.copy(initial = it.draft, answeredAt = now) }
    }

    fun backFromActivity(): FreeJournal? = when {
        helper != null -> copy(helper = null)
        extra != null -> copy(extra = null)
        else -> null
    }

    fun reviewIds(unit: CompetencyCandidateUnit) = unit.reviewIds + unit.optionalReviewIds

    fun resume(unit: CompetencyCandidateUnit, now: Long): FreeJournal {
        require(position in 0..unit.sequence.size + 1)
        require(choices.all { (slot, task) ->
            unit.alternatives.any { it.defaultTaskId == slot && task in it.taskIds }
        })
        require(attempts.all { (id, attempt) ->
            (unit.prompt(id) != null || id == unit.synthesis.id) && attempt.hint in 0..4 &&
                attempt.presentedAt >= 0 && (attempt.initial == null) == (attempt.answeredAt == null) &&
                (attempt.answeredAt == null || attempt.presentedAt > 0 && attempt.answeredAt >= attempt.presentedAt)
        })
        // Recover the earliest unfinished step if an interrupted write advanced the cursor.
        val steps = unit.sequence + unit.synthesis.id
        val firstIncomplete = steps.take(position).indexOfFirst { slot ->
            val id = choices[slot] ?: slot
            unit.teaching(id) == null && attempts[id]?.initial.isNullOrBlank()
        }
        if (firstIncomplete >= 0) return copy(position = firstIncomplete, helper = null, extra = null)
        val origin = unit.sequence.getOrNull(position)?.let { choices[it] ?: it }
        val validHelper = helper?.takeIf { target ->
            extra == null && unit.routes.any { it["originTaskId"]?.jsonPrimitive?.content == origin &&
                it["helperTaskId"]?.jsonPrimitive?.content == target }
        }
        val validExtra = extra?.takeIf {
            position > unit.sequence.size && (it in unit.optionalPracticeIds ||
                it in reviewIds(unit) && reviewAvailable(unit, now))
        }
        return copy(helper = validHelper, extra = validExtra)
    }

    fun migrated(
        unit: CompetencyCandidateUnit, now: Long, oldOptionIds: Map<String, Map<String, String>> = emptyMap(),
    ): FreeJournal = copy(
        attempts = attempts.mapValues { (id, attempt) ->
            val prompt = unit.prompt(id)
            val draft = if (attempt.initial == null && prompt?.format == CandidateTaskFormat.CHOICE) {
                val optionId = oldOptionIds[id]?.get(attempt.draft)
                if (optionId != null) prompt.options.getOrNull(prompt.optionIds.indexOf(optionId)).orEmpty()
                else attempt.draft.takeIf { it in prompt.options }.orEmpty()
            } else attempt.draft
            attempt.copy(draft = draft, revealed = false)
        },
    ).resume(unit, now)

    fun skipToComparison(id: String): FreeJournal = update(id) {
        require(it.initial != null)
        it.copy(hint = 4, revealed = false)
    }

    fun advance(unit: CompetencyCandidateUnit, id: String): FreeJournal {
        require(current(unit) == id)
        require(unit.teaching(id) != null || attempts[id]?.initial != null)
        return when {
            helper != null -> copy(helper = null)
            extra != null -> copy(extra = null)
            else -> copy(position = position + 1)
        }
    }

    // A conservative practice window, never a research measure of retention.
    fun canReview(unit: CompetencyCandidateUnit, now: Long): Boolean {
        val synthesis = attempts[unit.synthesis.id] ?: return false
        if (synthesis.initial.isNullOrBlank()) return false
        val anchor = synthesis.answeredAt ?: return false
        if (synthesis.presentedAt <= 0 || anchor < synthesis.presentedAt) return false
        val days = unit.reviewIds.maxOfOrNull { unit.prompt(it)?.review?.requestedDelayDays ?: 0 } ?: return false
        return position > unit.sequence.size && now >= anchor && now - anchor >= days * 86_400_000L
    }

    fun reviewAvailable(unit: CompetencyCandidateUnit, now: Long): Boolean =
        intermediateStudy in setOf("Sim", "Não", "Prefiro não informar") &&
            reviewOpenedAt?.let { it <= now && canReview(unit, it) } == true

    fun summary(unit: CompetencyCandidateUnit): String {
        val answered = attempts.values.count { it.initial != null }
        val assisted = attempts.values.count { it.initial != null && it.assistedBefore }
        return "Unidade ${unit.unitId}\nRespostas registradas: $answered\nCom apoio antes do envio: $assisted\n" +
            "Revisões praticadas: ${(unit.reviewIds + unit.optionalReviewIds).count { attempts[it]?.initial != null }} de ${unit.reviewIds.size + unit.optionalReviewIds.size}\n" +
            "Estudo livre sem nota ou minutos. Aprendizagem não aferida."
    }
}
