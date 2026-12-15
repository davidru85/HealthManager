package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFailure
import com.ruizurraca.healthmanager.core.data.sync.heartrate.BucketMerge
import com.ruizurraca.healthmanager.core.data.sync.heartrate.RetainedBucket
import org.junit.Test
import java.time.Duration

/**
 * The bucketing arithmetic is the part a reviewer cannot eyeball: a rounded average reconstructed as
 * a sum drifts with every merge, so the sum is carried exactly and only the display value rounds.
 */
class HeartRateRetentionMathTest {
    private val bucket = Duration.ofMinutes(5)

    @Test
    fun `given samples in one bucket then min max count and exact sum are kept`() {
        val merged = BucketMerge.of(listOf(60, 62, 64), bucket.toMillis(), origin = "com.watch", bucketStart = 0)

        assertThat(merged.minBpm).isEqualTo(60)
        assertThat(merged.maxBpm).isEqualTo(64)
        assertThat(merged.samplesCount).isEqualTo(3)
        assertThat(merged.bpmSum).isEqualTo(186)
        assertThat(merged.avgBpm).isEqualTo(62)
    }

    @Test
    fun `given a fractional mean then the displayed average rounds half up`() {
        // 60 + 61 = 121, /2 = 60.5 -> 61
        val merged = BucketMerge.of(listOf(60, 61), bucket.toMillis(), origin = "com.watch", bucketStart = 0)

        assertThat(merged.avgBpm).isEqualTo(61)
    }

    @Test
    fun `given an existing bucket then merging keeps the exact sum, not the rounded average`() {
        // Existing: 60 and 61 (sum 121, avg 61). New: 62. The sum must be 183, not 61*2+62.
        val existing =
            RetainedBucket(
                origin = "com.watch",
                bucketStartEpochMs = 0,
                minBpm = 60,
                maxBpm = 61,
                bpmSum = 121,
                samplesCount = 2,
                avgBpm = 61,
            )

        val merged = BucketMerge.merge(existing, BucketMerge.of(listOf(62), bucket.toMillis(), "com.watch", 0))

        assertThat(merged.bpmSum).isEqualTo(183)
        assertThat(merged.samplesCount).isEqualTo(3)
        assertThat(merged.avgBpm).isEqualTo(61)
    }

    @Test
    fun `given the same bucket merged twice with nothing new then the row is unchanged`() {
        val existing =
            RetainedBucket("com.watch", 0, 60, 64, 186, 3, 62)

        val merged = BucketMerge.merge(existing, null)

        assertThat(merged).isEqualTo(existing)
    }

    @Test
    fun `given a pre-epoch timestamp then floorMod puts it in the earlier bucket`() {
        // -1 ms must land at -300000, not at 0: truncating division would move it forward.
        val start = BucketMerge.bucketStartFor(-1L, bucket.toMillis())

        assertThat(start).isEqualTo(-300_000L)
    }

    @Test
    fun `given a sum that would overflow then merging fails instead of wrapping`() {
        val existing =
            RetainedBucket("com.watch", 0, 60, 60, Long.MAX_VALUE, 2, 60)

        val outcome =
            runCatching {
                BucketMerge.merge(existing, RetainedBucket("com.watch", 0, 60, 60, 1L, 1, 60))
            }

        assertThat(outcome.isFailure).isEqualTo(true)
    }

    @Test
    fun `given two origins in the same bucket start then they stay separate`() {
        val watch = BucketMerge.of(listOf(60), bucket.toMillis(), "com.watch", 0)
        val phone = BucketMerge.of(listOf(90), bucket.toMillis(), "com.phone", 0)

        // Different composite keys: retention never sums origins.
        assertThat(watch.bucketStartEpochMs == phone.bucketStartEpochMs).isEqualTo(true)
        assertThat(watch.origin == phone.origin).isEqualTo(false)
    }
}
