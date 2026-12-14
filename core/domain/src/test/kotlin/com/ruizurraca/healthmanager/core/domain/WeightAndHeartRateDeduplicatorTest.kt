package com.ruizurraca.healthmanager.core.domain

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class WeightAndHeartRateDeduplicatorTest {
    private val start = Instant.parse("2026-12-15T10:00:00Z")
    private val priority = SourcePriority(listOf("watch", "phone"))

    @Test
    fun `given two origins exactly ten minutes apart then the lower priority is duplicate`() {
        val deduplicator = WeightDeduplicator(priority)

        val result =
            deduplicator.resolve(
                listOf(WeightPoint("w", "watch", start), WeightPoint("p", "phone", start.plus(Duration.ofMinutes(10)))),
            )

        assertEquals(mapOf("p" to "w"), result)
    }

    @Test
    fun `given ten minutes and one second then both are kept`() {
        val deduplicator = WeightDeduplicator(priority)

        val result =
            deduplicator.resolve(
                listOf(
                    WeightPoint("w", "watch", start),
                    WeightPoint("p", "phone", start.plus(Duration.ofMinutes(10)).plusSeconds(1)),
                ),
            )

        assertEquals(emptyMap(), result)
    }

    @Test
    fun `given the same origin then never a duplicate`() {
        val deduplicator = WeightDeduplicator(priority)

        val result =
            deduplicator.resolve(
                listOf(WeightPoint("a", "watch", start), WeightPoint("b", "watch", start.plusSeconds(60))),
            )

        assertEquals(emptyMap(), result)
    }

    @Test
    fun `given two origins in the same minute then the lower rank samples are flagged`() {
        val deduplicator = HeartRateMinuteDeduplicator(priority)

        val duplicates =
            deduplicator.duplicates(
                listOf(
                    HrSample("w1", "watch", start.plusSeconds(10)),
                    HrSample("p1", "phone", start.plusSeconds(20)),
                ),
            )

        assertEquals(setOf("p1"), duplicates)
    }

    @Test
    fun `given an origin present only in other minutes then its samples are untouched`() {
        val deduplicator = HeartRateMinuteDeduplicator(priority)

        val duplicates =
            deduplicator.duplicates(
                listOf(
                    HrSample("w1", "watch", start.plusSeconds(10)),
                    HrSample("p1", "phone", start.plus(Duration.ofMinutes(1))),
                ),
            )

        assertEquals(emptySet(), duplicates)
    }

    @Test
    fun `given samples either side of a minute boundary then they are different minutes`() {
        val deduplicator = HeartRateMinuteDeduplicator(priority)
        val boundary = Instant.parse("2026-12-15T12:00:59.999Z")

        val duplicates =
            deduplicator.duplicates(
                listOf(
                    HrSample("w1", "watch", boundary),
                    HrSample("p1", "phone", boundary.plusMillis(1)),
                ),
            )

        assertEquals(emptySet(), duplicates)
    }
}
