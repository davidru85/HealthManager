package com.ruizurraca.healthmanager.core.domain

import java.time.Instant

data class HrSample(
    val id: String,
    val origin: String,
    val time: Instant,
)

/** Per UTC epoch minute, only the best-ranked origin present keeps its samples. */
class HeartRateMinuteDeduplicator(
    private val priority: SourcePriority,
) {
    fun duplicates(samples: List<HrSample>): Set<String> {
        val byMinute = samples.groupBy { it.time.epochSecond / SECONDS_PER_MINUTE }
        return byMinute.values
            .flatMap { minuteSamples ->
                val bestOrigin = minuteSamples.minByOrNull { priority.rank(it.origin) }?.origin
                minuteSamples.filter { it.origin != bestOrigin }.map { it.id }
            }.toSet()
    }

    private companion object {
        const val SECONDS_PER_MINUTE = 60L
    }
}
