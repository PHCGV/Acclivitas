package br.com.pausa.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class PracticeStats(val daysThisWeek:Int, val sessionsToday:Int, val reviewDaysThisWeek:Int,
    val unitsThisWeek:Int, val verifiedCorrect:Int, val verifiedTotal:Int,
    val declaredRemembered:Int, val declaredTotal:Int, val earnedTodayMs:Long)

/** Counts activity, not proficiency. The caller supplies only the selected time mode's data. */
fun practiceStats(attempts:List<AttemptEntity>, completions:List<LessonCompletionEntity>, today:LocalDate = LocalDate.now()):PracticeStats {
    fun date(timestamp:Long)=Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
    val monday=today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val finished=attempts.filter {it.completedAt!=null && date(it.completedAt)<=today}
    val sessions=finished.filter {it.questionIds.size==5 && it.answers.size==5}
    val week=sessions.filter {date(it.completedAt!!) in monday..today}
    val verified=finished.filter {it.evaluation=="VERIFIED"}
    val declared=finished.filter {it.evaluation=="SELF"}
    return PracticeStats(week.map {date(it.completedAt!!)}.distinct().size,sessions.count {date(it.completedAt!!)==today},
        week.filter {it.source=="REVIEW"}.map {date(it.completedAt!!)}.distinct().size,
        completions.count {it.lessonId.endsWith(":4") && date(it.completedAt) in monday..today},
        verified.sumOf {it.correct ?: 0},verified.sumOf {it.answers.size},declared.sumOf {it.correct ?: 0},
        declared.sumOf {it.answers.size},finished.filter {date(it.completedAt!!)==today}.sumOf {it.grantedMs})
}
