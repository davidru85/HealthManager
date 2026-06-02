package com.ruizurraca.healthmanager.domain.analytics

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.model.HealthRecord.SleepStageType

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
}
