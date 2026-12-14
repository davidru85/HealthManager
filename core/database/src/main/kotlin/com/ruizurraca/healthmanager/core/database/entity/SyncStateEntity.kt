package com.ruizurraca.healthmanager.core.database.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.ruizurraca.healthmanager.core.model.HealthDataType

@Entity(tableName = "sync_state")
data class SyncStateEntity(
    @PrimaryKey @ColumnInfo(name = "data_type") val dataType: HealthDataType,
    @ColumnInfo(name = "changes_token") val changesToken: String?,
    @ColumnInfo(name = "token_obtained_at_epoch_ms") val tokenObtainedAtEpochMs: Long?,
    @ColumnInfo(name = "last_success_at_epoch_ms") val lastSuccessAtEpochMs: Long?,
    @ColumnInfo(name = "initial_sync_completed_at_epoch_ms") val initialSyncCompletedAtEpochMs: Long?,
    @ColumnInfo(name = "import_cursor_epoch_ms") val importCursorEpochMs: Long?,
    @ColumnInfo(name = "import_window_start_epoch_ms") val importWindowStartEpochMs: Long?,
    @ColumnInfo(name = "import_window_end_epoch_ms") val importWindowEndEpochMs: Long?,
    @ColumnInfo(name = "import_total_blocks") val importTotalBlocks: Int?,
    @ColumnInfo(name = "import_completed_blocks") val importCompletedBlocks: Int?,
    @ColumnInfo(name = "permission_missing") val permissionMissing: Boolean = false,
    @ColumnInfo(name = "token_record_classes") val tokenRecordClasses: String?,
    @ColumnInfo(name = "last_error") val lastError: String?,
    @ColumnInfo(name = "consecutive_failures") val consecutiveFailures: Int = 0,
)
