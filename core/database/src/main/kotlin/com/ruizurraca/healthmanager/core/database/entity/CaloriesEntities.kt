package com.ruizurraca.healthmanager.core.database.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "calories_record",
    indices = [Index("local_date_start"), Index("local_date_end")],
)
data class CaloriesRecordEntity(
    @PrimaryKey @ColumnInfo(name = "hc_id") val hcId: String,
    @ColumnInfo(name = "start_epoch_ms") val startEpochMs: Long,
    @ColumnInfo(name = "start_offset_s") val startOffsetSeconds: Int?,
    @ColumnInfo(name = "end_epoch_ms") val endEpochMs: Long,
    @ColumnInfo(name = "end_offset_s") val endOffsetSeconds: Int?,
    @ColumnInfo(name = "kcal") val kcal: Double,
    @ColumnInfo(name = "kind") val kind: String,
    @ColumnInfo(name = "origin_package") val originPackage: String,
    @ColumnInfo(name = "last_modified_epoch_ms") val lastModifiedEpochMs: Long,
    @ColumnInfo(name = "local_date_start") val localDateStart: LocalDate,
    @ColumnInfo(name = "local_date_end") val localDateEnd: LocalDate,
)

@Entity(tableName = "daily_calories")
data class DailyCaloriesEntity(
    @PrimaryKey @ColumnInfo(name = "local_date") val localDate: LocalDate,
    @ColumnInfo(name = "total_kcal") val totalKcal: Double?,
    @ColumnInfo(name = "active_kcal") val activeKcal: Double?,
    @ColumnInfo(name = "computed_at_epoch_ms") val computedAtEpochMs: Long,
)
