package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypeSyncResult

/** One data type's sync behaviour. The engine orders and gates them; the runner does the work. */
interface TypeSyncer {
    val type: HealthDataType

    /** Permission strings this type cannot sync without; empty means always allowed. */
    val requiredPermissions: Set<String>

    /**
     * Returns what this type actually did, as the canonical `TypeSyncResult` (P2-01): the counts
     * `P5.md` requires, not a boolean. The engine aggregates them into the one `SyncReport` the UI
     * reads; a type that throws is the engine's `Failed`, not a partial `Synced`.
     *
     * [trigger] is a label only: `manual`, `periodic`, `initial`.
     */
    suspend fun sync(trigger: String): TypeSyncResult

    /**
     * Reads [window] and applies what is there. Never moves the changes token past what it covers and
     * never writes an import cursor. Stores a token first if the type has none. Recomputes the days it
     * dirtied.
     */
    suspend fun readWindow(window: com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow)
}
