package com.ruizurraca.healthmanager.core.domain.ai

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.doesNotContain
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import com.ruizurraca.healthmanager.core.model.HeartRatePoint
import com.ruizurraca.healthmanager.core.model.HeartRateRange
import com.ruizurraca.healthmanager.core.model.HourlySteps
import com.ruizurraca.healthmanager.core.model.SleepDetail
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.SleepStageSegment
import com.ruizurraca.healthmanager.core.model.WeightEntry
import com.ruizurraca.healthmanager.core.model.ai.AiBudget
import com.ruizurraca.healthmanager.core.model.ai.AiHeartRateHour
import com.ruizurraca.healthmanager.core.model.ai.AiHeartRateSegment
import com.ruizurraca.healthmanager.core.model.ai.AiHourlySteps
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import com.ruizurraca.healthmanager.core.model.ai.AiSleepStageBlock
import com.ruizurraca.healthmanager.core.model.ai.AiSteps
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class BuildAiItemPayloadTest {
    private val fixture = AiFixture()
    private val day = LocalDate.of(2026, 12, 30)

    @Test
    fun `given a steps day then its total and hours are sent`() =
        runTest {
            fixture.steps.day.value = DailySteps(day, 9_000, Instant.EPOCH)
            fixture.steps.hourly.value = listOf(HourlySteps(0, day, 15, 0, 8_515))

            val payload = fixture.build(AiScope.StepsDay(day), AiBudget.FULL)

            assertThat(payload.steps).containsExactly(AiSteps(day, 9_000))
            assertThat(payload.stepsHourly).containsExactly(AiHourlySteps(15, 8_515))
        }

    @Test
    fun `given a night across midnight then times are local wall-clock`() =
        runTest {
            fixture.sleep.details.value = mapOf("n" to night())
            fixture.heartRate.ranges.value = range(nightStart, nightEnd, nightStart.plusSeconds(60) to 55.0)

            val payload = fixture.build(AiScope.SleepNight("n"), AiBudget.FULL)

            val row = payload.sleep.single()
            assertThat(row.bedTime).isEqualTo(LocalTime.of(23, 0))
            assertThat(row.wakeTime).isEqualTo(LocalTime.of(7, 0))
            assertThat(payload.stages).containsExactly(
                AiSleepStageBlock(SleepStageGroup.DEEP, LocalTime.of(23, 0), 90),
            )
            assertThat(payload.heartRateWindow?.minAt).isEqualTo(LocalTime.of(23, 1))
            assertThat(fixture.heartRate.rangeCalls).containsExactly(nightStart to nightEnd)
        }

    @Test
    fun `given COMPACT night then there is no stage list and 6 segments`() =
        runTest {
            fixture.sleep.details.value = mapOf("n" to night())
            fixture.heartRate.ranges.value = everyTenMinutes(nightStart, nightEnd)

            val payload = fixture.build(AiScope.SleepNight("n"), AiBudget.COMPACT)

            assertThat(payload.stages).isEmpty()
            assertThat(payload.heartRateWindow!!.segments).hasSize(6)
        }

    @Test
    fun `given an exercise with title and notes then neither is in the payload`() =
        runTest {
            fixture.exercise.sessions.value = mapOf("e" to walk)

            val payload = fixture.build(AiScope.ExerciseSessionScope("e"), AiBudget.FULL)

            assertThat(payload.exercise.single().minutes).isEqualTo(60)
            assertThat(payload.toString()).doesNotContain("secret")
            assertThat(payload.toString()).doesNotContain("com.writer")
        }

    @Test
    fun `given points in 3 of 12 slices then 3 segments`() =
        runTest {
            fixture.exercise.sessions.value = mapOf("e" to walk)
            fixture.heartRate.ranges.value =
                range(
                    walk.start,
                    walk.end,
                    walk.start to 90.0,
                    walk.start.plusSeconds(60) to 100.0,
                    walk.start.plusSeconds(1_800) to 120.0,
                    walk.end to 80.0,
                )

            val window = fixture.build(AiScope.ExerciseSessionScope("e"), AiBudget.FULL).heartRateWindow!!

            assertThat(window.segments).containsExactly(
                AiHeartRateSegment(LocalTime.of(18, 0), 90, 95, 100),
                AiHeartRateSegment(LocalTime.of(18, 30), 120, 120, 120),
                AiHeartRateSegment(LocalTime.of(18, 55), 80, 80, 80),
            )
            assertThat(window.maxAt).isEqualTo(LocalTime.of(18, 30))
        }

    @Test
    fun `given no heart-rate points then the window is absent`() =
        runTest {
            fixture.exercise.sessions.value = mapOf("e" to walk)

            val payload = fixture.build(AiScope.ExerciseSessionScope("e"), AiBudget.FULL)

            assertThat(payload.heartRateWindow).isNull()
        }

    @Test
    fun `given a heart-rate day then its stats and hours are sent`() =
        runTest {
            fixture.heartRate.data.value = listOf(HeartRateDaily(day, 50, 62, 88, 54, 3, Instant.EPOCH))
            val start = Instant.parse("2026-12-30T00:00:00Z")
            val end = Instant.parse("2026-12-31T00:00:00Z")
            fixture.heartRate.ranges.value =
                range(
                    start,
                    end,
                    Instant.parse("2026-12-30T07:00:00Z") to 50.0,
                    Instant.parse("2026-12-30T07:30:00Z") to 88.0,
                )

            val payload = fixture.build(AiScope.HeartRateDayScope(day), AiBudget.FULL)

            assertThat(payload.heartRateDaily.single().restingBpm).isEqualTo(54)
            assertThat(payload.heartRateHourly).containsExactly(AiHeartRateHour(7, 50, 69, 88))
            assertThat(fixture.heartRate.rangeCalls).containsExactly(start to end)
        }

    @Test
    fun `given a weight entry then it and the earlier 90 days are sent`() =
        runTest {
            val entries = (0L..100).map { weight("w$it", day.minusDays(it)) }
            fixture.weight.sessions.value = mapOf("w1" to entries[1])
            fixture.weight.data.value = entries

            val full = fixture.build(AiScope.WeightEntryScope("w1"), AiBudget.FULL)
            val compact = fixture.build(AiScope.WeightEntryScope("w1"), AiBudget.COMPACT)

            // The entry itself plus 90 days before it; the newer one of today is not "before".
            assertThat(full.weight).hasSize(91)
            assertThat(full.weight.last().date).isEqualTo(day.minusDays(1))
            assertThat(compact.weight).hasSize(10)
            assertThat(compact.weight.last().date).isEqualTo(day.minusDays(1))
        }

    @Test
    fun `given an unknown id then hasData is false`() =
        runTest {
            val scopes =
                listOf(
                    AiScope.SleepNight("x"),
                    AiScope.ExerciseSessionScope("x"),
                    AiScope.WeightEntryScope("x"),
                    AiScope.StepsDay(day),
                    AiScope.HeartRateDayScope(day),
                )

            scopes.forEach { assertThat(fixture.build(it, AiBudget.FULL).hasData).isFalse() }
        }

    private val nightStart = Instant.parse("2026-12-29T22:00:00Z")
    private val nightEnd = Instant.parse("2026-12-30T06:00:00Z")

    private val walk =
        ExerciseSession(
            id = "e",
            exerciseTypeCode = 79,
            title = "secret title",
            notes = "secret notes",
            start = Instant.parse("2026-12-30T18:00:00Z"),
            startOffsetSeconds = null,
            end = Instant.parse("2026-12-30T19:00:00Z"),
            endOffsetSeconds = null,
            originPackage = "com.writer",
            localDate = LocalDate.of(2026, 12, 30),
        )

    private fun night() =
        SleepDetail(
            wakeDate = day,
            start = nightStart,
            end = nightEnd,
            inBed = Duration.ofHours(8),
            duration = Duration.ofHours(7),
            segments =
                listOf(SleepStageSegment(SleepStageGroup.DEEP, nightStart, nightStart.plusSeconds(5_400))),
            breakdown = mapOf(SleepStageGroup.DEEP to Duration.ofMinutes(90)),
            startOffsetSeconds = 3_600,
            endOffsetSeconds = 3_600,
        )

    private fun weight(
        id: String,
        date: LocalDate,
    ) = WeightEntry(id, date.atTime(8, 0).toInstant(java.time.ZoneOffset.UTC), null, 80.0, "pkg", date)

    private fun range(
        start: Instant,
        end: Instant,
        vararg points: Pair<Instant, Double>,
    ): HeartRateRange {
        val values = points.map { it.second.toInt() }
        return HeartRateRange(
            start = start,
            end = end,
            points = points.map { HeartRatePoint(it.first, it.second) },
            minBpm = values.min(),
            avgBpm = values.average().toInt(),
            maxBpm = values.max(),
            fromBuckets = false,
        )
    }

    private fun everyTenMinutes(
        start: Instant,
        end: Instant,
    ) = range(
        start,
        end,
        *generateSequence(start) { it.plusSeconds(600) }
            .takeWhile { it < end }
            .map { it to 60.0 }
            .toList()
            .toTypedArray(),
    )
}
