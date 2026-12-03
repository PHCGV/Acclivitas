package br.com.pausa.core

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlin.random.Random

/** Local wall-clock times; the end is exclusive. */
class FocusWindow private constructor(
    val enabled: Boolean,
    val startMinute: Int,
    val endMinute: Int,
) {
    init {
        require(
            startMinute in 0 until MINUTES_PER_DAY &&
                endMinute in 0 until MINUTES_PER_DAY &&
                startMinute != endMinute,
        )
    }

    val durationMinutes: Int
        get() = if (startMinute < endMinute) {
            endMinute - startMinute
        } else {
            MINUTES_PER_DAY - startMinute + endMinute
        }

    fun withEnabled(enabled: Boolean): FocusWindow = FocusWindow(enabled, startMinute, endMinute)

    fun contains(now: LocalDateTime): Boolean {
        val minute = now.hour * 60 + now.minute
        return enabled && if (startMinute < endMinute) {
            minute in startMinute until endMinute
        } else {
            minute >= startMinute || minute < endMinute
        }
    }

    fun endsAt(now: LocalDateTime): LocalDateTime? {
        if (!contains(now)) return null
        val endTime = LocalTime(endMinute / 60, endMinute % 60)
        val end = LocalDateTime(now.date, endTime)
        return if (end <= now) LocalDateTime(now.date.plus(1, DateTimeUnit.DAY), endTime) else end
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FocusWindow) return false
        return enabled == other.enabled && startMinute == other.startMinute && endMinute == other.endMinute
    }

    override fun hashCode(): Int {
        var result = enabled.hashCode()
        result = 31 * result + startMinute
        result = 31 * result + endMinute
        return result
    }

    override fun toString(): String =
        "FocusWindow(enabled=$enabled, startMinute=$startMinute, endMinute=$endMinute)"

    companion object {
        const val MIN_DURATION_MINUTES = 15
        private const val MINUTES_PER_DAY = 24 * 60

        /** Creates or edits a focus window enforcing at least [MIN_DURATION_MINUTES]. */
        fun create(
            enabled: Boolean = false,
            startMinute: Int = 540,
            endMinute: Int = 600,
        ): FocusWindow = restore(enabled, startMinute, endMinute).also { window ->
            require(window.durationMinutes >= MIN_DURATION_MINUTES)
        }

        /** Restores a historical focus window, preserving durations under [MIN_DURATION_MINUTES]. */
        fun restore(
            enabled: Boolean,
            startMinute: Int,
            endMinute: Int,
        ): FocusWindow = FocusWindow(enabled, startMinute, endMinute)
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
    val questionId: String,
    val seen: Int = 0,
    val correct: Int = 0,
    val errors: Int = 0,
    val streak: Int = 0,
    val due: LocalDate? = null,
    val lastAnswered: Long = 0,
) {
    fun answer(right: Boolean, day: LocalDate, timestamp: Long): QuestionProgress {
        val nextStreak = if (right) (streak + 1).coerceAtMost(3) else 0
        val interval = if (!right || nextStreak == 1) 1 else if (nextStreak == 2) 3 else 7
        return copy(
            seen = seen + 1,
            correct = correct + if (right) 1 else 0,
            errors = errors + if (right) 0 else 1,
            streak = nextStreak,
            due = day.plus(interval, DateTimeUnit.DAY),
            lastAnswered = timestamp,
        )
    }
}

object ReviewRules {
    fun select(
        bank: List<Question>, progress: List<QuestionProgress>, day: LocalDate,
        previousIds: Set<String>, random: Random = Random.Default,
    ): List<Question> = selectById(bank, progress, day, previousIds, random) { it.id }

    fun selectStudyItems(
        bank: List<StudyItem>, progress: List<QuestionProgress>, day: LocalDate,
        previousIds: Set<String>, random: Random = Random.Default,
    ): List<StudyItem> = selectById(bank, progress, day, previousIds, random) { it.id }

    private fun <T> selectById(
        bank: List<T>, progress: List<QuestionProgress>, day: LocalDate,
        previousIds: Set<String>, random: Random, id: (T) -> String,
    ): List<T> {
        require(bank.size >= 5 && bank.map(id).distinct().size == bank.size)
        val byId = progress.associateBy { it.questionId }
        val available = bank.filter { id(it) !in previousIds }
        val due = available.filter { byId[id(it)]?.due?.let { date -> date <= day } == true }
            .sortedWith(compareBy({ byId[id(it)]!!.due }, { byId[id(it)]!!.lastAnswered }))
        val unseen = available.filter { byId[id(it)]?.seen.let { count -> count == null || count == 0 } }.shuffled(random)
        val chosen = (due.take(3) + unseen.take(2)).toMutableList()
        val remaining = (due + unseen + available.sortedBy { byId[id(it)]?.lastAnswered ?: 0 } + bank)
        remaining.forEach { item -> if (chosen.size < 5 && chosen.none { id(it) == id(item) }) chosen.add(item) }
        return chosen
    }
}
