package com.ruizurraca.healthmanager.feature.heartrate.heartrate

import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import java.time.LocalDate

/** One list card: the day, its average, its range, its sample count and its resting line, if any. */
data class HeartRateListRow(
    val date: LocalDate,
    val dayLabel: String,
    val average: String?,
    val range: String?,
    /** Null on a day that exists only as resting readings (ADR-027): zero is not a count of anything. */
    val samples: String?,
    /** The day's mean resting value when it has readings; the line is not composed otherwise. */
    val resting: String?,
)

/**
 * The list's pure mapping. The values are the stored daily summary, never a computation here; the
 * resting line appears only when the model has one, and the count only when there are samples.
 */
class HeartRateListMapper(
    private val formatters: Formatters,
    private val dates: DateFormatters,
    private val labels: HeartRateListLabels,
) {
    fun rows(days: List<HeartRateDaily>): List<HeartRateListRow> =
        days.map { day ->
            HeartRateListRow(
                date = day.date,
                dayLabel = dates.listDayLabel(day.date),
                average = day.avgBpm?.let { "${formatters.formatBpm(it)} ${labels.unit()}" },
                range =
                    day.minBpm?.let { min ->
                        day.maxBpm?.let { max -> labels.range(formatters.formatBpm(min), formatters.formatBpm(max)) }
                    },
                samples = day.samplesCount.takeIf { it > 0 }?.let { labels.samples(formatters.formatBpm(it)) },
                resting = day.restingBpm?.let { "${formatters.formatBpm(it)} ${labels.unit()}" },
            )
        }
}
