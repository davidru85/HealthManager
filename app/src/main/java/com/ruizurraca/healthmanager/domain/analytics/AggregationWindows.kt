package com.ruizurraca.healthmanager.domain.analytics

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** An inclusive span of calendar days. */
data class DateRange(val start: LocalDate, val endInclusive: LocalDate)

/**
 * Pure date-window helpers shared by the Health Connect aggregation paths. Kept in the domain
 * layer so they can be unit tested without Android dependencies.
 */
object AggregationWindows {

    /**
     * Every local calendar day that the span [start]..[end] touches.
     *
     * [end] is treated as exclusive, so a record finishing exactly at midnight belongs only to
     * the day it started in. Getting this wrong would make every deletion refresh an extra,
     * innocent day.
     */
    fun affectedDates(start: Instant, end: Instant, zone: ZoneId): Set<LocalDate> {
        val first = start.atZone(zone).toLocalDate()
        val lastInstant = if (end.isAfter(start)) end.minusNanos(1) else start
        val last = lastInstant.atZone(zone).toLocalDate()
        if (last.isBefore(first)) return setOf(first)
        return generateSequence(first) { it.plusDays(1) }
            .takeWhile { !it.isAfter(last) }
            .toSet()
    }

    /**
     * Splits `[startDate, endDateExclusive)` into inclusive sub-ranges of at most [chunkDays]
     * days each. Aggregation responses cross a Binder transaction in one piece, so a single
     * request spanning hundreds of daily buckets risks `TransactionTooLargeException`.
     */
    fun chunk(
        startDate: LocalDate,
        endDateExclusive: LocalDate,
        chunkDays: Long
    ): List<DateRange> {
        require(chunkDays > 0) { "chunkDays must be positive, was $chunkDays" }
        val ranges = mutableListOf<DateRange>()
        var cursor = startDate
        val lastDay = endDateExclusive.minusDays(1)
        while (cursor.isBefore(endDateExclusive)) {
            val candidate = cursor.plusDays(chunkDays - 1)
            val endInclusive = if (candidate.isAfter(lastDay)) lastDay else candidate
            ranges += DateRange(cursor, endInclusive)
            cursor = endInclusive.plusDays(1)
        }
        return ranges
    }

    /** Inclusive sequence of days from [start] through [endInclusive]. */
    fun datesBetween(start: LocalDate, endInclusive: LocalDate): List<LocalDate> =
        if (endInclusive.isBefore(start)) {
            emptyList()
        } else {
            generateSequence(start) { it.plusDays(1) }
                .takeWhile { !it.isAfter(endInclusive) }
                .toList()
        }
}
