package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.ImportProgress
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant

/** Maps the stored per-type rows to the domain state, first matching rule wins. */
class TypeSyncStateReader(
    private val databaseAccess: DatabaseAccess,
) {
    fun observe(): Flow<Map<HealthDataType, TypeSyncState>> =
        databaseAccess.observe { it.syncStateDao().observeAll() }.map { rows ->
            rows.associate { it.dataType to it.toDomain() }
        }

    private fun SyncStateEntity.toDomain(): TypeSyncState {
        val phase =
            when {
                permissionMissing -> TypePhase.PERMISSION_MISSING
                // A failed **first** import used to read as NEVER_SYNCED, which is what makes the
                // steps card say "Loading…" forever instead of "could not sync".
                initialSyncCompletedAtEpochMs == null &&
                    importCompletedBlocks == null &&
                    consecutiveFailures > 0 -> TypePhase.FAILED
                initialSyncCompletedAtEpochMs == null && changesToken == null -> TypePhase.NEVER_SYNCED
                initialSyncCompletedAtEpochMs == null && importCompletedBlocks != null && importTotalBlocks != null ->
                    TypePhase.IMPORTING
                initialSyncCompletedAtEpochMs == null -> TypePhase.NEVER_SYNCED
                consecutiveFailures > 0 -> TypePhase.FAILED
                else -> TypePhase.UP_TO_DATE
            }
        return TypeSyncState(
            type = dataType,
            phase = phase,
            lastSuccessAt = lastSuccessAtEpochMs?.let(Instant::ofEpochMilli),
            lastError = parseFailure(lastError),
            importProgress = importProgress(phase),
        )
    }

    private fun SyncStateEntity.importProgress(phase: TypePhase): ImportProgress? =
        if (phase == TypePhase.IMPORTING) {
            importProgressOrNull()
        } else {
            null
        }

    private fun SyncStateEntity.importProgressOrNull(): ImportProgress? {
        val completed = importCompletedBlocks
        val total = importTotalBlocks
        return if (completed == null || total == null) null else ImportProgress(completed, total)
    }

    private fun parseFailure(code: String?): SyncFailure? =
        when {
            code == null -> null
            code.startsWith(UNEXPECTED_PREFIX) -> SyncFailure.Unexpected(code.removePrefix(UNEXPECTED_PREFIX))
            else -> KNOWN_FAILURES[code] ?: SyncFailure.Unexpected(INVALID_STORED_FAILURE)
        }

    private companion object {
        const val UNEXPECTED_PREFIX = "Unexpected:"
        const val INVALID_STORED_FAILURE = "InvalidStoredFailure"
        val KNOWN_FAILURES: Map<String, SyncFailure> =
            mapOf(
                "PermissionMissing" to SyncFailure.PermissionMissing,
                "Unavailable" to SyncFailure.Unavailable,
                "QuotaExceeded" to SyncFailure.QuotaExceeded,
                "Transient" to SyncFailure.Transient,
                "StorageError" to SyncFailure.StorageError,
            )
    }
}
