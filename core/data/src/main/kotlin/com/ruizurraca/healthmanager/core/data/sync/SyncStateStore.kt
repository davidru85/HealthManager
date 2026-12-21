package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.withWriteTransaction
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.domain.sync.ImportPlanner
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import java.time.Duration
import java.time.Instant

/**
 * Every sync-state mutation in one place: initial completion, success, failure counting, permission
 * flags and reset. A failure that must not count (permission/security, cancellation) leaves the
 * counter untouched.
 */
class SyncStateStore(
    private val databaseAccess: DatabaseAccess,
) {
    suspend fun get(type: HealthDataType): SyncStateEntity? = databaseAccess.read { it.syncStateDao().get(type) }

    suspend fun markInitialCompleted(
        type: HealthDataType,
        at: Instant,
    ) = mutate(type) { it.copy(initialSyncCompletedAtEpochMs = at.toEpochMilli()) }

    suspend fun markSuccess(
        type: HealthDataType,
        at: Instant,
    ) = mutate(type) {
        it.copy(
            lastSuccessAtEpochMs = at.toEpochMilli(),
            lastError = null,
            consecutiveFailures = 0,
            permissionMissing = false,
        )
    }

    suspend fun markFailure(
        type: HealthDataType,
        failure: SyncFailure,
        countAsFailure: Boolean = true,
    ) = mutate(type) {
        it.copy(
            lastError = encode(failure),
            consecutiveFailures = it.consecutiveFailures + if (countAsFailure) 1 else 0,
        )
    }

    suspend fun markPermissionMissing(
        type: HealthDataType,
        missing: Boolean,
    ) = mutate(type) { it.copy(permissionMissing = missing) }

    /** Stores a changes token with the record-class signature it was issued for. */
    suspend fun saveToken(
        type: HealthDataType,
        token: String,
        at: Instant,
        classes: Set<com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass>,
    ) = mutate(type) {
        it.copy(
            changesToken = token,
            tokenObtainedAtEpochMs = at.toEpochMilli(),
            tokenRecordClasses = classes.map { name -> name.name }.sorted().joinToString(","),
        )
    }

    /**
     * The durable import cursor, saved once per block. An interrupted import resumes at the block
     * boundary instead of re-reading everything, and the UI can show how much is done.
     */
    suspend fun saveImportProgress(
        type: HealthDataType,
        windowStart: Instant,
        windowEnd: Instant,
        completed: Int,
        total: Int,
        cursorStart: Instant?,
    ) = mutate(type) {
        it.copy(
            importCursorEpochMs = cursorStart?.toEpochMilli(),
            importWindowStartEpochMs = windowStart.toEpochMilli(),
            importWindowEndEpochMs = windowEnd.toEpochMilli(),
            importCompletedBlocks = completed,
            importTotalBlocks = total,
        )
    }

    /**
     * Re-opens a completed import when the readable window has grown (history permission granted, or a
     * longer range chosen). The changes token is kept, and `completed = 0` keeps the card in the
     * importing phase with its cached content instead of a loading state.
     */
    suspend fun reopenImportIfWindowWidened(
        type: HealthDataType,
        window: Duration,
    ) {
        val state = get(type)
        val start = state?.importWindowStartEpochMs
        val end = state?.importWindowEndEpochMs
        val covered = if (start != null && end != null) end - start else null
        if (state?.initialSyncCompletedAtEpochMs == null || covered == null || covered >= window.toMillis()) return
        mutate(type) {
            it.copy(
                initialSyncCompletedAtEpochMs = null,
                importCursorEpochMs = null,
                importWindowStartEpochMs = null,
                importWindowEndEpochMs = null,
                importTotalBlocks = ImportPlanner.totalBlocks(window),
                importCompletedBlocks = 0,
            )
        }
    }

    /**
     * Clears the initial-import cursor so a type that completed but has no token can restart its
     * import from the current window instead of reading nothing forever.
     */
    suspend fun resetImport(type: HealthDataType) =
        mutate(type) {
            it.copy(
                initialSyncCompletedAtEpochMs = null,
                importCursorEpochMs = null,
                importWindowStartEpochMs = null,
                importWindowEndEpochMs = null,
                importTotalBlocks = null,
                importCompletedBlocks = null,
            )
        }

    /** The durable dirty-day queue: written by the applier, drained by the syncer after each run. */
    suspend fun pendingDirtyDays(type: HealthDataType): List<java.time.LocalDate> =
        databaseAccess.read { it.dirtyDayDao().pending(type) }

    suspend fun clearDirtyDays(
        type: HealthDataType,
        days: List<java.time.LocalDate>,
    ) = databaseAccess.write { it.dirtyDayDao().remove(type, days) }

    suspend fun clear(type: HealthDataType) {
        databaseAccess.write { it.syncStateDao().delete(type) }
    }

    private suspend fun mutate(
        type: HealthDataType,
        block: (SyncStateEntity) -> SyncStateEntity,
    ) {
        databaseAccess.write { database ->
            database.withWriteTransaction {
                val existing = database.syncStateDao().get(type) ?: emptyState(type)
                database.syncStateDao().upsert(block(existing))
            }
        }
    }

    private fun emptyState(type: HealthDataType) =
        SyncStateEntity(
            dataType = type,
            changesToken = null,
            tokenObtainedAtEpochMs = null,
            lastSuccessAtEpochMs = null,
            initialSyncCompletedAtEpochMs = null,
            importCursorEpochMs = null,
            importWindowStartEpochMs = null,
            importWindowEndEpochMs = null,
            importTotalBlocks = null,
            importCompletedBlocks = null,
            tokenRecordClasses = null,
            lastError = null,
        )

    companion object {
        /** Stored code for a failure; the reader parses it back (P3-06 owns the inverse). */
        fun encode(failure: SyncFailure): String =
            when (failure) {
                SyncFailure.PermissionMissing -> "PermissionMissing"
                SyncFailure.Unavailable -> "Unavailable"
                SyncFailure.QuotaExceeded -> "QuotaExceeded"
                SyncFailure.Transient -> "Transient"
                SyncFailure.StorageError -> "StorageError"
                is SyncFailure.Unexpected -> "Unexpected:${failure.errorClass}"
            }
    }
}
