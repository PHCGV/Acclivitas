package br.com.pausa.core

import java.time.LocalDate
import java.time.LocalDateTime

/** Local wall-clock times; the end is exclusive. */
data class FocusWindow(val enabled: Boolean = false, val startMinute: Int = 540, val endMinute: Int = 600) {
    init { require(startMinute in 0..1439 && endMinute in 0..1439 && startMinute != endMinute) }
    fun contains(now: LocalDateTime): Boolean {
        val minute = now.hour * 60 + now.minute
        return enabled && if (startMinute < endMinute) minute in startMinute until endMinute
            else minute >= startMinute || minute < endMinute
    }
    fun endsAt(now: LocalDateTime): LocalDateTime? {
        if (!contains(now)) return null
        val end = now.toLocalDate().atStartOfDay().plusMinutes(endMinute.toLong())
        return if (end <= now) end.plusDays(1) else end
    }
}

enum class AccessDecision {
    PAUSED, UNSELECTED, FOCUS, EXHAUSTED, ALLOWED;
    val restricted get() = this == FOCUS || this == EXHAUSTED
    companion object {
        fun evaluate(active: Boolean, selected: Boolean, remainingMs: Long, focus: FocusWindow, now: LocalDateTime) = when {
            !active -> PAUSED
            !selected -> UNSELECTED
            focus.contains(now) -> FOCUS
            remainingMs <= 0 -> EXHAUSTED
            else -> ALLOWED
        }
    }
}

data class QuestionProgress(
    val questionId: String, val seen: Int = 0, val correct: Int = 0, val errors: Int = 0,
    val streak: Int = 0, val due: LocalDate? = null, val lastAnswered: Long = 0,
) {
    fun answer(right: Boolean, day: LocalDate, timestamp: Long): QuestionProgress {
        val nextStreak = if (right) (streak + 1).coerceAtMost(3) else 0
        val interval = if (!right || nextStreak == 1) 1L else if (nextStreak == 2) 3L else 7L
        return copy(seen = seen + 1, correct = correct + if (right) 1 else 0,
            errors = errors + if (right) 0 else 1, streak = nextStreak,
            due = day.plusDays(interval), lastAnswered = timestamp)
    }
}

object ReviewRules {
    fun select(bank: List<Question>, progress: List<QuestionProgress>, day: LocalDate, previousIds: Set<String>): List<Question> {
        require(bank.size >= 5 && bank.map { it.id }.distinct().size == bank.size)
        val byId = progress.associateBy { it.questionId }
        val available = bank.filter { it.id !in previousIds }
        val due = available.filter { byId[it.id]?.due?.let { date -> date <= day } == true }
            .sortedWith(compareBy({ byId[it.id]!!.due }, { byId[it.id]!!.lastAnswered }))
        val unseen = available.filter { byId[it.id]?.seen.let { count -> count == null || count == 0 } }.shuffled()
        val chosen = (due.take(3) + unseen.take(2)).toMutableList()
        val remaining = (due + unseen + available.sortedBy { byId[it.id]?.lastAnswered ?: 0 } + bank)
        remaining.forEach { if (chosen.size < 5 && chosen.none { q -> q.id == it.id }) chosen.add(it) }
        return chosen
    }
}
