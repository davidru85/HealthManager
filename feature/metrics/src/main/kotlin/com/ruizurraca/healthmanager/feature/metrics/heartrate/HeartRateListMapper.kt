package com.ruizurraca.healthmanager.feature.metrics.heartrate

import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import java.time.LocalDate

/** One list card: the day, its average, its range, its sample count and the resting line if any. */
data class HeartRateListRow(
    val date: LocalDate,
    val dayLabel: String,
    val average: String?,
    val range: String?,
    val samples: String,
    /** Null while P5-14 has not supplied a resting value; the line is then not composed. */
    val resting: String?,
)

/**
 * The list's pure mapping. The values are the stored daily summary, never a computation here; the
 * resting line appears only when the model has one, so the day P5-14 lands it needs no layout change.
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
                samples = labels.samples(formatters.formatBpm(day.samplesCount)),
                resting = day.restingBpm?.let { "${formatters.formatBpm(it)} ${labels.unit()}" },
            )
        }
}
