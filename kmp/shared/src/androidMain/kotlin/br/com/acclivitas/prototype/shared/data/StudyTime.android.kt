package br.com.acclivitas.prototype.shared.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import java.util.UUID

actual fun defaultStudyClock(): StudyClock = object : StudyClock {
    override fun nowMillis(): Long = System.currentTimeMillis()

    override fun today(): LocalDate {
        val now = java.time.LocalDate.now()
        return LocalDate(now.year, now.monthValue, now.dayOfMonth)
    }

    override fun localNow(): LocalDateTime {
        val now = java.time.LocalDateTime.now()
        return LocalDateTime(
            date = LocalDate(now.year, now.monthValue, now.dayOfMonth),
            time = LocalTime(now.hour, now.minute, now.second, now.nano),
        )
    }
}

actual fun defaultIdGenerator(): IdGenerator = IdGenerator { UUID.randomUUID().toString() }
