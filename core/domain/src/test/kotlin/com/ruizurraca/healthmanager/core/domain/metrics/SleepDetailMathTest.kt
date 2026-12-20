package com.ruizurraca.healthmanager.core.domain.metrics

import com.ruizurraca.healthmanager.core.model.SleepDetail
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.SleepStageSegment
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/** Both denominators, pinned: the bar divides by the sum of the groups, the percentages by in bed. */
class SleepDetailMathTest {
    private val start = Instant.parse("2026-12-14T23:00:00Z")

    private fun at(minutes: Long): Instant = start.plusSeconds(minutes * 60)

    private fun segment(
        group: SleepStageGroup,
        from: Long,
        to: Long,
    ) = SleepStageSegment(group, at(from), at(to))

    private fun detail(
        segments: List<SleepStageSegment>,
        inBedMinutes: Long = 450,
    ) = SleepDetail(
        wakeDate = LocalDate.of(2026, 12, 15),
        start = start,
        end = at(inBedMinutes),
        inBed = Duration.ofMinutes(inBedMinutes),
        duration =
            segments.filter { it.group != SleepStageGroup.AWAKE }.fold(Duration.ZERO) { a, s ->
                a + Duration.between(s.start, s.end)
            },
        segments = segments,
        breakdown =
            segments.groupBy { it.group }.mapValues { (_, list) ->
                list.fold(Duration.ZERO) { a, s -> a + Duration.between(s.start, s.end) }
            },
    )

    @Test
    fun `given 30 min awake and 7 h asleep when computing percentages then awake is floor(30 over 450) percent`() {
        // 30 of 450 = 6.66% -> 6, floored, never 7.
        val percentages = SleepDetailMath.percentages(detail(listOf(segment(SleepStageGroup.AWAKE, 0, 30))))

        assertEquals(6, percentages[SleepStageGroup.AWAKE])
    }

    @Test
    fun `given four groups when summing the percentages then they may fall short of 100`() {
        // Each of 150/400/... is floored, so the total is under 100 and that is the pinned behaviour.
        val percentages =
            SleepDetailMath.percentages(
                detail(
                    listOf(
                        segment(SleepStageGroup.AWAKE, 0, 30),
                        segment(SleepStageGroup.LIGHT, 30, 200),
                        segment(SleepStageGroup.DEEP, 200, 300),
                        segment(SleepStageGroup.REM, 300, 450),
                    ),
                ),
            )

        val sum = percentages.values.sum()
        assertEquals(true, sum <= 100)
        assertEquals(6, percentages[SleepStageGroup.AWAKE])
    }

    @Test
    fun `given four groups when computing the proportion then the denominator is the sum of the groups`() {
        val proportion =
            SleepDetailMath.proportion(
                detail(
                    listOf(
                        segment(SleepStageGroup.AWAKE, 0, 100),
                        segment(SleepStageGroup.LIGHT, 100, 300),
                    ),
                ),
            )

        val total = proportion.sumOf { it.second.toDouble() }
        assertEquals(1.0, total, 0.001)
        assertEquals(SleepStageGroup.AWAKE, proportion.first().first)
    }

    @Test
    fun `given adjacent intervals of the same group then they are merged into one block`() {
        val merged =
            SleepDetailMath.segments(
                detail(
                    listOf(
                        segment(SleepStageGroup.LIGHT, 0, 30),
                        segment(SleepStageGroup.LIGHT, 30, 60),
                        segment(SleepStageGroup.DEEP, 60, 90),
                    ),
                ),
            )

        assertEquals(2, merged.size)
        assertEquals(SleepStageGroup.LIGHT, merged.first().group)
        assertEquals(at(60), merged.first().end)
    }

    @Test
    fun `given a fully covered night when computing percentages then the groups total 100`() {
        val percentages =
            SleepDetailMath.percentages(
                detail(
                    listOf(
                        segment(SleepStageGroup.AWAKE, 0, 225),
                        segment(SleepStageGroup.LIGHT, 225, 450),
                    ),
                    inBedMinutes = 450,
                ),
            )

        assertEquals(100, percentages.values.sum())
    }

    @Test
    fun `given only one group present then proportion has one entry and percentages only that group`() {
        val d = detail(listOf(segment(SleepStageGroup.DEEP, 0, 450)))

        assertEquals(1, SleepDetailMath.proportion(d).size)
        assertEquals(mapOf(SleepStageGroup.DEEP to 100), SleepDetailMath.percentages(d))
    }
}
