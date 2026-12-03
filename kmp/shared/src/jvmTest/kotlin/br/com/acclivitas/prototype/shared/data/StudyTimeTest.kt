package br.com.acclivitas.prototype.shared.data

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

class StudyTimeTest {
    @Test
    fun `epoch millis converts to gregorian local date time across timezones and midnight crossings`() {
        val epochZero = 0L
        assertEquals(
            LocalDateTime(1970, 1, 1, 0, 0, 0),
            localDateTimeFromEpochMillis(epochZero, TimeZone.UTC),
        )
        assertEquals(
            LocalDateTime(1969, 12, 31, 21, 0, 0),
            localDateTimeFromEpochMillis(epochZero, TimeZone.of("America/Sao_Paulo")),
        )

        val nov27TwoThirtyUtc = 1_795_746_600_000L
        val saoPaulo = TimeZone.of("America/Sao_Paulo")
        assertEquals(
            LocalDateTime(2026, 11, 27, 2, 30, 0),
            localDateTimeFromEpochMillis(nov27TwoThirtyUtc, TimeZone.UTC),
        )
        assertEquals(
            LocalDateTime(2026, 11, 26, 23, 30, 0),
            localDateTimeFromEpochMillis(nov27TwoThirtyUtc, saoPaulo),
        )
        assertEquals(
            LocalDateTime(2026, 11, 27, 0, 0, 0),
            localDateTimeFromEpochMillis(nov27TwoThirtyUtc + 30 * 60_000L, saoPaulo),
        )

        val nov27FifteenThirtyUtc = 1_795_793_400_000L
        val tokyo = TimeZone.of("Asia/Tokyo")
        assertEquals(
            LocalDateTime(2026, 11, 28, 0, 30, 0),
            localDateTimeFromEpochMillis(nov27FifteenThirtyUtc, tokyo),
        )
    }
}
