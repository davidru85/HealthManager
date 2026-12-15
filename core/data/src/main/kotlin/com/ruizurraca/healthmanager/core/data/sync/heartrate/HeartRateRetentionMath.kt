package com.ruizurraca.healthmanager.core.data.sync.heartrate

/** One condensed bucket: exact sum and count, so the displayed average is derived, never merged. */
data class RetainedBucket(
    val origin: String,
    val bucketStartEpochMs: Long,
    val minBpm: Int,
    val maxBpm: Int,
    val bpmSum: Long,
    val samplesCount: Int,
    val avgBpm: Int,
)

/**
 * The retention arithmetic. The two rules that matter:
 *
 * - the sum is carried exactly. Reconstructing it from the rounded average (`avg * count`) would
 *   drift a little on every merge, and the drift is invisible until a day's average is wrong.
 * - the bucket start uses `floorMod`, so a pre-epoch timestamp lands in the earlier bucket instead
 *   of being rounded forward to zero.
 */
object BucketMerge {
    fun bucketStartFor(
        timeEpochMs: Long,
        bucketMillis: Long,
    ): Long = timeEpochMs - Math.floorMod(timeEpochMs, bucketMillis)

    fun of(
        bpms: List<Int>,
        bucketMillis: Long,
        origin: String,
        bucketStart: Long,
    ): RetainedBucket {
        require(bpms.isNotEmpty()) { "a bucket needs at least one sample" }
        val sum = bpms.sumOf { it.toLong() }
        return RetainedBucket(
            origin = origin,
            bucketStartEpochMs = bucketStart,
            minBpm = bpms.min(),
            maxBpm = bpms.max(),
            bpmSum = sum,
            samplesCount = bpms.size,
            avgBpm = halfUp(sum, bpms.size),
        )
    }

    /** Merges an existing bucket with newly expired samples; a null [incoming] leaves it untouched. */
    fun merge(
        existing: RetainedBucket,
        incoming: RetainedBucket?,
    ): RetainedBucket {
        if (incoming == null) return existing
        val sum = Math.addExact(existing.bpmSum, incoming.bpmSum)
        val count = Math.addExact(existing.samplesCount, incoming.samplesCount)
        return RetainedBucket(
            origin = existing.origin,
            bucketStartEpochMs = existing.bucketStartEpochMs,
            minBpm = minOf(existing.minBpm, incoming.minBpm),
            maxBpm = maxOf(existing.maxBpm, incoming.maxBpm),
            bpmSum = sum,
            samplesCount = count,
            avgBpm = halfUp(sum, count),
        )
    }

    /** `(2*sum + n) / (2*n)` is half-up on integers; a Double division rounds 72.5 the wrong way. */
    fun halfUp(
        sum: Long,
        count: Int,
    ): Int = ((2 * sum + count) / (2L * count)).toInt()
}
