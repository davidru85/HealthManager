package com.ruizurraca.healthmanager.core.domain

import java.time.Duration
import java.time.Instant

data class TimedInterval(
    val id: String,
    val origin: String,
    val start: Instant,
    val end: Instant,
    val kind: Int = 0,
) {
    init {
        require(!end.isBefore(start)) { "end must not precede start" }
    }
}

/** Overlap of the shorter interval, as a fraction; a zero-length interval never overlaps. */
fun overlapRatio(
    a: TimedInterval,
    b: TimedInterval,
): Double {
    val shorter = minOf(Duration.between(a.start, a.end), Duration.between(b.start, b.end))
    val overlapStart = maxOf(a.start, b.start)
    val overlapEnd = minOf(a.end, b.end)
    val overlaps = !shorter.isZero && !shorter.isNegative && overlapEnd > overlapStart
    return if (overlaps) {
        Duration.between(overlapStart, overlapEnd).toMillis().toDouble() / shorter.toMillis().toDouble()
    } else {
        0.0
    }
}

/**
 * Greedy duplicate resolution by priority, start and id: an item is a duplicate of the first winner
 * from a different origin with a matching kind and at least half of the shorter interval overlapping.
 */
class IntervalDeduplicator(
    private val priority: SourcePriority,
    private val sameKind: (Int, Int) -> Boolean = { _, _ -> true },
) {
    fun resolve(items: List<TimedInterval>): Map<String, String> {
        val ordered =
            items.sortedWith(
                compareBy<TimedInterval> { priority.rank(it.origin) }.thenBy { it.start }.thenBy { it.id },
            )
        val winners = mutableListOf<TimedInterval>()
        val duplicates = mutableMapOf<String, String>()
        ordered.forEach { candidate ->
            val winner =
                winners.firstOrNull { existing ->
                    existing.origin != candidate.origin &&
                        sameKind(existing.kind, candidate.kind) &&
                        overlapRatio(existing, candidate) >= MIN_OVERLAP
                }
            if (winner == null) winners += candidate else duplicates[candidate.id] = winner.id
        }
        return duplicates
    }

    private companion object {
        const val MIN_OVERLAP = 0.5
    }
}
