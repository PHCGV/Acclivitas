package br.com.acclivitas.prototype.shared.data

import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Clock and local calendar source injected into [RoomStudyRepository]. */
interface StudyClock {
    fun nowMillis(): Long
    fun today(): LocalDate
    fun localNow(): LocalDateTime
}

/** Identifier generator injected into [RoomStudyRepository]. */
fun interface IdGenerator {
    fun nextId(): String
}

@OptIn(ExperimentalTime::class)
internal fun localDateTimeFromEpochMillis(
    epochMillis: Long,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
): LocalDateTime = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(timeZone)

expect fun defaultStudyClock(): StudyClock

expect fun defaultIdGenerator(): IdGenerator
