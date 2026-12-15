package com.ruizurraca.healthmanager.core.data.sync

import kotlin.test.Test
import kotlin.test.assertEquals

class OrphanReconciliationTest {
    private val windowStart = 1_000L
    private val windowEnd = 2_000L

    @Test
    fun `given local ids absent from the re-read window then only those are orphans`() {
        val orphans = OrphanReconciliation.orphans(local = setOf("a", "b", "c"), seen = setOf("a", "c"))

        assertEquals(setOf("b"), orphans)
    }

    @Test
    fun `given a record whose start is after the window end then it is never an orphan`() {
        val local =
            mapOf(
                "late" to OrphanReconciliation.Span(2_100, 2_500),
                "in" to OrphanReconciliation.Span(1_100, 1_500),
            )

        val orphans = OrphanReconciliation.orphansInWindow(local, seen = emptySet(), windowStart, windowEnd)

        assertEquals(setOf("in"), orphans)
    }

    @Test
    fun `given a record beginning before the window and ending inside it then it is an orphan`() {
        val local = mapOf("straddling" to OrphanReconciliation.Span(500, 1_200))

        val orphans = OrphanReconciliation.orphansInWindow(local, seen = emptySet(), windowStart, windowEnd)

        assertEquals(setOf("straddling"), orphans)
    }

    @Test
    fun `given two classes with disjoint ids then each is compared only with its own seen set`() {
        val stepsLocal = mapOf("s1" to OrphanReconciliation.Span(1_100, 1_500))
        val sleepLocal = mapOf("z1" to OrphanReconciliation.Span(1_100, 1_500))

        val steps = OrphanReconciliation.orphansInWindow(stepsLocal, seen = setOf("z1"), windowStart, windowEnd)
        val sleep = OrphanReconciliation.orphansInWindow(sleepLocal, seen = setOf("s1"), windowStart, windowEnd)

        assertEquals(setOf("s1"), steps)
        assertEquals(setOf("z1"), sleep)
    }

    @Test
    fun `given a revoked optional class then its ids are not candidates and the cache stays`() {
        val plan =
            OrphanReconciliation.plan(
                classes = mapOf("optional" to (mapOf("x" to OrphanReconciliation.Span(1_100, 1_500)) to false)),
                windowStart = windowStart,
                windowEnd = windowEnd,
            )

        // The class is reported as unreadable so the caller keeps its cache; nothing is deleted.
        assertEquals(emptySet<String>(), plan.deletionCandidates)
        assertEquals(setOf("optional"), plan.clearedClasses)
    }
}
