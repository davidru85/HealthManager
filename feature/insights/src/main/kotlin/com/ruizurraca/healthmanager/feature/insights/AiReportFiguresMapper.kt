package com.ruizurraca.healthmanager.feature.insights

import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.model.ExerciseType
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import com.ruizurraca.healthmanager.core.model.ai.AiSleep
import com.ruizurraca.healthmanager.core.model.ai.AiUsual
import com.ruizurraca.healthmanager.core.ui.LabeledBar
import com.ruizurraca.healthmanager.core.ui.LinePoint
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

private const val WEEK = 7
private const val CHART_WEEKS = 8
private const val TREND_POINTS = 30
private const val LAST_HOUR = 23f

/** The tiles and the chart of `docs/tasks/P19.md` §15. A figure without data is left out. */
class AiReportFiguresMapper(
    private val format: Formatters,
) {
    private val text = AiFigureText(format)

    fun map(facts: AiPayload): AiReportFigures =
        when (val scope = facts.scope) {
            AiScope.Dashboard -> dashboard(facts)
            is AiScope.TypeTrend -> trend(scope.type, facts)
            is AiScope.StepsDay -> stepsDay(facts)
            is AiScope.SleepNight -> night(facts)
            is AiScope.ExerciseSessionScope -> session(facts)
            is AiScope.HeartRateDayScope -> heartRateDay(facts)
            is AiScope.WeightEntryScope -> weightEntry(facts)
        }

    private fun dashboard(facts: AiPayload): AiReportFigures {
        fun metric(
            label: Int,
            type: HealthDataType,
            text: (Double) -> String,
        ) = facts.dashboardStats[type]?.let { tile(label, it.last7, text, against(it.last7, it.previous30, text)) }

        val bars =
            facts.steps.takeLast(WEEK).map {
                LabeledBar(format.dates.dayLabel(it.date), format.formatSteps(it.total), it.total.toDouble())
            }
        return AiReportFigures(
            accent = AccentKey.STEPS,
            tiles =
                listOfNotNull(
                    metric(R.string.ai_tile_steps_week, HealthDataType.STEPS, text::steps),
                    metric(R.string.ai_tile_sleep_week, HealthDataType.SLEEP, text::minutes),
                    metric(R.string.ai_tile_resting_week, HealthDataType.HEART_RATE, text::bpm),
                    metric(R.string.ai_tile_exercise_week, HealthDataType.EXERCISE, text::minutes),
                ),
            chart = bars.takeIf { it.isNotEmpty() }?.let { AiChart.Bars(R.string.ai_chart_steps_week, it) },
        )
    }

    private fun trend(
        type: HealthDataType,
        facts: AiPayload,
    ): AiReportFigures =
        when (type) {
            HealthDataType.STEPS ->
                periods(AccentKey.STEPS, facts, facts.steps.map { it.date to it.total.toDouble() }, text::steps)
            HealthDataType.CALORIES ->
                periods(
                    AccentKey.CALORIES,
                    facts,
                    facts.calories.mapNotNull { row -> row.totalKcal?.let { row.date to it } },
                    text::kcal,
                )
            HealthDataType.SLEEP ->
                periods(
                    AccentKey.SLEEP,
                    facts,
                    facts.sleep.mapNotNull { row -> row.asleepMinutes?.let { row.wakeDate to it.toDouble() } },
                    text::minutes,
                )
            HealthDataType.HEART_RATE -> heartRateTrend(facts)
            HealthDataType.WEIGHT -> weightTrend(facts)
            HealthDataType.EXERCISE -> exerciseTrend(facts)
        }

    private fun periods(
        accent: AccentKey,
        facts: AiPayload,
        daily: List<Pair<LocalDate, Double>>,
        text: (Double) -> String,
    ): AiReportFigures {
        val stats = facts.stats
        val weekly =
            facts.weeks.map { it.weekStart to it.average } +
                daily
                    .groupBy { it.first.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
                    .map { (start, days) -> start to days.map { it.second }.average() }
        val bars =
            weekly.sortedBy { it.first }.takeLast(CHART_WEEKS).map { (start, value) ->
                LabeledBar(format.dates.shortDate(start), text(value), value)
            }
        return AiReportFigures(
            accent = accent,
            tiles =
                listOfNotNull(
                    tile(
                        R.string.ai_tile_last30,
                        stats?.last30,
                        text,
                        against(stats?.last30, stats?.previous30, text, Words.BEFORE),
                    ),
                    tile(R.string.ai_tile_previous30, stats?.previous30, text),
                    tile(R.string.ai_tile_best, stats?.highest?.value, text),
                ),
            chart = bars.takeIf { it.isNotEmpty() }?.let { AiChart.Bars(R.string.ai_chart_weeks, it) },
        )
    }

    private fun heartRateTrend(facts: AiPayload): AiReportFigures {
        val days =
            facts.heartRateDaily.mapNotNull { day -> (day.restingBpm ?: day.avgBpm)?.let { day.date to it.toDouble() } }
        val stats = facts.stats
        return AiReportFigures(
            accent = AccentKey.HEART_RATE,
            tiles =
                listOfNotNull(
                    tile(R.string.ai_tile_latest, days.lastOrNull()?.second, text::bpm),
                    tile(
                        R.string.ai_tile_last30,
                        stats?.last30,
                        text::bpm,
                        against(stats?.last30, stats?.previous30, text::bpm, Words.BEFORE),
                    ),
                ),
            chart = line(R.string.ai_chart_trend, days.takeLast(TREND_POINTS), text::bpm),
        )
    }

    private fun weightTrend(facts: AiPayload): AiReportFigures {
        val stats = facts.stats
        val shown = { value: Double -> text.weight(value, facts.unitSystem) }
        return AiReportFigures(
            accent = AccentKey.WEIGHT,
            tiles =
                listOfNotNull(
                    tile(R.string.ai_tile_latest, stats?.weight?.latest?.value, shown),
                    tile(R.string.ai_tile_last30, stats?.last30, shown),
                    tile(R.string.ai_tile_change, stats?.weight?.change, { text.signedWeight(it, facts.unitSystem) }),
                ),
            chart = line(R.string.ai_chart_trend, facts.weight.map { it.date to it.value }, shown),
        )
    }

    private fun exerciseTrend(facts: AiPayload): AiReportFigures {
        val exercise = facts.stats?.exercise ?: return AiReportFigures(accent = AccentKey.EXERCISE)
        val bars =
            exercise.weekMinutes.mapIndexed { index, value ->
                // Four blocks of seven days ending at the period's last day, oldest first.
                val end = facts.period.to.minusWeeks((exercise.weekMinutes.size - 1 - index).toLong())
                LabeledBar(format.dates.shortDate(end), text.minutes(value.toDouble()), value.toDouble())
            }
        return AiReportFigures(
            accent = AccentKey.EXERCISE,
            tiles =
                listOfNotNull(
                    AiTile(R.string.ai_tile_sessions, AiValue.Text(exercise.byType.sumOf { it.sessions }.toString())),
                    tile(R.string.ai_tile_minutes, exercise.byType.sumOf { it.minutes }.toDouble(), text::minutes),
                    exercise.byType.firstOrNull()?.let { top ->
                        AiTile(R.string.ai_tile_top_type, AiValue.Exercise(typeOf(top.type)))
                    },
                ),
            chart = AiChart.Bars(R.string.ai_chart_minutes, bars),
        )
    }

    private fun typeOf(key: String) = ExerciseType.entries.firstOrNull { it.labelKey == key } ?: ExerciseType.UNKNOWN

    private fun stepsDay(facts: AiPayload): AiReportFigures {
        val total =
            facts.steps
                .singleOrNull()
                ?.total
                ?.toDouble()
        val usual = facts.usual as? AiUsual.Steps
        // A day in progress is compared with what is usual by this time, not with a whole day.
        val expected = (usual?.let { if (facts.asOf != null) it.averageByAsOf else it.averageTotal })?.toDouble()
        val bars =
            facts.stepsHourly.map {
                LabeledBar(it.hour.toString(), null, it.count.toDouble())
            }
        return AiReportFigures(
            accent = AccentKey.STEPS,
            tiles =
                listOfNotNull(
                    tile(R.string.ai_tile_total, total, text::steps, against(total, expected, text::steps)),
                    tile(R.string.ai_tile_usual, expected, text::steps),
                    facts.peakHour?.let {
                        AiTile(
                            R.string.ai_tile_peak,
                            AiValue.Text(format.dates.hourRange(it, it + 1)),
                        )
                    },
                ),
            chart =
                bars.takeIf { it.isNotEmpty() }?.let { drawn ->
                    AiChart.Bars(
                        R.string.ai_chart_hours,
                        drawn,
                        facts.stepsHourly.map {
                            format.dates.hourRange(it.hour, it.hour + 1) to format.formatSteps(it.count)
                        },
                    )
                },
        )
    }

    private fun night(facts: AiPayload): AiReportFigures {
        val only = facts.sleep.singleOrNull() ?: return AiReportFigures(accent = AccentKey.SLEEP)
        return if (only.isNap) nap(only) else fullNight(only, facts)
    }

    private fun fullNight(
        sleep: AiSleep,
        facts: AiPayload,
    ): AiReportFigures {
        val usual = facts.usual as? AiUsual.Night
        val asleep = sleep.asleepMinutes?.toDouble()
        val shares =
            sleep.stagePct.entries
                .sortedBy { it.key }
                .map { AiStageShare(it.key, it.value, usual?.stagePct?.get(it.key)) }
        return AiReportFigures(
            accent = AccentKey.SLEEP,
            tiles =
                listOfNotNull(
                    tile(
                        R.string.ai_tile_asleep,
                        asleep,
                        text::minutes,
                        against(asleep, usual?.averageAsleepMinutes?.toDouble(), text::minutes),
                    ),
                    tile(R.string.ai_tile_usual, usual?.averageAsleepMinutes?.toDouble(), text::minutes),
                    tile(R.string.ai_tile_in_bed, sleep.inBedMinutes?.toDouble(), text::minutes),
                    sleep.awakeBlocks?.let { AiTile(R.string.ai_tile_awake, AiValue.Text(it.toString())) },
                ),
            chart = shares.takeIf { it.isNotEmpty() }?.let { AiChart.Stages(R.string.ai_chart_stages, it) },
        )
    }

    private fun nap(sleep: AiSleep) =
        AiReportFigures(
            accent = AccentKey.SLEEP,
            tiles =
                listOfNotNull(
                    tile(R.string.ai_tile_asleep, sleep.asleepMinutes?.toDouble(), text::minutes),
                    sleep.bedTime?.let { AiTile(R.string.ai_tile_start, AiValue.Text(it.toString())) },
                ),
        )

    private fun session(facts: AiPayload): AiReportFigures {
        val duration =
            facts.exercise
                .singleOrNull()
                ?.minutes
                ?.toDouble()
        val usual = facts.usual as? AiUsual.Exercise
        val window = facts.heartRateWindow
        val segments = window?.segments.orEmpty()
        val points =
            segments.mapIndexed { index, segment ->
                LinePoint(index / (segments.size - 1).coerceAtLeast(1).toFloat(), segment.avgBpm.toDouble())
            }
        return AiReportFigures(
            accent = AccentKey.EXERCISE,
            tiles =
                listOfNotNull(
                    tile(
                        R.string.ai_tile_duration,
                        duration,
                        text::minutes,
                        against(duration, usual?.averageMinutes?.toDouble(), text::minutes),
                    ),
                    tile(
                        R.string.ai_tile_average_rate,
                        window?.avgBpm?.toDouble(),
                        text::bpm,
                        against(window?.avgBpm?.toDouble(), usual?.averageBpm?.toDouble(), text::bpm),
                    ),
                    tile(R.string.ai_tile_highest_rate, window?.maxBpm?.toDouble(), text::bpm),
                ),
            chart =
                chart(
                    R.string.ai_chart_rate,
                    points,
                    segments.map { it.start.toString() },
                    text::bpm,
                ),
        )
    }

    private fun heartRateDay(facts: AiPayload): AiReportFigures {
        val day = facts.heartRateDaily.singleOrNull()
        val usual = facts.usual as? AiUsual.HeartRate
        val low = day?.minBpm
        val high = day?.maxBpm
        val points =
            facts.heartRateHourly.map {
                LinePoint(it.hour.coerceIn(0, LAST_HOUR.toInt()) / LAST_HOUR, it.avgBpm.toDouble())
            }
        val hours = facts.heartRateHourly.map { format.dates.hourRange(it.hour, it.hour + 1) }
        return AiReportFigures(
            accent = AccentKey.HEART_RATE,
            tiles =
                listOfNotNull(
                    tile(
                        R.string.ai_tile_average_rate,
                        day?.avgBpm?.toDouble(),
                        text::bpm,
                        against(day?.avgBpm?.toDouble(), usual?.avgBpm?.toDouble(), text::bpm),
                    ),
                    tile(
                        R.string.ai_tile_resting,
                        day?.restingBpm?.toDouble(),
                        text::bpm,
                        against(day?.restingBpm?.toDouble(), usual?.restingBpm?.toDouble(), text::bpm),
                    ),
                    if (low != null && high != null) {
                        AiTile(
                            R.string.ai_tile_range,
                            AiValue.Text("${format.formatBpm(low)}–${text.bpm(high.toDouble())}"),
                        )
                    } else {
                        null
                    },
                ),
            chart =
                chart(
                    R.string.ai_chart_rate,
                    points,
                    hours,
                    text::bpm,
                ),
        )
    }

    private fun weightEntry(facts: AiPayload): AiReportFigures {
        val change = facts.change
        val shown = { value: Double -> text.weight(value, facts.unitSystem) }
        val signed = { value: Double -> text.signedWeight(value, facts.unitSystem) }
        return AiReportFigures(
            accent = AccentKey.WEIGHT,
            tiles =
                listOfNotNull(
                    tile(R.string.ai_tile_value, facts.weight.lastOrNull()?.value, shown),
                    tile(R.string.ai_tile_since_previous, change?.sincePrevious?.value, signed),
                    tile(R.string.ai_tile_since_month, change?.since30Days?.value, signed),
                ),
            chart = line(R.string.ai_chart_trend, facts.weight.map { it.date to it.value }, shown),
        )
    }

    /** A line over dates, placed by date so a gap in the readings is a gap on the axis. */
    private fun line(
        title: Int,
        days: List<Pair<LocalDate, Double>>,
        text: (Double) -> String,
    ): AiChart.Line? {
        if (days.isEmpty()) return null
        val first = days.first().first
        val span = (days.last().first.toEpochDay() - first.toEpochDay()).coerceAtLeast(1)
        val points = days.map { LinePoint((it.first.toEpochDay() - first.toEpochDay()) / span.toFloat(), it.second) }
        return chart(title, points, days.map { format.dates.shortDate(it.first) }, text)
    }

    private fun chart(
        title: Int,
        points: List<LinePoint>,
        labels: List<String>,
        text: (Double) -> String,
    ): AiChart.Line? {
        if (points.size < 2) return null
        val min = points.minOf { it.y }
        val max = points.maxOf { it.y }.let { if (it == min) min + 1 else it }
        val rows = labels.zip(points.map { text(it.y) })
        val ends = listOf(labels.first(), labels.last())
        return AiChart.Line(title, points, min, max, listOf(min, (min + max) / 2, max).map(text), ends, rows)
    }
}
