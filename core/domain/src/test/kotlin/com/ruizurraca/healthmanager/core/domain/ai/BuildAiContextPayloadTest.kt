package com.ruizurraca.healthmanager.core.domain.ai

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.ruizurraca.healthmanager.core.model.DailyCalories
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import com.ruizurraca.healthmanager.core.model.HeartRatePoint
import com.ruizurraca.healthmanager.core.model.HeartRateRange
import com.ruizurraca.healthmanager.core.model.HourlyCalories
import com.ruizurraca.healthmanager.core.model.HourlySteps
import com.ruizurraca.healthmanager.core.model.SleepDay
import com.ruizurraca.healthmanager.core.model.SleepDetail
import com.ruizurraca.healthmanager.core.model.SleepNight
import com.ruizurraca.healthmanager.core.model.SleepSession
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.SleepStageSegment
import com.ruizurraca.healthmanager.core.model.SleepStageType
import com.ruizurraca.healthmanager.core.model.WeightEntry
import com.ruizurraca.healthmanager.core.model.ai.AiBudget
import com.ruizurraca.healthmanager.core.model.ai.AiDashboardStat
import com.ruizurraca.healthmanager.core.model.ai.AiDayValue
import com.ruizurraca.healthmanager.core.model.ai.AiDelta
import com.ruizurraca.healthmanager.core.model.ai.AiExerciseStats
import com.ruizurraca.healthmanager.core.model.ai.AiHourlyKcal
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import com.ruizurraca.healthmanager.core.model.ai.AiSleepStats
import com.ruizurraca.healthmanager.core.model.ai.AiTypeMinutes
import com.ruizurraca.healthmanager.core.model.ai.AiUsual
import com.ruizurraca.healthmanager.core.model.ai.AiWeightStats
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Today is Thursday 2026-12-31, 12:30 UTC. */
class BuildAiContextPayloadTest {
    private val fixture = AiFixture(now = "2026-12-31T12:30:00Z")
    private val today = LocalDate.of(2026, 12, 31)
    private val yesterday = today.minusDays(1)

    private fun at(
        date: LocalDate,
        time: String,
    ): Instant = date.atTime(LocalTime.parse(time)).toInstant(ZoneOffset.UTC)

    private fun steps(
        date: LocalDate,
        total: Long,
    ) = DailySteps(date, total, Instant.EPOCH)

    private fun hour(
        date: LocalDate,
        hour: Int,
        total: Long,
    ) = HourlySteps(at(date, "00:00").plusSeconds(hour * 3_600L).toEpochMilli(), date, hour, 0, total)

    @Test
    fun `given a day in progress then the time of the request is sent`() =
        runTest {
            fixture.steps.data.value = listOf(steps(today, 10))

            assertThat(fixture.build(AiScope.Dashboard, AiBudget.FULL).asOf).isEqualTo(LocalTime.of(12, 30))
        }

    @Test
    fun `given a finished day then no time is sent`() =
        runTest {
            fixture.steps.day.value = steps(yesterday, 10)

            assertThat(fixture.build(AiScope.StepsDay(yesterday), AiBudget.FULL).asOf).isNull()
        }

    @Test
    fun `given a steps day then usual comes from the 30 days before it`() =
        runTest {
            fixture.steps.day.value = steps(yesterday, 99_999)
            fixture.steps.data.value =
                (1L..5).map { steps(yesterday.minusDays(it), it * 1_000) } +
                steps(yesterday, 99_999) + steps(yesterday.minusDays(31), 88_888)
            fixture.steps.hourly.value = listOf(hour(yesterday, 9, 100), hour(yesterday, 18, 500))

            val payload = fixture.build(AiScope.StepsDay(yesterday), AiBudget.FULL)

            assertThat(payload.peakHour).isEqualTo(18)
            assertThat(payload.usual).isEqualTo(AiUsual.Steps(3_000, 1_000, 5_000, averageByAsOf = null, peakHour = 18))
        }

    @Test
    fun `given four days of history then usual is absent`() =
        runTest {
            fixture.steps.day.value = steps(yesterday, 10)
            fixture.steps.data.value = (1L..4).map { steps(yesterday.minusDays(it), 1_000) }

            assertThat(fixture.build(AiScope.StepsDay(yesterday), AiBudget.FULL).usual).isNull()
        }

    @Test
    fun `given a day in progress then averageByAsOf counts the same hours`() =
        runTest {
            fixture.steps.day.value = steps(today, 10)
            fixture.steps.data.value = (1L..5).map { steps(today.minusDays(it), 1_000) }
            // The fake answers the same rows for every day: 300 before noon, half of 12:00 to 13:00, none later.
            fixture.steps.hourly.value =
                listOf(hour(yesterday, 8, 300), hour(yesterday, 12, 100), hour(yesterday, 20, 600))

            val usual = fixture.build(AiScope.StepsDay(today), AiBudget.FULL).usual as AiUsual.Steps

            assertThat(usual.averageByAsOf).isEqualTo(350)
        }

    private fun detail(
        wakeDate: LocalDate,
        bed: String = "23:00",
    ): SleepDetail {
        val start = at(wakeDate.minusDays(1), bed)
        val end = at(wakeDate, "07:00")
        return SleepDetail(
            wakeDate = wakeDate,
            start = start,
            end = end,
            inBed = Duration.between(start, end),
            duration = Duration.ofHours(6),
            segments =
                listOf(
                    SleepStageSegment(SleepStageGroup.AWAKE, start, start.plusSeconds(600)),
                    SleepStageSegment(SleepStageGroup.AWAKE, start.plusSeconds(600), start.plusSeconds(900)),
                    SleepStageSegment(SleepStageGroup.DEEP, start.plusSeconds(900), start.plusSeconds(3_600)),
                    SleepStageSegment(SleepStageGroup.AWAKE, start.plusSeconds(3_600), start.plusSeconds(3_900)),
                ),
            breakdown = mapOf(SleepStageGroup.DEEP to Duration.ofHours(2)),
        )
    }

    private fun night(
        date: LocalDate,
        bed: Instant,
        asleep: Long,
    ): SleepDay {
        val end = at(date, "07:00")
        val inBed = Duration.between(bed, end)
        return SleepDay(
            date,
            SleepNight(
                wakeDate = date,
                start = bed,
                end = end,
                inBed = inBed,
                asleep = Duration.ofMinutes(asleep),
                awake = Duration.ZERO,
                stageTotals = mapOf(SleepStageType.DEEP to inBed.dividedBy(4)),
                hasStages = true,
                sessionIds = listOf("s"),
            ),
            naps = emptyList(),
        )
    }

    @Test
    fun `given bedtimes around midnight then the typical time is near midnight`() =
        runTest {
            fixture.sleep.details.value = mapOf("n" to detail(today))
            val beds = listOf("23:30", "23:50", "00:10", "00:30", "00:00")
            fixture.sleep.data.value =
                beds.mapIndexed { index, bed ->
                    val date = today.minusDays(index + 1L)
                    val bedDate = if (bed.startsWith("23")) date.minusDays(1) else date
                    night(date, at(bedDate, bed), 400L + index * 10)
                }
            fixture.heartRate.data.value =
                listOf(HeartRateDaily(today.minusDays(1), null, null, null, 56, 0, Instant.EPOCH))

            val usual = fixture.build(AiScope.SleepNight("n"), AiBudget.FULL).usual as AiUsual.Night

            assertThat(usual.bedTime).isEqualTo(LocalTime.of(0, 0))
            assertThat(usual.wakeTime).isEqualTo(LocalTime.of(7, 0))
            assertThat(usual.averageAsleepMinutes).isEqualTo(420)
            assertThat(usual.stagePct).isEqualTo(mapOf(SleepStageGroup.DEEP to 25))
            assertThat(usual.restingBpm).isEqualTo(56)
        }

    @Test
    fun `given a night then its shares and awake blocks are sent`() =
        runTest {
            fixture.sleep.details.value = mapOf("n" to detail(today))

            val row = fixture.build(AiScope.SleepNight("n"), AiBudget.COMPACT).sleep.single()

            assertThat(row.asleepPct).isEqualTo(75)
            assertThat(row.stagePct).isEqualTo(mapOf(SleepStageGroup.DEEP to 25))
            assertThat(row.awakeBlocks).isEqualTo(2)
            assertThat(row.isNap).isFalse()
        }

    @Test
    fun `given a nap then isNap and no usual`() =
        runTest {
            fixture.sleep.details.value = mapOf("n" to detail(today))
            val nap =
                SleepSession("n", null, at(today, "15:00"), null, at(today, "15:30"), null, "p", today, emptyList())
            fixture.sleep.data.value =
                listOf(SleepDay(today, null, naps = listOf(nap))) +
                (1L..5).map { night(today.minusDays(it), at(today.minusDays(it + 1), "23:00"), 420) }

            val payload = fixture.build(AiScope.SleepNight("n"), AiBudget.FULL)

            assertThat(payload.sleep.single().isNap).isTrue()
            assertThat(payload.usual).isNull()
        }

    private fun session(
        id: String,
        date: LocalDate,
        minutes: Long,
        type: Int = WALKING,
        time: String = "18:00",
    ) = ExerciseSession(
        id,
        type,
        null,
        null,
        at(date, time),
        null,
        at(date, time).plusSeconds(minutes * 60),
        null,
        "p",
        date,
    )

    @Test
    fun `given sessions of another type then they are not in usual`() =
        runTest {
            val asked = session("asked", yesterday, 60)
            fixture.exercise.sessions.value = mapOf("asked" to asked)
            fixture.exercise.data.value =
                listOf(
                    asked,
                    session("a", yesterday.minusDays(2), 20),
                    session("b", yesterday.minusDays(8), 30),
                    session("c", yesterday.minusDays(9), 40),
                    session("run", yesterday.minusDays(3), 500, RUNNING),
                )
            fixture.heartRate.ranges.value =
                HeartRateRange(asked.start, asked.end, listOf(HeartRatePoint(asked.start, 90.0)), 80, 90, 120, false)

            val payload = fixture.build(AiScope.ExerciseSessionScope("asked"), AiBudget.FULL)

            assertThat(payload.usual).isEqualTo(AiUsual.Exercise(3, 30, 40, averageBpm = 90, maxBpm = 120))
            assertThat(payload.last7DaysMinutes).isEqualTo(580)
        }

    @Test
    fun `given a heart-rate day then usual averages the days before`() =
        runTest {
            fixture.heartRate.data.value =
                listOf(HeartRateDaily(yesterday, 40, 90, 180, 70, 9, Instant.EPOCH)) +
                (1L..5).map {
                    HeartRateDaily(yesterday.minusDays(it), 50, 60 + it.toInt(), 120, null, 9, Instant.EPOCH)
                }

            val usual = fixture.build(AiScope.HeartRateDayScope(yesterday), AiBudget.FULL).usual

            assertThat(usual).isEqualTo(AiUsual.HeartRate(50, 63, 120, null))
        }

    private fun weight(
        id: String,
        date: LocalDate,
        kg: Double,
    ) = WeightEntry(id, at(date, "08:00"), null, kg, "p", date)

    @Test
    fun `given a past weight reading then isLatest is false and its changes are sent`() =
        runTest {
            val asked = weight("asked", today.minusDays(5), 80.0)
            val entries =
                listOf(
                    weight("newer", today, 79.0),
                    asked,
                    weight("previous", today.minusDays(6), 80.5),
                    weight("month", today.minusDays(36), 82.0),
                    weight("oldest", today.minusDays(60), 85.0),
                )
            fixture.weight.sessions.value = mapOf("asked" to asked)
            fixture.weight.data.value = entries

            val payload = fixture.build(AiScope.WeightEntryScope("asked"), AiBudget.FULL)

            assertThat(payload.isLatest).isEqualTo(false)
            assertThat(payload.change?.sincePrevious).isEqualTo(AiDelta(-0.5, today.minusDays(6)))
            assertThat(payload.change?.since30Days).isEqualTo(AiDelta(-2.0, today.minusDays(36)))
            assertThat(payload.change?.sinceOldest).isEqualTo(AiDelta(-5.0, today.minusDays(60)))
        }

    @Test
    fun `given a steps trend then the last 30 days are compared with the 30 before and today is left out`() =
        runTest {
            fixture.steps.data.value =
                (1L..60).map { steps(today.minusDays(it), if (it <= 30) 2_000 else 1_000) } + steps(today, 9)

            val stats = fixture.build(AiScope.TypeTrend(HealthDataType.STEPS), AiBudget.COMPACT).stats!!

            assertThat(stats.last30).isEqualTo(2_000.0)
            assertThat(stats.previous30).isEqualTo(1_000.0)
            assertThat(stats.weekday).isEqualTo(2_000.0)
            assertThat(stats.weekend).isEqualTo(2_000.0)
            assertThat(stats.highest).isEqualTo(AiDayValue(today.minusDays(30), 2_000.0))
            assertThat(stats.lowest).isEqualTo(AiDayValue(today.minusDays(30), 2_000.0))
        }

    @Test
    fun `given a calories trend then active averages and a typical day are sent`() =
        runTest {
            fixture.calories.data.value =
                (1L..5).map { DailyCalories(today.minusDays(it), 2_000.0, 300.0, Instant.EPOCH) }
            fixture.calories.hourly.value =
                listOf(
                    HourlyCalories(1, yesterday, 7, 0, 80.0, 20.0),
                    HourlyCalories(2, yesterday.minusDays(1), 7, 0, 100.0, null),
                    HourlyCalories(3, today, 7, 0, 999.0, 999.0),
                )

            val payload = fixture.build(AiScope.TypeTrend(HealthDataType.CALORIES), AiBudget.FULL)

            assertThat(payload.stats?.calories?.activeLast30).isEqualTo(300.0)
            assertThat(payload.typicalDayByHour).containsExactly(AiHourlyKcal(7, 90.0, 20.0))
        }

    @Test
    fun `given a heart-rate trend then resting means are compared`() =
        runTest {
            fixture.heartRate.data.value =
                (1L..60).map {
                    val resting = if (it <= 30) 55 else 60
                    HeartRateDaily(today.minusDays(it), null, null, null, resting, 0, Instant.EPOCH)
                }

            val resting = fixture.build(AiScope.TypeTrend(HealthDataType.HEART_RATE), AiBudget.FULL).stats?.resting

            assertThat(resting?.restingLast30).isEqualTo(55.0)
            assertThat(resting?.restingPrevious30).isEqualTo(60.0)
        }

    @Test
    fun `given a sleep trend then the typical times their spread and naps are sent`() =
        runTest {
            val nap =
                SleepSession("p", null, at(today, "15:00"), null, at(today, "15:30"), null, "p", today, emptyList())
            fixture.sleep.data.value =
                listOf(SleepDay(today, null, naps = listOf(nap))) +
                (1L..2).map { night(today.minusDays(it), at(today.minusDays(it + 1), "22:50"), 420) } +
                (3L..4).map { night(today.minusDays(it), at(today.minusDays(it + 1), "23:10"), 420) }

            val sleep = fixture.build(AiScope.TypeTrend(HealthDataType.SLEEP), AiBudget.FULL).stats?.sleep

            assertThat(sleep).isEqualTo(AiSleepStats(LocalTime.of(23, 0), LocalTime.of(7, 0), 10, naps = 1))
        }

    @Test
    fun `given a weight trend then first latest and change are sent`() =
        runTest {
            fixture.weight.data.value =
                listOf(weight("a", today.minusDays(200), 90.0), weight("b", yesterday, 84.5))

            val stats = fixture.build(AiScope.TypeTrend(HealthDataType.WEIGHT), AiBudget.FULL).stats?.weight

            assertThat(stats).isEqualTo(
                AiWeightStats(AiDayValue(today.minusDays(200), 90.0), AiDayValue(yesterday, 84.5), -5.5),
            )
        }

    @Test
    fun `given an exercise trend then types weeks and habits are sent`() =
        runTest {
            fixture.exercise.data.value =
                listOf(
                    session("a", today, 10),
                    session("b", today.minusDays(7), 20),
                    session("c", today.minusDays(14), 30),
                    session("d", today.minusDays(1), 40, RUNNING, "07:00"),
                )

            val exercise = fixture.build(AiScope.TypeTrend(HealthDataType.EXERCISE), AiBudget.FULL).stats?.exercise

            assertThat(exercise).isEqualTo(
                AiExerciseStats(
                    byType =
                        listOf(
                            AiTypeMinutes("exercise_type_walking", 3, 60),
                            AiTypeMinutes("exercise_type_running", 1, 40),
                        ),
                    weekMinutes = listOf(0, 30, 20, 50),
                    // A weekday seen once is not a habit.
                    usualWeekdays = listOf(DayOfWeek.THURSDAY),
                    usualStartHour = 18,
                ),
            )
        }

    @Test
    fun `given a dashboard then each metric compares the week with the month before`() =
        runTest {
            fixture.steps.data.value =
                (1L..37).map { steps(today.minusDays(it), if (it <= 7) 3_000 else 1_000) } + steps(today, 50)

            val payload = fixture.build(AiScope.Dashboard, AiBudget.COMPACT)

            assertThat(payload.dashboardStats)
                .isEqualTo(mapOf(HealthDataType.STEPS to AiDashboardStat(50.0, 3_000.0, 1_000.0)))
        }

    @Test
    fun `given a DST week then each day counts once`() =
        runTest {
            val madrid = AiFixture(now = "2026-10-28T11:00:00Z", zone = ZoneId.of("Europe/Madrid"))
            val last = LocalDate.of(2026, 10, 28)
            madrid.steps.data.value = (1L..7).map { steps(last.minusDays(it), it * 7) }

            val stats = madrid.build(AiScope.Dashboard, AiBudget.FULL).dashboardStats

            assertThat(stats.getValue(HealthDataType.STEPS).last7).isEqualTo(28.0)
        }

    private companion object {
        const val WALKING = 79
        const val RUNNING = 56
    }
}
