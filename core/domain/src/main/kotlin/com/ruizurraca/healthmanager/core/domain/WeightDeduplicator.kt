package com.ruizurraca.healthmanager.core.domain

import java.time.Duration
import java.time.Instant

data class WeightPoint(
    val id: String,
    val origin: String,
    val time: Instant,
)

/** Weight duplicates: a different origin within ten minutes of an existing winner. */
class WeightDeduplicator(
    private val priority: SourcePriority,
) {
    fun resolve(items: List<WeightPoint>): Map<String, String> {
        val ordered =
            items.sortedWith(
                compareBy<WeightPoint> { priority.rank(it.origin) }.thenBy { it.time }.thenBy { it.id },
            )
        val winners = mutableListOf<WeightPoint>()
        val duplicates = mutableMapOf<String, String>()
        ordered.forEach { candidate ->
            val winner =
                winners.firstOrNull { existing ->
                    existing.origin != candidate.origin &&
                        Duration.between(existing.time, candidate.time).abs() <= WINDOW
                }
            if (winner == null) winners += candidate else duplicates[candidate.id] = winner.id
        }
        return duplicates
    }

    private companion object {
        val WINDOW: Duration = Duration.ofMinutes(10)
    }
}
