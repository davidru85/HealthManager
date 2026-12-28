package com.ruizurraca.healthmanager.feature.metrics.sleep

import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.metrics.SleepDetailMath
import com.ruizurraca.healthmanager.core.model.SleepDetail
import com.ruizurraca.healthmanager.core.model.SleepStageGroup

/** One group's row in the breakdown: its name key, its duration and its floored percent. */
data class SleepBreakdownRow(
    val group: SleepStageGroup,
    val duration: String,
    val percent: String,
)

/** One row of the night progression: the group's name and its merged blocks, in order. */
data class SleepProgressionRow(
    val group: SleepStageGroup,
    val blocks: List<SleepBlock>,
)

/** One block of a progression row, in normalised positions across the night. */
data class SleepBlock(
    val fromFraction: Float,
    val toFraction: Float,
)

data class SleepDetailUi(
    val wakeDate: String,
    val times: String,
    val total: String,
    val hasStages: Boolean,
    val proportion: List<Pair<SleepStageGroup, Float>>,
    val progression: List<SleepProgressionRow>,
    val breakdown: List<SleepBreakdownRow>,
)

/**
 * The night detail's pure mapping. The header uses the wake date (`[Q2]=A`, ADR-012), the total is
 * the time asleep (`[Q1]=A`), and both denominators stay where the math put them: the bar divides by
 * the sum of the groups, the percentages by time in bed.
 */
class SleepDetailMapper(
    private val formatters: Formatters,
    private val dates: DateFormatters,
) {
    fun map(detail: SleepDetail): SleepDetailUi {
        val segments = SleepDetailMath.segments(detail)
        val percentages = SleepDetailMath.percentages(detail)
        val span = detail.inBed.toMillis().coerceAtLeast(1L)
        val progression =
            SleepStageGroup.entries.map { group ->
                SleepProgressionRow(
                    group = group,
                    blocks =
                        segments
                            .filter { it.group == group }
                            .map { segment ->
                                SleepBlock(
                                    fromFraction =
                                        fraction(
                                            segment.start.toEpochMilli() - detail.start.toEpochMilli(),
                                            span,
                                        ),
                                    toFraction =
                                        fraction(
                                            segment.end.toEpochMilli() - detail.start.toEpochMilli(),
                                            span,
                                        ),
                                )
                            },
                )
            }
        return SleepDetailUi(
            wakeDate = dates.longDate(detail.wakeDate),
            times =
                "${dates.time(detail.start, detail.startOffsetSeconds)} - " +
                    dates.time(detail.end, detail.endOffsetSeconds),
            total = formatters.formatDuration(detail.duration),
            // No stages at all, or only SLEEPING/UNKNOWN, replaces the bar and the breakdown.
            hasStages = detail.breakdown.keys.any { it != SleepStageGroup.LIGHT } || detail.breakdown.size > 1,
            proportion = SleepDetailMath.proportion(detail),
            progression = progression,
            breakdown =
                SleepStageGroup.entries.mapNotNull { group ->
                    detail.breakdown[group]?.let { duration ->
                        SleepBreakdownRow(
                            group = group,
                            duration = formatters.formatDuration(duration),
                            percent = formatters.formatPercent(percentages[group] ?: 0),
                        )
                    }
                },
        )
    }

    private fun fraction(
        elapsedMs: Long,
        span: Long,
    ): Float = (elapsedMs.toFloat() / span.toFloat()).coerceIn(0f, 1f)
}
