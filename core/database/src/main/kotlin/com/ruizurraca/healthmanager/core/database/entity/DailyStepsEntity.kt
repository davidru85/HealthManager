package com.ruizurraca.healthmanager.core.database.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "daily_steps")
data class DailyStepsEntity(
    @PrimaryKey @ColumnInfo(name = "local_date") val localDate: LocalDate,
    @ColumnInfo(name = "total") val total: Long,
    @ColumnInfo(name = "computed_at_epoch_ms") val computedAtEpochMs: Long,
)
