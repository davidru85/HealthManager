package com.ruizurraca.healthmanager.core.domain.sync

import java.time.LocalDate

/** Sorts and de-duplicates the days, then splits them into contiguous groups no longer than [maxLength]. */
fun groupContiguousDays(
    days: List<LocalDate>,
    maxLength: Int,
): List<ClosedRange<LocalDate>> {
    require(maxLength >= 1) { "maxLength must be at least 1" }
    if (days.isEmpty()) return emptyList()
    val groups = mutableListOf<ClosedRange<LocalDate>>()
    val ordered = days.distinct().sorted()
    var start = ordered.first()
    var previous = start
    ordered.drop(1).forEach { day ->
        val continues = day == previous.plusDays(1)
        val tooLong = start.plusDays((maxLength - 1).toLong()) < day
        if (!continues || tooLong) {
            groups += start..previous
            start = day
        }
        previous = day
    }
    groups += start..previous
    return groups
}
