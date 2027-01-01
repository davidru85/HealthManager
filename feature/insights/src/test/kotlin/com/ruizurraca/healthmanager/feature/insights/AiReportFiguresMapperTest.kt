package com.ruizurraca.healthmanager.feature.insights

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.model.ExerciseType
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.ai.AiDashboardStat
import com.ruizurraca.healthmanager.core.model.ai.AiDayValue
import com.ruizurraca.healthmanager.core.model.ai.AiDelta
import com.ruizurraca.healthmanager.core.model.ai.AiExercise
import com.ruizurraca.healthmanager.core.model.ai.AiExerciseStats
import com.ruizurraca.healthmanager.core.model.ai.AiHeartRateDay
import com.ruizurraca.healthmanager.core.model.ai.AiHeartRateHour
import com.ruizurraca.healthmanager.core.model.ai.AiHeartRateSegment
import com.ruizurraca.healthmanager.core.model.ai.AiHeartRateWindow
import com.ruizurraca.healthmanager.core.model.ai.AiHourlySteps
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiPeriod
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import com.ruizurraca.healthmanager.core.model.ai.AiSleep
import com.ruizurraca.healthmanager.core.model.ai.AiStats
import com.ruizurraca.healthmanager.core.model.ai.AiSteps
import com.ruizurraca.healthmanager.core.model.ai.AiTypeMinutes
import com.ruizurraca.healthmanager.core.model.ai.AiUsual
import com.ruizurraca.healthmanager.core.model.ai.AiWeight
import com.ruizurraca.healthmanager.core.model.ai.AiWeightChange
import com.ruizurraca.healthmanager.core.model.ai.AiWeightStats
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AiReportFiguresMapperTest {
    private val english =
        object : LocaleProvider {
            override fun locale(): Locale = Locale.US

            override fun region(): String = "US"
        }
    private val mapper = AiReportFiguresMapper(Formatters(english) { ZoneOffset.UTC })
    private val day = LocalDate.of(2026, 12, 31)
    private val at = LocalTime.of(23, 0)

    private fun facts(scope: AiScope) = AiPayload(scope, AiPeriod(day.minusDays(29), day))

    private fun AiReportFigures.labels() = tiles.map { it.label }

    private fun AiReportFigures.values() = tiles.map { (it.value as? AiValue.Text)?.text }

    @Test
    fun `given the dashboard then the week's tiles and seven days of steps`() {
        val stat = AiDashboardStat(today = null, last7 = 100.0, previous30 = 80.0)
        val payload =
            facts(AiScope.Dashboard).copy(
                dashboardStats =
                    listOf(
                        HealthDataType.STEPS,
                        HealthDataType.SLEEP,
                        HealthDataType.HEART_RATE,
                        HealthDataType.EXERCISE,
                    ).associateWith { stat },
                steps = (9L downTo 0).map { AiSteps(day.minusDays(it), 10) },
            )

        val figures = mapper.map(payload)

        assertEquals(listOf("100", "1 h 40 min", "100 bpm", "1 h 40 min"), figures.values())
        assertEquals(AiDifference(true, R.string.ai_more_than_usual, "20"), figures.tiles.first().difference)
        assertEquals(7, (figures.chart as AiChart.Bars).bars.size)
    }

    @Test
    fun `given a steps trend then both periods, the best day and weekly bars`() {
        val payload =
            facts(AiScope.TypeTrend(HealthDataType.STEPS)).copy(
                stats = AiStats(last30 = 2_000.0, previous30 = 2_500.0, highest = AiDayValue(day, 9_000.0)),
                steps = (13L downTo 0).map { AiSteps(day.minusDays(it), 1_000) },
            )

        val figures = mapper.map(payload)

        assertEquals(listOf("2,000", "2,500", "9,000"), figures.values())
        assertEquals(AiDifference(false, R.string.ai_less_than_before, "500"), figures.tiles.first().difference)
        assertEquals(3, (figures.chart as AiChart.Bars).bars.size)
    }

    @Test
    fun `given a heart-rate trend then the latest and the average with a line`() {
        val payload =
            facts(AiScope.TypeTrend(HealthDataType.HEART_RATE)).copy(
                stats = AiStats(last30 = 60.0, previous30 = 60.0),
                heartRateDaily = (1L downTo 0).map { AiHeartRateDay(day.minusDays(it), 50, 60, 90, 55) },
            )

        val figures = mapper.map(payload)

        assertEquals(listOf("55 bpm", "60 bpm"), figures.values())
        assertEquals(AiDifference(null, R.string.ai_same_as_before, ""), figures.tiles.last().difference)
        assertEquals(2, (figures.chart as AiChart.Line).points.size)
    }

    @Test
    fun `given a weight trend then latest, average and signed change`() {
        val payload =
            facts(AiScope.TypeTrend(HealthDataType.WEIGHT)).copy(
                stats =
                    AiStats(
                        last30 = 80.0,
                        weight = AiWeightStats(AiDayValue(day, 82.0), AiDayValue(day, 79.5), -2.5),
                    ),
            )

        assertEquals(listOf("79.5 kg", "80.0 kg", "−2.5 kg"), mapper.map(payload).values())
    }

    @Test
    fun `given an exercise trend then sessions, time, main activity and weeks`() {
        val exercise =
            AiExerciseStats(
                byType = listOf(AiTypeMinutes("exercise_type_walking", 3, 90), AiTypeMinutes("x", 1, 10)),
                weekMinutes = listOf(0, 30, 20, 50),
                usualWeekdays = emptyList(),
                usualStartHour = null,
            )
        val payload = facts(AiScope.TypeTrend(HealthDataType.EXERCISE)).copy(stats = AiStats(exercise = exercise))

        val figures = mapper.map(payload)

        assertEquals(listOf("4", "1 h 40 min", null), figures.values())
        assertEquals(AiValue.Exercise(ExerciseType.WALKING), figures.tiles.last().value)
        assertEquals(4, (figures.chart as AiChart.Bars).bars.size)
    }

    @Test
    fun `given a day in progress then steps are compared with what is usual by now`() {
        val payload =
            facts(AiScope.StepsDay(day)).copy(
                steps = listOf(AiSteps(day, 500)),
                stepsHourly = listOf(AiHourlySteps(9, 500)),
                peakHour = 9,
                asOf = at,
                usual = AiUsual.Steps(8_000, 1, 9_000, averageByAsOf = 400, peakHour = 9),
            )

        val figures = mapper.map(payload)

        assertEquals(AiDifference(true, R.string.ai_more_than_usual, "100"), figures.tiles.first().difference)
        assertEquals("400", figures.values()[1])
        assertEquals(1, (figures.chart as AiChart.Bars).bars.size)
    }

    private fun night(isNap: Boolean = false) =
        AiSleep(
            day,
            at,
            LocalTime.of(6, 0),
            390,
            352,
            emptyMap(),
            0,
            isNap = isNap,
            stagePct = mapOf(SleepStageGroup.DEEP to 16),
            awakeBlocks = 4,
        )

    @Test
    fun `given a line or hourly chart then every value has its own label for the file`() {
        val rates =
            facts(AiScope.TypeTrend(HealthDataType.HEART_RATE))
                .copy(heartRateDaily = (1L downTo 0).map { AiHeartRateDay(day.minusDays(it), 50, 60, 90, 55) })
        val steps = facts(AiScope.StepsDay(day)).copy(stepsHourly = listOf(AiHourlySteps(9, 1_500)))

        assertEquals(listOf("55 bpm", "55 bpm"), (mapper.map(rates).chart as AiChart.Line).rows.map { it.second })
        assertEquals(
            2,
            (mapper.map(rates).chart as AiChart.Line)
                .rows
                .map { it.first }
                .distinct()
                .size,
        )
        assertEquals("1,500", (mapper.map(steps).chart as AiChart.Bars).rows.single().second)
    }

    @Test
    fun `given a night then its tiles and stage shares against usual`() {
        val usual = AiUsual.Night(415, at, at, mapOf(SleepStageGroup.DEEP to 17), null)
        val figures = mapper.map(facts(AiScope.SleepNight("n")).copy(sleep = listOf(night()), usual = usual))

        assertEquals(listOf("5 h 52 min", "6 h 55 min", "6 h 30 min", "4"), figures.values())
        assertEquals(AiDifference(false, R.string.ai_less_than_usual, "1 h 3 min"), figures.tiles.first().difference)
        assertEquals(listOf(AiStageShare(SleepStageGroup.DEEP, 16, 17)), (figures.chart as AiChart.Stages).shares)
    }

    @Test
    fun `given no usual then the comparison tile is absent`() {
        val figures = mapper.map(facts(AiScope.SleepNight("n")).copy(sleep = listOf(night())))

        assertEquals(false, R.string.ai_tile_usual in figures.labels())
        assertNull(figures.tiles.first().difference)
    }

    @Test
    fun `given a nap then asleep and start and no chart`() {
        val figures = mapper.map(facts(AiScope.SleepNight("n")).copy(sleep = listOf(night(isNap = true))))

        assertEquals(listOf("5 h 52 min", "23:00"), figures.values())
        assertNull(figures.chart)
    }

    @Test
    fun `given an exercise session then duration, rates and rate by segment`() {
        val window =
            AiHeartRateWindow(
                80,
                100,
                130,
                at,
                at,
                listOf(AiHeartRateSegment(at, 90, 95, 99), AiHeartRateSegment(at.plusMinutes(5), 99, 105, 130)),
            )
        val payload =
            facts(AiScope.ExerciseSessionScope("e")).copy(
                exercise = listOf(AiExercise(day, at, "exercise_type_walking", 60)),
                heartRateWindow = window,
            )

        val figures = mapper.map(payload)

        assertEquals(listOf("1 h 0 min", "100 bpm", "130 bpm"), figures.values())
        assertEquals(listOf("23:00", "23:05"), (figures.chart as AiChart.Line).xLabels)
    }

    @Test
    fun `given a heart-rate day then average, resting, range and hourly line`() {
        val payload =
            facts(AiScope.HeartRateDayScope(day)).copy(
                heartRateDaily = listOf(AiHeartRateDay(day, 50, 70, 120, 55)),
                heartRateHourly = listOf(AiHeartRateHour(0, 50, 60, 70), AiHeartRateHour(23, 60, 80, 120)),
            )

        val figures = mapper.map(payload)

        assertEquals(listOf("70 bpm", "55 bpm", "50–120 bpm"), figures.values())
        assertEquals(listOf(0f, 1f), (figures.chart as AiChart.Line).points.map { it.x })
    }

    @Test
    fun `given a weight entry then the reading and its changes in its unit`() {
        val payload =
            facts(AiScope.WeightEntryScope("w")).copy(
                weight = listOf(AiWeight(day.minusDays(1), at, 80.5), AiWeight(day, at, 80.0)),
                change = AiWeightChange(AiDelta(-0.5, day), AiDelta(1.0, day), null),
            )

        val figures = mapper.map(payload)

        assertEquals(listOf("80.0 kg", "−0.5 kg", "+1.0 kg"), figures.values())
        assertEquals(2, (figures.chart as AiChart.Line).points.size)
    }

    @Test
    fun `given no data then no tile and no chart`() {
        val figures = mapper.map(facts(AiScope.StepsDay(day)))

        assertEquals(emptyList(), figures.tiles)
        assertNull(figures.chart)
    }
}
