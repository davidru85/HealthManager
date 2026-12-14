package com.ruizurraca.healthmanager.core.domain.sync

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ImportPlannerTest {
    private val end = Instant.parse("2026-12-15T00:00:00Z")

    @Test
    fun `given a range when counting blocks then it is ceil of days over seven with a minimum of one`() {
        assertEquals(5, ImportPlanner.totalBlocks(Duration.ofDays(30)))
        assertEquals(53, ImportPlanner.totalBlocks(Duration.ofDays(365)))
        assertEquals(1, ImportPlanner.totalBlocks(Duration.ofDays(7)))
        assertEquals(1, ImportPlanner.totalBlocks(Duration.ofDays(1)))
    }

    @Test
    fun `given a window when planning then blocks are newest first contiguous and half open`() {
        val start = end.minus(Duration.ofDays(30))

        val blocks = ImportPlanner.blocks(start, end, 5)

        assertEquals(0, blocks.first().index)
        assertEquals(end, blocks.first().end)
        blocks.zipWithNext().forEach { (newer, older) ->
            assertEquals(older.end, newer.start)
        }
        assertTrue(blocks.all { it.start < it.end })
    }

    @Test
    fun `given an odd range then only the oldest block is shorter than seven days`() {
        val start = end.minus(Duration.ofDays(30))

        val blocks = ImportPlanner.blocks(start, end, 5)

        assertTrue(blocks.dropLast(1).all { Duration.between(it.start, it.end) == Duration.ofDays(7) })
        assertTrue(Duration.between(blocks.last().start, blocks.last().end) <= Duration.ofDays(7))
    }

    @Test
    fun `given a resume after two blocks then the remaining boundaries match the full plan`() {
        val start = end.minus(Duration.ofDays(30))
        val all = ImportPlanner.blocks(start, end, 5)

        val remaining = ImportPlanner.remaining(start, end, completedBlocks = 2, totalBlocks = 5)

        assertEquals(all.drop(2), remaining)
    }

    @Test
    fun `given an invalid window or counters then planning is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            ImportPlanner.blocks(end, end, 1)
        }
        assertFailsWith<IllegalArgumentException> {
            ImportPlanner.blocks(end.minus(Duration.ofDays(7)), end, 2)
        }
        assertFailsWith<IllegalArgumentException> {
            ImportPlanner.remaining(end.minus(Duration.ofDays(7)), end, completedBlocks = 2, totalBlocks = 1)
        }
    }
}
