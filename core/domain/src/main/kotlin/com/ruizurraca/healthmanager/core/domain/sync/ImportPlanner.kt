package com.ruizurraca.healthmanager.core.domain.sync

import java.time.Duration
import java.time.Instant

/** One import block, half-open `[start, end)`; index 0 is the newest. */
data class ImportBlock(
    val index: Int,
    val start: Instant,
    val end: Instant,
)

/** Splits a fixed import window into the newest-first 7-day blocks, never reading a new clock. */
object ImportPlanner {
    private val BLOCK: Duration = Duration.ofDays(7)

    fun totalBlocks(range: Duration): Int {
        require(!range.isNegative && !range.isZero) { "range must be positive" }
        val blocks = (range.toMinutes() + BLOCK.toMinutes() - 1) / BLOCK.toMinutes()
        return blocks.toInt().coerceAtLeast(1)
    }

    fun blocks(
        windowStart: Instant,
        windowEnd: Instant,
        totalBlocks: Int,
    ): List<ImportBlock> {
        require(windowStart < windowEnd) { "windowStart must precede windowEnd" }
        require(totalBlocks >= 1) { "totalBlocks must be at least 1" }
        require(totalBlocks == totalBlocks(Duration.between(windowStart, windowEnd))) {
            "totalBlocks does not match the window"
        }
        return (0 until totalBlocks).map { index ->
            val end = windowEnd.minus(BLOCK.multipliedBy(index.toLong()))
            val start = maxOf(windowStart, end.minus(BLOCK))
            ImportBlock(index, start, end)
        }
    }

    fun remaining(
        windowStart: Instant,
        windowEnd: Instant,
        completedBlocks: Int,
        totalBlocks: Int,
    ): List<ImportBlock> {
        require(completedBlocks in 0..totalBlocks) { "completedBlocks out of range" }
        return blocks(windowStart, windowEnd, totalBlocks).drop(completedBlocks)
    }
}
