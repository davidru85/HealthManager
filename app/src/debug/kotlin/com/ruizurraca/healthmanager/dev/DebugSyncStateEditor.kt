package com.ruizurraca.healthmanager.dev

import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Debug-only writer for *timestamps*, never for health values. It exists so P6/P8/P10 manual tests
 * can age a type without waiting: it copies the stored row and only changes the success timestamp.
 */
@Singleton
class DebugSyncStateEditor
    @Inject
    constructor(
        private val databaseAccess: DatabaseAccess,
    ) {
        suspend fun setLastSuccessDaysAgo(
            type: HealthDataType,
            days: Long,
            now: Instant,
        ) {
            val at = now.minusSeconds(days * SECONDS_PER_DAY).toEpochMilli()
            databaseAccess.write { database ->
                val current =
                    database.syncStateDao().get(type)
                        ?: SyncStateEntity(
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
                            permissionMissing = false,
                            tokenRecordClasses = null,
                            lastError = null,
                            consecutiveFailures = 0,
                        )
                database.syncStateDao().upsert(current.copy(lastSuccessAtEpochMs = at))
            }
        }

        private companion object {
            const val SECONDS_PER_DAY = 86_400L
        }
    }
