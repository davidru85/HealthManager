package com.ruizurraca.healthmanager.domain.analytics

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Aggregated step totals for a single calendar day, plus the raw records that
 * compose it (kept so the hourly detail view can be rendered without re-querying).
 */
data class DailyStepsSummary(
    val date: LocalDate,
    val totalSteps: Long,
    val records: List<HealthRecord.Steps>
)

/**
 * Pure, side-effect-free transformations used by the Steps screens. Kept in the
 * domain layer so they can be unit tested without Android/Compose dependencies.
 */
object StepsAnalytics {

    /**
     * Groups raw step records by local calendar day, most recent day first.
     *
     * When [includeToday] is true a zero-valued entry for [today] is guaranteed to
     * be present and first, so the list always opens with "today" even before any
     * steps have been recorded.
     */
    fun groupByDay(
        records: List<HealthRecord.Steps>,
        zone: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zone),
        includeToday: Boolean = true
    ): List<DailyStepsSummary> {
        val byDate = records.groupBy { it.startTime.atZone(zone).toLocalDate() }
            .mapValues { (date, recs) ->
                DailyStepsSummary(
                    date = date,
                    totalSteps = recs.sumOf { it.count },
                    records = recs.sortedBy { it.startTime }
                )
            }
            .toMutableMap()

        if (includeToday && !byDate.containsKey(today)) {
            byDate[today] = DailyStepsSummary(today, 0L, emptyList())
        }

        return byDate.values.sortedByDescending { it.date }
    }

    /**
     * Distributes step records across 24 hourly buckets (index 0 = 00:00–01:00 …
     * index 23 = 23:00–00:00) for the given [date]. A record that spans multiple
     * hours has its count split proportionally to the time it overlaps each hour,
     * so totals are preserved across the day. Records (or portions of records)
     * outside [date] are ignored.
     */
    fun hourlyBuckets(
        records: List<HealthRecord.Steps>,
        date: LocalDate,
        zone: ZoneId = ZoneId.systemDefault()
    ): LongArray {
        val buckets = LongArray(HOURS_PER_DAY)
        val dayStart = date.atStartOfDay(zone).toInstant()
        val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant()
        for (record in records) {
            distributeRecord(record, date, zone, dayStart, dayEnd, buckets)
        }
        return buckets
    }

    /** Adds a single record's hourly contribution into [buckets] for [date]. */
    @Suppress("LongParameterList")
    private fun distributeRecord(
        record: HealthRecord.Steps,
        date: LocalDate,
        zone: ZoneId,
        dayStart: Instant,
        dayEnd: Instant,
        buckets: LongArray
    ) {
        // Skip records that don't touch this day at all.
        if (!record.endTime.isAfter(dayStart) || !record.startTime.isBefore(dayEnd)) {
            return
        }

        // The proportion is always relative to the record's FULL duration, so a
        // record that straddles midnight contributes only the share of its count
        // that overlaps the queried day.
        val fullMinutes = Duration.between(record.startTime, record.endTime).toMinutes()
        if (fullMinutes <= 0) {
            // Instantaneous record: attribute the whole count to its own hour.
            if (!record.startTime.isBefore(dayStart) && record.startTime.isBefore(dayEnd)) {
                buckets[record.startTime.atZone(zone).hour] += record.count
            }
            return
        }

        val fullyInsideDay = !record.startTime.isBefore(dayStart) && !record.endTime.isAfter(dayEnd)
        var distributed = 0L
        var lastHour = -1
        for (hour in 0 until HOURS_PER_DAY) {
            val hourStart = date.atStartOfDay(zone).plusHours(hour.toLong()).toInstant()
            val hourEnd = hourStart.plus(Duration.ofHours(1))
            val overlapStart = maxOf(record.startTime, hourStart)
            val overlapEnd = minOf(record.endTime, hourEnd)
            if (overlapStart.isBefore(overlapEnd)) {
                val overlapMinutes = Duration.between(overlapStart, overlapEnd).toMinutes()
                val portion = record.count * overlapMinutes / fullMinutes
                buckets[hour] += portion
                distributed += portion
                lastHour = hour
            }
        }
        // For records wholly within the day, push any integer-rounding remainder
        // into the last overlapping hour so the day total is exactly preserved.
        // (For straddling records the un-distributed part belongs to another day.)
        if (fullyInsideDay && lastHour >= 0) {
            buckets[lastHour] += record.count - distributed
        }
    }

    /** Running cumulative sum of [hourly], i.e. steps accumulated up to end of each hour. */
    fun cumulative(hourly: LongArray): LongArray {
        val result = LongArray(hourly.size)
        var running = 0L
        for (i in hourly.indices) {
            running += hourly[i]
            result[i] = running
        }
        return result
    }

    private const val HOURS_PER_DAY = 24
}
