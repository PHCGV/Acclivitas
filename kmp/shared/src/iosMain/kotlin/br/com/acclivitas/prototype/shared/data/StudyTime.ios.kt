package br.com.acclivitas.prototype.shared.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import platform.Foundation.NSDate
import platform.Foundation.NSUUID
import platform.Foundation.timeIntervalSince1970

actual fun defaultStudyClock(): StudyClock = object : StudyClock {
    override fun nowMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

    override fun today(): LocalDate = localNow().date

    override fun localNow(): LocalDateTime =
        localDateTimeFromEpochMillis(nowMillis(), TimeZone.currentSystemDefault())
}

actual fun defaultIdGenerator(): IdGenerator = IdGenerator { NSUUID().UUIDString }
