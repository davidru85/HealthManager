package com.ruizurraca.healthmanager.feature.metrics.heartrate

import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.HeartRateDay

/** The day detail's hero: the date, the average and the min–max caption. */
data class HeartRateDayUi(
    val longDate: String,
    val average: String?,
    val range: String?,
)

/**
 * The day's pure mapping. The average and the range are the stored summary; the chart comes from
 * P11-15's `HeartRateCardBox` unchanged, so there is never a second heart-rate chart.
 */
class HeartRateDayMapper(
    private val formatters: Formatters,
    private val dates: DateFormatters,
    private val labels: HeartRateListLabels,
) {
    fun map(day: HeartRateDay): HeartRateDayUi {
        val summary = day.summary
        return HeartRateDayUi(
            longDate = dates.longDate(day.date),
            average = summary?.avgBpm?.let { "${formatters.formatBpm(it)} ${labels.unit()}" },
            range =
                summary?.minBpm?.let { min ->
                    summary.maxBpm?.let { max ->
                        labels.range(formatters.formatBpm(min), formatters.formatBpm(max))
                    }
                },
        )
    }
}
