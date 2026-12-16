package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import java.time.LocalDate

/**
 * The applier now reports what it wrote, deleted and which days it dirtied, because the canonical
 * `TypeSyncResult` needs those counts. Tests that only care about the dirty days build one of these
 * instead of spelling an empty result every time.
 */
internal fun applied(vararg days: LocalDate): ApplyResult =
    ApplyResult(written = 0, skippedStale = 0, deleted = 0, dirtyDays = days.toSet())

internal fun applied(
    written: Int,
    deleted: Int,
    vararg days: LocalDate,
): ApplyResult = ApplyResult(written = written, skippedStale = 0, deleted = deleted, dirtyDays = days.toSet())

/** A drain that reports every requested day as recomputed. */
internal fun dayCount(pending: List<LocalDate>): Int = pending.size
