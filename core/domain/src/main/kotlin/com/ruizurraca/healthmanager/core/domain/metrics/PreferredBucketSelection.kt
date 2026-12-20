package com.ruizurraca.healthmanager.core.domain.metrics

/**
 * SC-57: the winner is chosen **per bucket start** among the origins that have that bucket, never
 * once for the whole range. A globally preferred origin that recorded nothing in a bucket would
 * otherwise have that bucket filled from the second origin, inventing a reading. Equal ranks break
 * by origin name, so two runs cannot disagree.
 */
object PreferredBucketSelection {
    fun pick(
        buckets: List<PreferredBucket>,
        ranks: Map<String, Int>,
    ): List<PreferredBucket> =
        buckets
            .groupBy { it.bucketStart }
            .values
            .mapNotNull { candidates ->
                // Rank first, then the name: two runs over the same rows must pick the same origin,
                // and an unranked origin (Int.MAX_VALUE) sorts last without being dropped.
                candidates
                    .sortedWith(
                        compareBy({ ranks[it.originPackage] ?: Int.MAX_VALUE }, { it.originPackage }),
                    ).firstOrNull()
            }.sortedBy { it.bucketStart }
}
