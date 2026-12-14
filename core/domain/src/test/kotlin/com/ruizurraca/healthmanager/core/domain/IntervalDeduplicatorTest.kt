package com.ruizurraca.healthmanager.core.domain

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IntervalDeduplicatorTest {
    private val start = Instant.parse("2026-12-15T10:00:00Z")

    private fun at(minutes: Long) = start.plusSeconds(minutes * 60)

    private fun interval(
        id: String,
        origin: String,
        from: Long,
        to: Long,
        kind: Int = 0,
    ) = TimedInterval(id, origin, at(from), at(to), kind)

    private val priority = SourcePriority(listOf("watch", "phone"))

    @Test
    fun `given two origins overlapping exactly half of the shorter then the lower priority is duplicate`() {
        val deduplicator = IntervalDeduplicator(priority)
        val watch = interval("w", "watch", 0, 60)
        val phone = interval("p", "phone", 30, 90)

        assertEquals(mapOf("p" to "w"), deduplicator.resolve(listOf(watch, phone)))
    }

    @Test
    fun `given an overlap below half then both are kept`() {
        val deduplicator = IntervalDeduplicator(priority)

        assertEquals(
            emptyMap(),
            deduplicator.resolve(listOf(interval("w", "watch", 0, 60), interval("p", "phone", 31, 91))),
        )
    }

    @Test
    fun `given the same origin then neither is a duplicate`() {
        val deduplicator = IntervalDeduplicator(priority)

        assertEquals(
            emptyMap(),
            deduplicator.resolve(listOf(interval("a", "watch", 0, 60), interval("b", "watch", 10, 70))),
        )
    }

    @Test
    fun `given kind mismatch and neither generic then both are kept`() {
        val deduplicator = IntervalDeduplicator(priority, sameKind = { a, b -> a == b || a == 0 || b == 0 })

        assertEquals(
            emptyMap(),
            deduplicator.resolve(
                listOf(interval("w", "watch", 0, 60, kind = 1), interval("p", "phone", 0, 60, kind = 2)),
            ),
        )
    }

    @Test
    fun `given one generic kind then it is a duplicate`() {
        val deduplicator = IntervalDeduplicator(priority, sameKind = { a, b -> a == b || a == 0 || b == 0 })

        assertEquals(
            mapOf("p" to "w"),
            deduplicator.resolve(
                listOf(interval("w", "watch", 0, 60, kind = 0), interval("p", "phone", 0, 60, kind = 7)),
            ),
        )
    }

    @Test
    fun `given the priority order changes then the winner flips`() {
        val intervals = listOf(interval("w", "watch", 0, 60), interval("p", "phone", 0, 60))

        assertEquals(mapOf("p" to "w"), IntervalDeduplicator(priority).resolve(intervals))
        assertEquals(
            mapOf("w" to "p"),
            IntervalDeduplicator(SourcePriority(listOf("phone", "watch"))).resolve(intervals),
        )
    }

    @Test
    fun `given a zero length interval then the ratio is zero and it is kept`() {
        val empty = interval("e", "watch", 10, 10)

        assertEquals(0.0, overlapRatio(empty, interval("p", "phone", 0, 60)))
    }

    @Test
    fun `given the same items in another order then the result is identical`() {
        val intervals =
            listOf(interval("w", "watch", 0, 60), interval("p", "phone", 30, 90), interval("s", "scale", 20, 70))
        val deduplicator = IntervalDeduplicator(priority)

        assertEquals(deduplicator.resolve(intervals), deduplicator.resolve(intervals.reversed()))
    }
}
