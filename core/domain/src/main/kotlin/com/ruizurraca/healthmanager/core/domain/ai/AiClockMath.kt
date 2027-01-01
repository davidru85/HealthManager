package com.ruizurraca.healthmanager.core.domain.ai

import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Arithmetic on the 24-hour clock, where 23:30 and 00:30 are an hour apart and average to midnight. */
internal object AiClockMath {
    private const val MINUTES_PER_DAY = 1_440
    private const val SECONDS_PER_MINUTE = 60
    private const val RADIANS_PER_MINUTE = 2 * PI / MINUTES_PER_DAY

    /** The circular mean of the times, to the minute. [times] is not empty. */
    fun typical(times: List<LocalTime>): LocalTime {
        val angles = times.map { minuteOf(it) * RADIANS_PER_MINUTE }
        val mean = atan2(angles.sumOf { sin(it) }, angles.sumOf { cos(it) })
        val minutes = (mean / RADIANS_PER_MINUTE).roundToInt().mod(MINUTES_PER_DAY)
        return LocalTime.ofSecondOfDay(minutes.toLong() * SECONDS_PER_MINUTE)
    }

    /** The mean distance of the times to [center], the short way round. */
    fun spreadMinutes(
        times: List<LocalTime>,
        center: LocalTime,
    ): Long =
        times
            .map {
                val apart = abs(minuteOf(it) - minuteOf(center))
                minOf(apart, MINUTES_PER_DAY - apart)
            }.average()
            .roundToInt()
            .toLong()

    private fun minuteOf(time: LocalTime) = time.toSecondOfDay() / SECONDS_PER_MINUTE
}
