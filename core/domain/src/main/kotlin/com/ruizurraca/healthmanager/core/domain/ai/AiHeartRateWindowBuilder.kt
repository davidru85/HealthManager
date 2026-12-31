package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.model.HeartRatePoint
import com.ruizurraca.healthmanager.core.model.HeartRateRange
import com.ruizurraca.healthmanager.core.model.ai.AiBudget
import com.ruizurraca.healthmanager.core.model.ai.AiHeartRateHour
import com.ruizurraca.healthmanager.core.model.ai.AiHeartRateSegment
import com.ruizurraca.healthmanager.core.model.ai.AiHeartRateWindow
import java.time.Duration
import java.time.ZoneId
import kotlin.math.roundToInt

/** Summarises the readings of one interval: equal slices for a session or night, local hours for a day. */
internal object AiHeartRateWindowBuilder {
    private const val FULL_SEGMENTS = 12
    private const val COMPACT_SEGMENTS = 6

    fun window(
        range: HeartRateRange,
        budget: AiBudget,
        startOffsetSeconds: Int?,
        zone: ZoneId,
    ): AiHeartRateWindow {
        val count = if (budget == AiBudget.FULL) FULL_SEGMENTS else COMPACT_SEGMENTS
        val total = Duration.between(range.start, range.end).toMillis()
        val slices =
            range.points.groupBy { point ->
                val elapsed = Duration.between(range.start, point.time).toMillis()
                if (total <= 0) 0 else (elapsed * count / total).toInt().coerceIn(0, count - 1)
            }
        return AiHeartRateWindow(
            minBpm = range.minBpm,
            avgBpm = range.avgBpm,
            maxBpm = range.maxBpm,
            minAt = wallClock(range.points.minBy { it.bpm }.time, startOffsetSeconds, zone),
            maxAt = wallClock(range.points.maxBy { it.bpm }.time, startOffsetSeconds, zone),
            segments =
                slices.entries.sortedBy { it.key }.map { (index, points) ->
                    val start = range.start.plusMillis(total * index / count)
                    val stats = stats(points)
                    AiHeartRateSegment(
                        wallClock(start, startOffsetSeconds, zone),
                        stats.min,
                        stats.avg,
                        stats.max,
                    )
                },
        )
    }

    fun hourly(
        range: HeartRateRange,
        zone: ZoneId,
    ): List<AiHeartRateHour> =
        range.points
            .groupBy { wallClock(it.time, null, zone).hour }
            .entries
            .sortedBy { it.key }
            .map { (hour, points) ->
                val stats = stats(points)
                AiHeartRateHour(hour, stats.min, stats.avg, stats.max)
            }

    private data class Stats(
        val min: Int,
        val avg: Int,
        val max: Int,
    )

    private fun stats(points: List<HeartRatePoint>) =
        Stats(
            min = points.minOf { it.bpm }.roundToInt(),
            avg = points.map { it.bpm }.average().roundToInt(),
            max = points.maxOf { it.bpm }.roundToInt(),
        )
}
