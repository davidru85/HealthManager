package com.ruizurraca.healthmanager.core.domain.metrics

import com.ruizurraca.healthmanager.core.model.SleepDetail
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.SleepStageSegment
import java.time.Duration

/**
 * Both denominators of the night detail, kept apart on purpose: the bar divides by the sum of the
 * groups (a night that does not cover its whole span still draws a full bar), the percentages divide
 * by time in bed and are floored (they may add up to 99).
 */
object SleepDetailMath {
    /** Merged per contiguous group: two adjacent LIGHT stages are one block, never two. */
    fun segments(detail: SleepDetail): List<SleepStageSegment> {
        val sorted = detail.segments.sortedBy { it.start }
        val merged = mutableListOf<SleepStageSegment>()
        sorted.forEach { segment ->
            val last = merged.lastOrNull()
            if (last != null && last.group == segment.group && !segment.start.isAfter(last.end)) {
                merged[merged.lastIndex] =
                    if (segment.end.isAfter(last.end)) {
                        last.copy(end = segment.end)
                    } else {
                        last
                    }
            } else {
                merged += segment
            }
        }
        return merged
    }

    /** Denominator is the sum of the groups present: a stage outside the span still gets its share. */
    fun proportion(detail: SleepDetail): List<Pair<SleepStageGroup, Float>> {
        val totals =
            SleepStageGroup.entries
                .mapNotNull { group ->
                    detail.breakdown[group]?.let { group to it }
                }
        val totalMinutes = totals.sumOf { it.second.toMinutes() }
        if (totalMinutes == 0L) return emptyList()
        return totals.map { (group, duration) ->
            group to (duration.toMinutes().toFloat() / totalMinutes.toFloat())
        }
    }

    /** Denominator is time in bed, floored: the four may not add to 100, and that is asserted. */
    fun percentages(detail: SleepDetail): Map<SleepStageGroup, Int> {
        val inBed = detail.inBed.toMinutes()
        if (inBed == 0L) return emptyMap()
        return detail.breakdown.mapValues { (_, duration) ->
            (duration.toMinutes() * PERCENT / inBed).toInt()
        }
    }

    private const val PERCENT = 100
}
