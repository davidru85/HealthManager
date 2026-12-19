package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.withWriteTransaction
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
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

    /**
     * The local id spans a resync may need to reconcile, read **before** anything is deleted. Only the
     * ids whose epoch range overlaps the window are returned; a record that starts after the window
     * belongs to a later day and must not be touched even if the SDK did not return it.
     */
    suspend fun localSpans(
        type: HealthDataType,
        windowStart: java.time.Instant,
        windowEnd: java.time.Instant,
    ): Map<String, Pair<Long, Long>> =
        databaseAccess.read { db ->
            when (type) {
                HealthDataType.STEPS ->
                    db
                        .stepsDao()
                        .spans(windowStart.toEpochMilli(), windowEnd.toEpochMilli())
                        .associate { it.id to (it.start to it.end) }

                else -> emptyMap()
            }
        }

    /** The local dates a set of ids occupied, read before deleting them. */
    suspend fun daysOf(
        type: HealthDataType,
        ids: Set<String>,
    ): Set<java.time.LocalDate> =
        if (ids.isEmpty()) {
            emptySet()
        } else {
            databaseAccess
                .read { db ->
                    when (type) {
                        HealthDataType.STEPS -> db.stepsDao().datesOf(ids.toList())
                        else -> emptyList()
                    }
                }.toSet()
        }

    /** Deletes only the ids a reconciliation proved orphaned. */
    suspend fun deleteRecords(
        type: HealthDataType,
        ids: Set<String>,
    ) {
        if (ids.isEmpty()) return
        databaseAccess.write { db ->
            when (type) {
                HealthDataType.STEPS -> db.stepsDao().deleteByIds(ids.toList())
                else -> Unit
            }
        }
    }
}
