package com.ruizurraca.healthmanager.core.database.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "weight_record", indices = [Index("local_date")])
data class WeightRecordEntity(
    @PrimaryKey @ColumnInfo(name = "hc_id") val hcId: String,
    @ColumnInfo(name = "time_epoch_ms") val timeEpochMs: Long,
    @ColumnInfo(name = "zone_offset_s") val zoneOffsetSeconds: Int?,
    @ColumnInfo(name = "weight_kg") val weightKg: Double,
    @ColumnInfo(name = "origin_package") val originPackage: String,
    @ColumnInfo(name = "last_modified_epoch_ms") val lastModifiedEpochMs: Long,
    @ColumnInfo(name = "local_date") val localDate: LocalDate,
    @ColumnInfo(name = "duplicate_of") val duplicateOf: String?,
)

@Entity(
    tableName = "source_priority",
    primaryKeys = ["data_type", "origin_package"],
    indices = [Index("data_type", "rank")],
)
data class SourcePriorityEntity(
    @ColumnInfo(name = "data_type") val dataType: String,
    @ColumnInfo(name = "origin_package") val originPackage: String,
    @ColumnInfo(name = "rank") val rank: Int,
)
