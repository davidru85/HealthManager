package com.ruizurraca.healthmanager.core.database.model

import java.time.Instant

/** Import cursor and block counters; the window bounds are fixed before the first read. */
data class CursorUpdate(
    val cursorStart: Instant?,
    val windowStart: Instant,
    val windowEnd: Instant,
    val completedBlocks: Int,
    val totalBlocks: Int,
)
