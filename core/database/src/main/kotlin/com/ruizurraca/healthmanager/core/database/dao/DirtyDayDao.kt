package com.ruizurraca.healthmanager.core.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.ruizurraca.healthmanager.core.database.entity.DirtyDayEntity
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate

@Dao
interface DirtyDayDao {
    @Upsert
    suspend fun enqueue(rows: List<DirtyDayEntity>)

    @Query("SELECT local_date FROM dirty_day WHERE data_type = :type ORDER BY local_date")
    suspend fun pending(type: HealthDataType): List<LocalDate>

    @Query("DELETE FROM dirty_day WHERE data_type = :type AND local_date IN (:dates)")
    suspend fun remove(
        type: HealthDataType,
        dates: List<LocalDate>,
    )

    @Query("DELETE FROM dirty_day WHERE data_type = :type")
    suspend fun clear(type: HealthDataType)
}
