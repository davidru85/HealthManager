package com.ruizurraca.healthmanager.core.database.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate

@Entity(tableName = "dirty_day", primaryKeys = ["data_type", "local_date"])
data class DirtyDayEntity(
    @ColumnInfo(name = "data_type") val dataType: HealthDataType,
    @ColumnInfo(name = "local_date") val localDate: LocalDate,
    @ColumnInfo(name = "enqueued_at_epoch_ms") val enqueuedAtEpochMs: Long,
)
