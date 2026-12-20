package com.ruizurraca.healthmanager.core.domain.metrics

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

/** SC-57: per bucket start, the best rank wins, ties break by name, and no bucket is invented. */
class PreferredBucketSelectionTest {
    private val t0 = Instant.parse("2026-12-15T09:00:00Z")
    private val t1 = Instant.parse("2026-12-15T09:05:00Z")

    private fun bucket(
        origin: String,
        start: Instant,
        avg: Int = 70,
    ) = PreferredBucket(
        origin,
        start,
        minBpm = avg,
        bpmSum = avg.toLong(),
        avgBpm = avg,
        maxBpm = avg,
        samplesCount = 1,
    )

    @Test
    fun `given the same bucket start on two origins when picking then the better rank wins`() {
        // "zeta" is ranked first and "alpha" second: a selection that compared names alone would
        // pick "alpha", so this pair pins the rank as the primary key.
        val picked =
            PreferredBucketSelection.pick(
                listOf(bucket("alpha", t0, 80), bucket("zeta", t0, 60)),
                ranks = mapOf("zeta" to 0, "alpha" to 1),
            )

        assertEquals(listOf("zeta"), picked.map { it.originPackage })
    }

    @Test
    fun `given equal ranks when picking then the origin name breaks the tie`() {
        // The rank is the first key: "zeta" sorts before "alpha" by name, so only the rank can make
        // "alpha" win. A selection that compared names alone would pick "zeta" here.
        val picked =
            PreferredBucketSelection.pick(
                listOf(bucket("zeta", t0), bucket("alpha", t0)),
                ranks = mapOf("zeta" to 9, "alpha" to 0),
            )

        assertEquals(listOf("alpha"), picked.map { it.originPackage })
    }

    @Test
    fun `given equal ranks then the name decides regardless of input order`() {
        // Fed zeta-first so a selection that kept the input order would pick "zeta".
        val picked =
            PreferredBucketSelection.pick(
                listOf(bucket("zeta", t0), bucket("alpha", t0)),
                ranks = mapOf("alpha" to 0, "zeta" to 0),
            )

        assertEquals(listOf("alpha"), picked.map { it.originPackage })
    }

    @Test
    fun `given an origin missing in one bucket when picking then the other fills only that bucket`() {
        val picked =
            PreferredBucketSelection.pick(
                listOf(bucket("watch", t0), bucket("phone", t1)),
                ranks = mapOf("watch" to 0, "phone" to 1),
            )

        assertEquals(listOf("watch", "phone"), picked.map { it.originPackage })
        assertEquals(listOf(t0, t1), picked.map { it.bucketStart })
    }

    @Test
    fun `given an unranked origin when picking then it sorts last`() {
        val picked =
            PreferredBucketSelection.pick(
                listOf(bucket("unknown", t0), bucket("watch", t0)),
                ranks = mapOf("watch" to 5),
            )

        assertEquals(listOf("watch"), picked.map { it.originPackage })
    }

    @Test
    fun `given nothing when picking then nothing`() {
        assertEquals(emptyList(), PreferredBucketSelection.pick(emptyList(), emptyMap()))
    }
}
