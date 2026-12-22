package com.ruizurraca.healthmanager.core.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/** The only place that turns instants and record offsets into local dates. */
class DayAssigner(
    private val deviceZone: () -> ZoneId,
) {
    /** The zone in use right now, read on every call so a change is honoured. */
    fun currentZone(): ZoneId = deviceZone()

    /**
     * Local date of [instant] using [offsetSeconds] when known, else the current device zone. The
     * provider is read on every call so a zone change is honoured.
     */
    fun localDate(
        instant: Instant,
        offsetSeconds: Int?,
    ): LocalDate =
        when (offsetSeconds) {
            null -> instant.atZone(deviceZone()).toLocalDate()
            else -> instant.atOffset(ZoneOffset.ofTotalSeconds(offsetSeconds)).toLocalDate()
        }

    /** Date of the session end (ADR-012): no end-exclusive adjustment. */
    fun wakeDate(
        end: Instant,
        endOffsetSeconds: Int?,
    ): LocalDate = localDate(end, endOffsetSeconds)

    /** Wall-clock time of [instant]: the record's own offset first, the device zone when it has none. */
    fun localTime(
        instant: Instant,
        offsetSeconds: Int?,
    ): LocalTime =
        when (offsetSeconds) {
            null -> instant.atZone(deviceZone()).toLocalTime()
            else -> instant.atOffset(ZoneOffset.ofTotalSeconds(offsetSeconds)).toLocalTime()
        }

    /**
     * First and last local date touched by an interval. The end is exclusive, so an interval ending
     * exactly at local midnight does not touch that day; an empty interval is a single day.
     */
    fun daysSpanned(
        start: Instant,
        startOffsetSeconds: Int?,
        end: Instant,
        endOffsetSeconds: Int?,
    ): ClosedRange<LocalDate> {
        val first = localDate(start, startOffsetSeconds)
        if (end <= start) return first..first
        return first..localDate(end.minusMillis(LAST_MILLISECOND), endOffsetSeconds)
    }

    private companion object {
        const val LAST_MILLISECOND = 1L
    }
}
