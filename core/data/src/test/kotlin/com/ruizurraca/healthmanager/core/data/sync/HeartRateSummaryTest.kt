package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateSummary
import org.junit.Test

/** The mean is half-up on integers: a floating point mean would round 72.5 the wrong way. */
class HeartRateSummaryTest {
    @Test
    fun `given an exact mean then it is that value`() {
        assertThat(HeartRateSummary.of(listOf(60, 70, 80))?.avgBpm).isEqualTo(70)
    }

    @Test
    fun `given a half value then it rounds up`() {
        // 72.5 must become 73, not 72.
        assertThat(HeartRateSummary.of(listOf(72, 73))?.avgBpm).isEqualTo(73)
    }

    @Test
    fun `given a value below half then it rounds down`() {
        // 72.33 must become 72.
        assertThat(HeartRateSummary.of(listOf(72, 72, 73))?.avgBpm).isEqualTo(72)
    }

    @Test
    fun `given one sample then all three values are it`() {
        val summary = HeartRateSummary.of(listOf(65))!!
        assertThat(summary.minBpm).isEqualTo(65)
        assertThat(summary.avgBpm).isEqualTo(65)
        assertThat(summary.maxBpm).isEqualTo(65)
        assertThat(summary.samplesCount).isEqualTo(1)
    }

    @Test
    fun `given no samples then there is no summary, not a zero`() {
        assertThat(HeartRateSummary.of(emptyList())).isNull()
    }

    @Test
    fun `given a large count then the mean does not overflow`() {
        val many = List(100_000) { 120 }
        assertThat(HeartRateSummary.of(many)?.avgBpm).isEqualTo(120)
    }
}
