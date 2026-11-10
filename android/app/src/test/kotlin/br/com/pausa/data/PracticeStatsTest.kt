package br.com.pausa.data

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Test
import org.junit.Assert.*

class PracticeStatsTest {
    private val day=LocalDate.of(2026,11,4)
    private fun attempt(id:String, date:LocalDate, source:String="REVIEW", size:Int=5, evaluation:String="VERIFIED") = AttemptEntity(
        id,"DEMO","g",(1..size).map {"$it"},answers=List(size){1},rewardEligible=false,
        createdAt=date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        completedAt=date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),correct=size,source=source,evaluation=evaluation)
    @Test fun `practice days deduplicate sessions exclude small decks and future days`() {
        val stats=practiceStats(listOf(attempt("1",day),attempt("2",day,evaluation="SELF"),attempt("3",day.minusDays(1)),
            attempt("small",day.minusDays(2),size=2),attempt("future",day.plusDays(1))),emptyList(),day)
        assertEquals(2,stats.daysThisWeek);assertEquals(2,stats.sessionsToday)
        assertEquals(12,stats.verifiedCorrect);assertEquals(12,stats.verifiedTotal);assertEquals(5,stats.declaredRemembered)
    }
}
