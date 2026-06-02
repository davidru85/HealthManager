package com.ruizurraca.healthmanager.domain.analytics

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.model.HealthRecord.SleepStageType
import java.time.LocalDate
import java.time.ZoneId

/**
 * Aggregated duration for one sleep phase across a night, with its share of the
 * total recorded phase time.
 */
data class SleepPhaseSlice(
    val type: SleepStageType,
    val minutes: Long,
    val fraction: Float
)

/**
 * Total sleep recorded for a single calendar day, used by the 7-day duration bar
 * chart. [totalMinutes] is 0 for days with no recorded sleep.
 */
data class DailySleepDuration(
    val date: LocalDate,
    val totalMinutes: Long
) {
    val hasData: Boolean get() = totalMinutes > 0
}

/**
 * Pure transformations for the sleep phase visualization. Kept in the domain
 * layer for unit testing.
 */
object SleepAnalytics {

    /**
     * Canonical display order for phases, from lightest/awake to deepest, so the
     * stacked bar and legend always render consistently.
     */
    val displayOrder: List<SleepStageType> = listOf(
        SleepStageType.AWAKE,
        SleepStageType.REM,
        SleepStageType.LIGHT,
        SleepStageType.DEEP,
        SleepStageType.SLEEPING,
        SleepStageType.OUT_OF_BED,
        SleepStageType.UNKNOWN
    )

    /**
     * Sums stage durations by type and returns one slice per phase present, in
     * [displayOrder]. Fractions are relative to the total recorded stage time and
     * sum to ~1.0. Returns an empty list when no stages were recorded.
     */
    fun phaseDurations(stages: List<HealthRecord.SleepStage>): List<SleepPhaseSlice> {
        val totalsByType = stages.groupBy { it.type }
            .mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
            .filterValues { it > 0 }

        val total = totalsByType.values.sum()
        if (total <= 0) return emptyList()

        return displayOrder.mapNotNull { type ->
            val minutes = totalsByType[type] ?: return@mapNotNull null
            SleepPhaseSlice(
                type = type,
                minutes = minutes,
                fraction = minutes.toFloat() / total.toFloat()
            )
        }
    }

    /** Total recorded stage time in minutes (sum across all phases). */
    fun totalStageMinutes(stages: List<HealthRecord.SleepStage>): Long =
        stages.sumOf { it.durationMinutes }

    /**
     * Total sleep duration per day for the [days]-day window ending at [today]
     * (defaults to the last 7 days), oldest day first so the bars read left to
     * right. Each session is attributed to its wake-up day (the local date of its
     * [HealthRecord.Sleep.endTime]); multiple sessions on the same day are summed.
     * Days without any sleep are included with a 0 total.
     */
    fun dailyDurations(
        sessions: List<HealthRecord.Sleep>,
        zone: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zone),
        days: Int = 7
    ): List<DailySleepDuration> {
        val minutesByDate = sessions
            .groupBy { it.endTime.atZone(zone).toLocalDate() }
            .mapValues { (_, recs) -> recs.sumOf { it.durationMinutes } }

        val start = today.minusDays((days - 1).toLong())
        return (0 until days).map { offset ->
            val date = start.plusDays(offset.toLong())
            DailySleepDuration(date, minutesByDate[date] ?: 0L)
        }
    }
}
