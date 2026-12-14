package com.ruizurraca.healthmanager.core.testing

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Fixed calendar for every test: "today" is 2026-12-15 and "day n" is 2026-12-n. */
object TestDates {
    private const val YEAR = 2026
    private const val MONTH = 12

    val TODAY: LocalDate = LocalDate.of(YEAR, MONTH, 15)
    val NOW: Instant = Instant.parse("2026-12-15T12:00:00Z")

    fun day(n: Int): LocalDate = LocalDate.of(YEAR, MONTH, n)

    fun atDay(
        n: Int,
        hour: Int = 12,
        minute: Int = 0,
        zone: ZoneId = ZoneOffset.UTC,
    ): Instant = day(n).atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant()
}
