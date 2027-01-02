package com.ruizurraca.healthmanager.core.domain

import com.ruizurraca.healthmanager.core.model.SleepSession
import com.ruizurraca.healthmanager.core.model.SleepStage
import com.ruizurraca.healthmanager.core.model.SleepStageType
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SleepAssemblerTest {
    private val zone = ZoneId.of("UTC")
    private val assembler = SleepAssembler(DayAssigner { zone })

    private fun at(
        hour: Int,
        minute: Int = 0,
        day: Int = 15,
    ): Instant = LocalDate.of(2026, 12, day).atTime(hour, minute).toInstant(ZoneOffset.UTC)

    private fun session(
        id: String = "s",
        start: Instant,
        end: Instant,
        origin: String = "com.test.watch",
        stages: List<SleepStage> = emptyList(),
    ) = SleepSession(
        id = id,
        title = null,
        start = start,
        startOffsetSeconds = 0,
        end = end,
        endOffsetSeconds = 0,
        originPackage = origin,
        wakeDate = end.atZone(zone).toLocalDate(),
        stages = stages,
    )

    @Test
    fun `given a night session then the wake date is the day the sleep ends`() {
        val night = session(start = at(23, 30, day = 14), end = at(7, 15))

        assertEquals(LocalDate.of(2026, 12, 15), assembler.assemble(listOf(night)).single().date)
    }

    @Test
    fun `given starts around nine and twenty then naps are recognised by the boundary rules`() {
        assertFalse(assembler.isNap(session(start = at(8, 59, day = 14), end = at(9, 30, day = 14))))
        assertTrue(assembler.isNap(session(start = at(9, 0, day = 14), end = at(9, 30, day = 14))))
        assertTrue(assembler.isNap(session(start = at(19, 59, day = 14), end = at(20, 30, day = 14))))
        assertFalse(assembler.isNap(session(start = at(20, 0, day = 14), end = at(20, 30, day = 14))))
    }

    @Test
    fun `given a nap just under three hours then it is a nap but exactly three is not`() {
        val under = session(start = at(9, 0, day = 14), end = at(11, 59, day = 14))
        val exactly = session(start = at(9, 0, day = 14), end = at(12, 0, day = 14))

        assertTrue(assembler.isNap(under))
        assertFalse(assembler.isNap(exactly))
    }

    @Test
    fun `given two same origin nights with a forty minute gap then they merge and the gap is awake`() {
        val first = session(id = "a", start = at(23, 0, day = 14), end = at(2, 0))
        val second = session(id = "b", start = at(2, 40), end = at(7, 0))

        val night = assembler.assemble(listOf(first, second)).single().night!!

        assertEquals(Duration.ofHours(8), night.inBed)
        assertEquals(Duration.ofMinutes(40), night.awake)
        assertEquals(listOf("a", "b"), night.sessionIds)
    }

    @Test
    fun `given a gap of exactly two hours then the nights stay separate`() {
        val first = session(id = "a", origin = "watch", start = at(23, 0, day = 14), end = at(1, 0))
        val second = session(id = "b", origin = "watch", start = at(3, 0), end = at(7, 0))

        val days = assembler.assemble(listOf(first, second))

        // Same wake date, two separate nights: the day keeps the latest one as its night.
        assertEquals(1, days.size)
        assertEquals(Duration.ofHours(4), days.single().night!!.inBed)
    }

    @Test
    fun `given different origins then the nights never merge`() {
        val first = session(id = "a", origin = "watch", start = at(23, 0, day = 14), end = at(2, 0))
        val second = session(id = "b", origin = "phone", start = at(2, 10), end = at(7, 0))

        val days = assembler.assemble(listOf(first, second))

        assertEquals(1, days.size)
        // Each origin keeps its own night; the day exposes the last one to end.
        assertEquals(listOf("b"), days.single().night!!.sessionIds)
        assertEquals(Duration.ofHours(4).plusMinutes(50), days.single().night!!.inBed)
    }

    @Test
    fun `given a session without stages then asleep equals the duration and hasStages is false`() {
        val night = session(start = at(23, 0, day = 14), end = at(7, 0))

        val assembled = assembler.assemble(listOf(night)).single().night!!

        assertFalse(assembled.hasStages)
        assertEquals(Duration.ofHours(8), assembled.asleep)
    }

    @Test
    fun `given a nap then it appears apart and never inside the night`() {
        val night = session(id = "night", start = at(23, 0, day = 14), end = at(7, 0))
        val nap = session(id = "nap", start = at(15, 30), end = at(16, 10))

        val day = assembler.assemble(listOf(night, nap)).single()

        assertEquals(Duration.ofHours(8), day.night!!.asleep)
        assertEquals(listOf("nap"), day.naps.map { it.id })
    }

    @Test
    fun `given two identical night sessions from one origin then asleep equals one session and no exception`() {
        val a = session(id = "a", start = at(23, 0, day = 14), end = at(7, 0))
        val b = session(id = "b", start = at(23, 0, day = 14), end = at(7, 0))

        // The sum of both durations used to exceed the in-bed span, making `awake` negative.
        val night = assembler.assemble(listOf(a, b)).single().night!!

        assertEquals(Duration.ofHours(8), night.inBed)
        assertEquals(Duration.ofHours(8), night.asleep)
        assertEquals(Duration.ZERO, night.awake)
    }

    @Test
    fun `given a session contained in a longer one then end is the longer end`() {
        val long = session(id = "a", start = at(22, 0, day = 14), end = at(8, 0))
        val inner = session(id = "b", start = at(23, 0, day = 14), end = at(7, 0))

        val night = assembler.assemble(listOf(long, inner)).single().night!!

        assertEquals(at(8, 0), night.end)
        assertEquals(Duration.ofHours(10), night.inBed)
        assertEquals(Duration.ofHours(10), night.asleep)
        assertEquals(Duration.ZERO, night.awake)
    }

    @Test
    fun `given a session with null offset at 13 device local time then it is a nap`() {
        val midday = session(start = at(13, 0), end = at(13, 30)).copy(startOffsetSeconds = null)

        // No offset falls back to the device zone, the same fallback `DayAssigner` uses.
        assertTrue(SleepAssembler(DayAssigner { ZoneId.of("Europe/Madrid") }).isNap(midday))
    }

    @Test
    fun `given a night with stages then asleep is the union, not the sum, so awake is not negative`() {
        val a =
            session(
                id = "a",
                start = at(23, 0, day = 14),
                end = at(7, 0),
                stages = listOf(SleepStage(at(23, 0, day = 14), at(7, 0), SleepStageType.DEEP)),
            )
        val b =
            session(
                id = "b",
                start = at(23, 0, day = 14),
                end = at(7, 0),
                stages = listOf(SleepStage(at(23, 0, day = 14), at(7, 0), SleepStageType.DEEP)),
            )

        val night = assembler.assemble(listOf(a, b)).single().night!!

        assertEquals(Duration.ofHours(8), night.asleep)
        assertEquals(Duration.ZERO, night.awake)
    }

    @Test
    fun `given two overlapping sessions from one origin then they are one night`() {
        val first = session(id = "a", start = at(23, 0, day = 14), end = at(3, 0))
        val second = session(id = "b", start = at(2, 0), end = at(7, 0))

        val night = assembler.assemble(listOf(first, second)).single().night!!

        assertEquals(listOf("a", "b"), night.sessionIds)
        assertEquals(Duration.ofHours(8), night.inBed)
        assertEquals(Duration.ofHours(8), night.asleep)
    }

    @Test
    fun `given a contained session then a later continuation still joins the night`() {
        val long = session(id = "a", start = at(23, 0, day = 14), end = at(5, 0))
        val inner = session(id = "b", start = at(0, 0), end = at(1, 0))
        val later = session(id = "c", start = at(5, 30), end = at(7, 0))

        val night = assembler.assemble(listOf(long, inner, later)).single().night!!

        assertEquals(listOf("a", "b", "c"), night.sessionIds)
        assertEquals(Duration.ofHours(8), night.inBed)
        assertEquals(Duration.ofMinutes(450), night.asleep)
    }

    @Test
    fun `given a staged and an unstaged half then only the recorded awake time is removed`() {
        val staged =
            session(
                id = "a",
                start = at(23, 0, day = 14),
                end = at(2, 0),
                stages =
                    listOf(
                        SleepStage(at(23, 0, day = 14), at(1, 0), SleepStageType.DEEP),
                        SleepStage(at(1, 0), at(2, 0), SleepStageType.AWAKE),
                    ),
            )
        val unstaged = session(id = "b", start = at(2, 30), end = at(6, 0))

        val night = assembler.assemble(listOf(staged, unstaged)).single().night!!

        assertEquals(Duration.ofMinutes(330), night.asleep)
    }

    @Test
    fun `given an unknown stage then it counts as asleep`() {
        val night =
            session(
                start = at(23, 0, day = 14),
                end = at(7, 0),
                stages =
                    listOf(
                        SleepStage(at(23, 0, day = 14), at(3, 0), SleepStageType.LIGHT),
                        SleepStage(at(3, 0), at(7, 0), SleepStageType.UNKNOWN),
                    ),
            )

        assertEquals(
            Duration.ofHours(8),
            assembler
                .assemble(listOf(night))
                .single()
                .night!!
                .asleep,
        )
    }

    @Test
    fun `given two nights on one date then the one longest in bed is the night`() {
        val long = session(id = "long", start = at(23, 0, day = 14), end = at(5, 0))
        val short = session(id = "short", start = at(7, 30), end = at(8, 30))

        val night = assembler.assemble(listOf(long, short)).single().night!!

        assertEquals(listOf("long"), night.sessionIds)
    }
}
