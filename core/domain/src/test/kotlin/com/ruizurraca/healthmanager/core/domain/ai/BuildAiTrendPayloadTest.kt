package com.ruizurraca.healthmanager.core.domain.ai

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.model.DailyCalories
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import com.ruizurraca.healthmanager.core.model.SleepDay
import com.ruizurraca.healthmanager.core.model.SleepNight
import com.ruizurraca.healthmanager.core.model.SleepSession
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.SleepStageType
import com.ruizurraca.healthmanager.core.model.UnitSystem
import com.ruizurraca.healthmanager.core.model.WeightEntry
import com.ruizurraca.healthmanager.core.model.ai.AiBudget
import com.ruizurraca.healthmanager.core.model.ai.AiExercise
import com.ruizurraca.healthmanager.core.model.ai.AiPeriod
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import com.ruizurraca.healthmanager.core.model.ai.AiSleep
import com.ruizurraca.healthmanager.core.model.ai.AiSteps
import com.ruizurraca.healthmanager.core.model.ai.AiWeek
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class BuildAiTrendPayloadTest {
    private val fixture = AiFixture()
    private val today = LocalDate.of(2026, 12, 31)

    private fun stepDays(count: Long) =
        (0 until count).map { DailySteps(today.minusDays(it), total = 1_000, computedAt = Instant.EPOCH) }

    private fun weightAt(
        time: String,
        kg: Double,
        offsetSeconds: Int? = null,
    ) = WeightEntry("w-$time", Instant.parse(time), offsetSeconds, kg, "pkg", LocalDate.parse(time.take(10)))

    @Test
    fun `given 100 days of steps when FULL dashboard then only the last 90 are included`() =
        runTest {
            fixture.steps.data.value = stepDays(100)

            val payload = fixture.build(AiScope.Dashboard, AiBudget.FULL)

            assertThat(payload.steps).hasSize(90)
            assertThat(payload.steps.first().date).isEqualTo(today.minusDays(89))
            assertThat(payload.period).isEqualTo(AiPeriod(today.minusDays(89), today))
            assertThat(payload.weeks).isEmpty()
        }

    @Test
    fun `given 100 days of steps when COMPACT dashboard then only the last 14 are included`() =
        runTest {
            fixture.steps.data.value = stepDays(100)

            val payload = fixture.build(AiScope.Dashboard, AiBudget.COMPACT)

            assertThat(payload.steps).hasSize(14)
        }

    @Test
    fun `given a gap then no zero row appears`() =
        runTest {
            fixture.steps.data.value =
                listOf(
                    DailySteps(today, total = 0, computedAt = Instant.EPOCH),
                    DailySteps(today.minusDays(2), total = 500, computedAt = Instant.EPOCH),
                )

            val payload = fixture.build(AiScope.Dashboard, AiBudget.FULL)

            assertThat(payload.steps).containsExactly(AiSteps(today.minusDays(2), 500), AiSteps(today, 0))
        }

    @Test
    fun `given 200 days when FULL trend then days beyond 90 are weekly rows with daysWithData`() =
        runTest {
            fixture.steps.data.value = stepDays(200)

            val payload = fixture.build(AiScope.TypeTrend(HealthDataType.STEPS), AiBudget.FULL)

            assertThat(payload.steps).hasSize(90)
            assertThat(payload.weeks.sumOf { it.daysWithData }).isEqualTo(110)
            // 2026-09-28 is a Monday; the daily window starts on Saturday 2026-10-03.
            assertThat(payload.weeks.last()).isEqualTo(AiWeek(LocalDate.of(2026, 9, 28), 5, 1_000.0))
            assertThat(payload.period).isEqualTo(AiPeriod(today.minusDays(364), today))
        }

    @Test
    fun `given COMPACT trend then 30 days and no weeks`() =
        runTest {
            fixture.steps.data.value = stepDays(200)

            val payload = fixture.build(AiScope.TypeTrend(HealthDataType.STEPS), AiBudget.COMPACT)

            assertThat(payload.steps).hasSize(30)
            assertThat(payload.weeks).isEmpty()
        }

    @Test
    fun `given a trend then only its own type is included`() =
        runTest {
            fixture.steps.data.value = stepDays(3)
            fixture.weight.data.value = listOf(weightAt("2026-12-30T08:00:00Z", 80.0))

            val payload = fixture.build(AiScope.TypeTrend(HealthDataType.WEIGHT), AiBudget.FULL)

            assertThat(payload.steps).isEmpty()
            assertThat(payload.weight).hasSize(1)
        }

    @Test
    fun `given imperial override then weight is in pounds`() =
        runTest {
            fixture.settings.setUnitsOverride(UnitSystem.IMPERIAL)
            fixture.weight.data.value = listOf(weightAt("2026-12-30T08:00:00Z", 80.0, offsetSeconds = 3_600))

            val payload = fixture.build(AiScope.Dashboard, AiBudget.FULL)

            assertThat(payload.unitSystem).isEqualTo(UnitSystem.IMPERIAL)
            assertThat(payload.weight.single().value).isEqualTo(176.4)
            assertThat(payload.weight.single().time).isEqualTo(LocalTime.of(9, 0))
        }

    @Test
    fun `given every type when FULL dashboard then each is mapped`() =
        runTest {
            fixture.calories.data.value = listOf(DailyCalories(today, 2_100.0, null, Instant.EPOCH))
            fixture.heartRate.data.value =
                listOf(
                    HeartRateDaily(today, 48, 66, 131, 54, samplesCount = 10, computedAt = Instant.EPOCH),
                    HeartRateDaily(today.minusDays(1), null, null, null, null, 0, Instant.EPOCH),
                )
            fixture.exercise.data.value = listOf(walk(today))
            fixture.sleep.data.value = listOf(night(today))

            val payload = fixture.build(AiScope.Dashboard, AiBudget.FULL)

            assertThat(payload.calories.single().totalKcal).isEqualTo(2_100.0)
            assertThat(payload.heartRateDaily.single().restingBpm).isEqualTo(54)
            assertThat(payload.exercise).containsExactly(
                AiExercise(today, LocalTime.of(18, 48), "exercise_type_walking", 62),
            )
            assertThat(payload.sleep).containsExactly(
                AiSleep(
                    wakeDate = today,
                    bedTime = LocalTime.of(23, 0),
                    wakeTime = LocalTime.of(7, 0),
                    inBedMinutes = 480,
                    asleepMinutes = 450,
                    stageMinutes = mapOf(SleepStageGroup.DEEP to 70L, SleepStageGroup.AWAKE to 30L),
                    napMinutes = 20,
                ),
            )
        }

    @Test
    fun `given a day with only a nap then the night fields are null`() =
        runTest {
            fixture.sleep.data.value = listOf(SleepDay(today, night = null, naps = listOf(nap(today))))

            val row = fixture.build(AiScope.Dashboard, AiBudget.FULL).sleep.single()

            assertThat(row.bedTime).isNull()
            assertThat(row.asleepMinutes).isNull()
            assertThat(row.napMinutes).isEqualTo(20)
        }

    @Test
    fun `given each type when FULL trend then the older days are averaged per type`() =
        runTest {
            val old = today.minusDays(100)
            fixture.calories.data.value = listOf(DailyCalories(old, 2_000.0, null, Instant.EPOCH))
            fixture.heartRate.data.value = listOf(HeartRateDaily(old, 50, 70, 90, null, 3, Instant.EPOCH))
            fixture.exercise.data.value = listOf(walk(old), walk(old))
            fixture.sleep.data.value = listOf(night(old))
            fixture.weight.data.value =
                listOf(weightAt("${old}T08:00:00Z", 80.0), weightAt("${old}T20:00:00Z", 81.0))

            suspend fun average(type: HealthDataType) =
                fixture
                    .build(AiScope.TypeTrend(type), AiBudget.FULL)
                    .weeks
                    .single()
                    .average

            assertThat(average(HealthDataType.CALORIES)).isEqualTo(2_000.0)
            assertThat(average(HealthDataType.HEART_RATE)).isEqualTo(70.0)
            assertThat(average(HealthDataType.EXERCISE)).isEqualTo(124.0)
            assertThat(average(HealthDataType.SLEEP)).isEqualTo(450.0)
            assertThat(average(HealthDataType.WEIGHT)).isEqualTo(80.5)
        }

    @Test
    fun `given two calls on the same data then payloads are equal`() =
        runTest {
            fixture.steps.data.value = stepDays(10)

            assertThat(fixture.build(AiScope.Dashboard, AiBudget.FULL))
                .isEqualTo(fixture.build(AiScope.Dashboard, AiBudget.FULL))
        }

    @Test
    fun `given a DST week then each day appears once`() =
        runTest {
            val madrid = AiFixture(now = "2026-10-27T23:30:00Z", zone = ZoneId.of("Europe/Madrid"))
            val last = LocalDate.of(2026, 10, 28)
            madrid.steps.data.value =
                (0L until 20).map { DailySteps(last.minusDays(it), 1, Instant.EPOCH) }

            val payload = madrid.build(AiScope.Dashboard, AiBudget.COMPACT)

            assertThat(payload.steps.map { it.date })
                .isEqualTo((13L downTo 0).map { last.minusDays(it) })
        }

    private fun walk(day: LocalDate) =
        ExerciseSession(
            id = "e-$day",
            exerciseTypeCode = 79,
            title = "secret title",
            notes = "secret notes",
            start = Instant.parse("${day}T18:48:00Z"),
            startOffsetSeconds = null,
            end = Instant.parse("${day}T19:50:00Z"),
            endOffsetSeconds = null,
            originPackage = "pkg",
            localDate = day,
        )

    private fun nap(day: LocalDate) =
        SleepSession(
            id = "nap",
            title = null,
            start = Instant.parse("${day}T15:00:00Z"),
            startOffsetSeconds = null,
            end = Instant.parse("${day}T15:20:00Z"),
            endOffsetSeconds = null,
            originPackage = "pkg",
            wakeDate = day,
            stages = emptyList(),
        )

    /** Written at UTC+1: 22:00Z is 23:00 on the writer's clock. */
    private fun night(day: LocalDate): SleepDay {
        val start = Instant.parse("${day.minusDays(1)}T22:00:00Z")
        val end = Instant.parse("${day}T06:00:00Z")
        val session = SleepSession("night", null, start, 3_600, end, 3_600, "pkg", day, emptyList())
        val night =
            SleepNight(
                wakeDate = day,
                start = start,
                end = end,
                inBed = Duration.ofMinutes(480),
                asleep = Duration.ofMinutes(450),
                awake = Duration.ofMinutes(30),
                stageTotals =
                    mapOf(
                        SleepStageType.DEEP to Duration.ofMinutes(70),
                        SleepStageType.AWAKE to Duration.ofMinutes(20),
                        SleepStageType.OUT_OF_BED to Duration.ofMinutes(10),
                    ),
                hasStages = true,
                sessionIds = listOf("night"),
            )
        return SleepDay(day, night, naps = listOf(nap(day)), sessions = listOf(session, nap(day)))
    }
}
