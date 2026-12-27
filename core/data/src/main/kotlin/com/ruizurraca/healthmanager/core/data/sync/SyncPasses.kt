package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import java.time.Clock
import java.time.ZoneId

/**
 * The read-only passes that wrap every run (ADR-031).
 *
 * They use [SyncEngine.readWindow], which applies records as upserts only: no changes token is
 * advanced and no import cursor is written, so a pass can never absorb the changes the import that
 * follows it must see, and it can never make a resumed import skip a block.
 */
class SyncPasses(
    private val engine: SyncEngine,
    private val clock: Clock,
    private val zone: () -> ZoneId,
) {
    /** From the start of the local day to now, for every permitted type. */
    suspend fun today() {
        val now = clock.instant()
        val start =
            now
                .atZone(zone())
                .toLocalDate()
                .atStartOfDay(zone())
                .toInstant()
        engine.readWindow(TimeWindow(start, now)) { true }
    }
}
