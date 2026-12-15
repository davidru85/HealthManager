package com.ruizurraca.healthmanager.core.data.sync

/**
 * Decides which local records a resync deletes: only ids inside the re-read window that the SDK did
 * not return **for that same record class** (SYNC_ENGINE §4.3). A record starting after the window
 * is never touched even on the same local date, and a class whose permission was revoked keeps its
 * cache instead of being deleted as if its data had disappeared.
 */
object OrphanReconciliation {
    data class Span(
        val start: Long,
        val end: Long,
    )

    data class ClassPlan(
        val deletionCandidates: Set<String>,
        val clearedClasses: Set<String>,
    )

    fun orphans(
        local: Set<String>,
        seen: Set<String>,
    ): Set<String> = local - seen

    fun orphansInWindow(
        local: Map<String, Span>,
        seen: Set<String>,
        windowStart: Long,
        windowEnd: Long,
    ): Set<String> =
        local
            .filter { (_, span) -> span.start < windowEnd && span.end > windowStart }
            .keys
            .filterNot { it in seen }
            .toSet()

    /**
     * Per class: [classes] maps a class name to its local spans and whether the class is still
     * readable. Unreadable classes are reported as cleared (their cache stays), never as deletions.
     */
    fun plan(
        classes: Map<String, Pair<Map<String, Span>, Boolean>>,
        windowStart: Long,
        windowEnd: Long,
        seenByClass: Map<String, Set<String>> = emptyMap(),
    ): ClassPlan {
        val deletions = linkedSetOf<String>()
        val cleared = linkedSetOf<String>()
        for ((name, entry) in classes) {
            val (spans, readable) = entry
            if (!readable) {
                cleared += name
                continue
            }
            deletions += orphansInWindow(spans, seenByClass[name].orEmpty(), windowStart, windowEnd)
        }
        return ClassPlan(deletions, cleared)
    }
}
