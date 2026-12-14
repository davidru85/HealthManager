package com.ruizurraca.healthmanager.core.domain

/** Configured source order: index is the rank; unknown origins tie after every listed one. */
class SourcePriority(
    private val ordered: List<String>,
) {
    private val ranks: Map<String, Int> = ordered.withIndex().associate { (index, origin) -> origin to index }

    fun rank(origin: String): Int = ranks[origin] ?: ordered.size

    val comparator: Comparator<String> = compareBy<String> { rank(it) }.thenBy { it }
}
