package com.ruizurraca.healthmanager.core.data.sync.heartrate

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The summary's numbers, hand-computed. The mean is the interesting one: it must be half-up with no
 * floating point, because `(60 + 61) / 2` as a Double is 60.5 and rounding it later is where off-by-one
 * averages come from.
 */
class HeartRateSummaryTest {
    @Test
    fun `given known samples then min, max and count are exact`() {
        val summary = HeartRateSummary.of(listOf(58, 72, 91, 64))

        assertEquals(58, summary?.minBpm)
        assertEquals(91, summary?.maxBpm)
        assertEquals(4, summary?.samplesCount)
    }

    @Test
    fun `given 60 and 61 then the mean is 61, half-up`() {
        // Sum 121 over 2 samples is 60.5; half-up is 61, and truncation would say 60.
        assertEquals(61, HeartRateSummary.of(listOf(60, 61))?.avgBpm)
    }

    @Test
    fun `given 60, 61 and 62 then the mean is 61`() {
        // Sum 183 over 3 is exactly 61.
        assertEquals(61, HeartRateSummary.of(listOf(60, 61, 62))?.avgBpm)
    }

    @Test
    fun `given a single sample then the mean is that sample`() {
        assertEquals(72, HeartRateSummary.of(listOf(72))?.avgBpm)
    }

    @Test
    fun `given no samples then there is no summary, not a zero`() {
        // Zero would claim a measured pulse of zero, which is a medical claim this app must not make.
        assertNull(HeartRateSummary.of(emptyList()))
    }

    @Test
    fun `given a long list then the sum does not overflow an Int`() {
        // 200_000 samples of 200 bpm exceeds Int.MAX_VALUE if the sum were an Int.
        val many = List(200_000) { 200 }

        assertEquals(200, HeartRateSummary.of(many)?.avgBpm)
        assertEquals(200_000, HeartRateSummary.of(many)?.samplesCount)
    }
}
