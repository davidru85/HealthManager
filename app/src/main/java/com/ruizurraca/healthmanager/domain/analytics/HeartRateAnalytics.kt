package com.ruizurraca.healthmanager.domain.analytics

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Aggregated heart-rate figures for a single calendar day, derived from every
 * sample recorded that day. [sampleCount] is 0 for a day with no readings (e.g.
 * an injected "today" placeholder), in which case the bpm fields are 0.
 */
data class DailyHeartRateSummary(
    val date: LocalDate,
    val avgBpm: Int,
    val minBpm: Int,
    val maxBpm: Int,
    val sampleCount: Int
) {
    val hasData: Boolean get() = sampleCount > 0
}

/**
 * Heart-rate statistics for one hour of a day, computed from the samples whose
 * timestamp falls in that hour. Used to plot the 24-hour line chart.
 */
data class HourlyHeartRate(
    val hour: Int,
    val avgBpm: Int,
    val minBpm: Int,
    val maxBpm: Int,
    val count: Int
)

/**
 * Pure, side-effect-free transformations used by the Heart Rate screens. Kept in
 * the domain layer so they can be unit tested without Android/Compose
 * dependencies. All aggregation is sample-based (each [HealthRecord.HeartRate]
 * carries its per-reading [HealthRecord.HeartRateSample]s), so records spanning
 * midnight are split onto the correct calendar day.
 */
object HeartRateAnalytics {

    /**
     * Groups every heart-rate sample by local calendar day, most recent day first.
     *
     * When [includeToday] is true a zero-valued entry for [today] is guaranteed to
     * be present and first, so the list always opens with "today" even before any
     * reading has been recorded.
     */
    fun groupByDay(
        records: List<HealthRecord.HeartRate>,
        zone: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zone),
        includeToday: Boolean = true
    ): List<DailyHeartRateSummary> {
        val summariesByDate = mutableMapOf<LocalDate, DailyHeartRateSummary>()

        records.forEach { record ->
            val date = record.startTime.atZone(zone).toLocalDate()
            val current = summariesByDate[date]
            if (current == null) {
                summariesByDate[date] = DailyHeartRateSummary(
                    date = date,
                    avgBpm = record.avgBpm,
                    minBpm = record.minBpm,
                    maxBpm = record.maxBpm,
                    sampleCount = record.samples.size
                )
            } else {
                val newCount = current.sampleCount + record.samples.size
                if (newCount > 0) {
                    val newAvg = ((current.avgBpm * current.sampleCount) + (record.avgBpm * record.samples.size)) / newCount
                    summariesByDate[date] = DailyHeartRateSummary(
                        date = date,
                        avgBpm = newAvg,
                        minBpm = minOf(current.minBpm, record.minBpm),
                        maxBpm = maxOf(current.maxBpm, record.maxBpm),
                        sampleCount = newCount
                    )
                }
            }
        }

        if (includeToday && !summariesByDate.containsKey(today)) {
            summariesByDate[today] = DailyHeartRateSummary(today, 0, 0, 0, 0)
        }

        return summariesByDate.values.sortedByDescending { it.date }
    }

    /**
     * Overall heart-rate summary for [date], or null when there are no samples on
     * that day. Mirrors a single entry of [groupByDay] without the today padding.
     */
    fun daySummary(
        records: List<HealthRecord.HeartRate>,
        date: LocalDate,
        zone: ZoneId = ZoneId.systemDefault()
    ): DailyHeartRateSummary? {
        val bpms = records
            .flatMap { it.samples }
            .filter { it.time.atZone(zone).toLocalDate() == date }
            .map { it.bpm }
        if (bpms.isEmpty()) return null
        return summaryOf(date, bpms)
    }

    /**
     * Buckets the samples of [date] into hourly statistics, returning one entry per
     * hour that has at least one reading, ordered by hour (0..23). Hours without
     * data are omitted so the chart can draw gaps between sparse readings.
     */
    fun hourlyBuckets(
        records: List<HealthRecord.HeartRate>,
        date: LocalDate,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<HourlyHeartRate> {
        return records
            .flatMap { it.samples }
            .filter { it.time.atZone(zone).toLocalDate() == date }
            .groupBy { it.time.atZone(zone).hour }
            .toSortedMap()
            .map { (hour, samples) ->
                val bpms = samples.map { it.bpm }
                HourlyHeartRate(
                    hour = hour,
                    avgBpm = bpms.average().roundToInt(),
                    minBpm = bpms.min(),
                    maxBpm = bpms.max(),
                    count = bpms.size
                )
            }
    }

    /**
     * Every heart-rate sample falling within the [start]..[end] window (both
     * inclusive), ordered chronologically. Used to plot the heart-rate trace of a
     * single exercise activity, whose samples may be spread across several
     * [HealthRecord.HeartRate] records.
     */
    fun samplesInRange(
        records: List<HealthRecord.HeartRate>,
        start: Instant,
        end: Instant
    ): List<HealthRecord.HeartRateSample> =
        records
            .filter { it.endTime.isAfter(start) && it.startTime.isBefore(end) }
            .flatMap { it.samples }
            .filter { !it.time.isBefore(start) && !it.time.isAfter(end) }
            .sortedBy { it.time }

    private fun summaryOf(date: LocalDate, bpms: List<Int>): DailyHeartRateSummary =
        DailyHeartRateSummary(
            date = date,
            avgBpm = bpms.average().roundToInt(),
            minBpm = bpms.min(),
            maxBpm = bpms.max(),
            sampleCount = bpms.size
        )
}
