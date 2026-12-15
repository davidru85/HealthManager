package com.ruizurraca.healthmanager.core.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncStateDao {
    @Query("SELECT * FROM sync_state WHERE data_type = :type")
    suspend fun get(type: HealthDataType): SyncStateEntity?

    @Query("SELECT * FROM sync_state")
    fun observeAll(): Flow<List<SyncStateEntity>>

    @Upsert
    suspend fun upsert(state: SyncStateEntity)

    @Query("UPDATE sync_state SET permission_missing = :missing WHERE data_type = :type")
    suspend fun setPermissionMissing(
        type: HealthDataType,
        missing: Boolean,
    )

    @Query("SELECT token_record_classes FROM sync_state WHERE data_type = :type")
    suspend fun tokenRecordClasses(type: HealthDataType): String?

    @Query("DELETE FROM sync_state WHERE data_type = :type")
    suspend fun delete(type: HealthDataType)

    @Query("DELETE FROM sync_state")
    suspend fun deleteAll()

    /** The newest success across every type: the throttle reads this, not a per-type value. */
    @Query("SELECT MAX(last_success_at_epoch_ms) FROM sync_state")
    suspend fun latestSuccessAtEpochMs(): Long?
}
