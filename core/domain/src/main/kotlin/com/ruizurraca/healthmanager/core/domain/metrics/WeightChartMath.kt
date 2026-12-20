package com.ruizurraca.healthmanager.core.domain.metrics

import com.ruizurraca.healthmanager.core.model.WeightEntry
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.round

/**
 * The weight list's chart arithmetic (`[Q6]=A`): the axis always runs from the first entry to the last
 * one of the window, padded one unit each side so a flat series still has a visible band.
 */
object WeightChartMath {
    data class Axis(
        val minLabel: Double,
        val midLabel: Double,
        val maxLabel: Double,
        val xStart: LocalDate,
        val xEnd: LocalDate,
    )

    /** `min - 1` floored, `max + 1` ceiled, and the midpoint to one decimal. */
    fun axis(entries: List<WeightEntry>): Axis? {
        if (entries.isEmpty()) return null
        val sorted = entries.sortedBy { it.time }
        val first = sorted.first()
        val last = sorted.last()
        val min = entries.minOf { it.kg }
        val max = entries.maxOf { it.kg }
        val minLabel = floor(min - PAD)
        val maxLabel = ceil(max + PAD)
        val mid = round(((minLabel + maxLabel) / 2) * TEN) / TEN
        return Axis(
            minLabel = minLabel,
            midLabel = mid,
            maxLabel = maxLabel,
            xStart = first.localDate,
            xEnd = last.localDate,
        )
    }

    /** Latest minus oldest inside the window; `0.0` for a single entry. */
    fun change(entries: List<WeightEntry>): Double {
        if (entries.size < 2) return 0.0
        val sorted = entries.sortedBy { it.time }
        return newestFirst(sorted.first().kg, sorted.last().kg)
    }

    private fun newestFirst(
        oldestKg: Double,
        latestKg: Double,
    ): Double = latestKg - oldestKg

    private const val PAD = 1.0
    private const val TEN = 10.0
}
