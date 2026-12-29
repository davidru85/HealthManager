package com.ruizurraca.healthmanager.feature.heartrate.heartrate

import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.HeartRateDay

/** The day detail's hero: the date, the average, the min–max caption and the resting value. */
data class HeartRateDayUi(
    val longDate: String,
    val average: String?,
    val range: String?,
    /** The day's mean resting value (ADR-027); null when the day has no resting readings. */
    val resting: String?,
    /** Null on a resting-only day: zero samples is the absence of a count, not a count of zero. */
    val samples: String?,
)

/**
 * The day's pure mapping. The average, the range, the resting value and the count are the stored
 * summary; the chart comes from P11-15's `HeartRateCardBox` unchanged, so there is never a second
 * heart-rate chart.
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
            resting = summary?.restingBpm?.let { "${formatters.formatBpm(it)} ${labels.unit()}" },
            samples =
                summary?.samplesCount?.takeIf { it > 0 }?.let { labels.samples(formatters.formatBpm(it)) },
        )
    }
}
