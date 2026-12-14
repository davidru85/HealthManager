package com.ruizurraca.healthmanager.core.database.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "heart_rate_series",
    indices = [Index("local_date_start"), Index("local_date_end")],
)
data class HeartRateSeriesEntity(
    @PrimaryKey @ColumnInfo(name = "hc_id") val hcId: String,
    @ColumnInfo(name = "start_epoch_ms") val startEpochMs: Long,
    @ColumnInfo(name = "start_offset_s") val startOffsetSeconds: Int?,
    @ColumnInfo(name = "end_epoch_ms") val endEpochMs: Long,
    @ColumnInfo(name = "end_offset_s") val endOffsetSeconds: Int?,
    @ColumnInfo(name = "origin_package") val originPackage: String,
    @ColumnInfo(name = "last_modified_epoch_ms") val lastModifiedEpochMs: Long,
    @ColumnInfo(name = "local_date_start") val localDateStart: LocalDate,
    @ColumnInfo(name = "local_date_end") val localDateEnd: LocalDate,
)

@Entity(
    tableName = "heart_rate_sample",
    primaryKeys = ["series_hc_id", "time_epoch_ms"],
    indices = [Index("time_epoch_ms"), Index("local_date")],
    foreignKeys = [
        ForeignKey(
            entity = HeartRateSeriesEntity::class,
            parentColumns = ["hc_id"],
            childColumns = ["series_hc_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class HeartRateSampleEntity(
    @ColumnInfo(name = "series_hc_id") val seriesHcId: String,
    @ColumnInfo(name = "time_epoch_ms") val timeEpochMs: Long,
    @ColumnInfo(name = "local_date") val localDate: LocalDate,
    @ColumnInfo(name = "bpm") val bpm: Int,
    @ColumnInfo(name = "is_duplicate") val isDuplicate: Boolean = false,
)

@Entity(
    tableName = "heart_rate_bucket",
    primaryKeys = ["origin_package", "bucket_start_epoch_ms"],
    indices = [Index("local_date")],
)
data class HeartRateBucketEntity(
    @ColumnInfo(name = "origin_package") val originPackage: String,
    @ColumnInfo(name = "bucket_start_epoch_ms") val bucketStartEpochMs: Long,
    @ColumnInfo(name = "local_date") val localDate: LocalDate,
    @ColumnInfo(name = "min_bpm") val minBpm: Int,
    @ColumnInfo(name = "bpm_sum") val bpmSum: Long,
    @ColumnInfo(name = "avg_bpm") val avgBpm: Int,
    @ColumnInfo(name = "max_bpm") val maxBpm: Int,
    @ColumnInfo(name = "samples_count") val samplesCount: Int,
)

@Entity(tableName = "daily_heart_rate")
data class DailyHeartRateEntity(
    @PrimaryKey @ColumnInfo(name = "local_date") val localDate: LocalDate,
    @ColumnInfo(name = "min_bpm") val minBpm: Int?,
    @ColumnInfo(name = "avg_bpm") val avgBpm: Int?,
    @ColumnInfo(name = "max_bpm") val maxBpm: Int?,
    @ColumnInfo(name = "resting_bpm") val restingBpm: Int?,
    @ColumnInfo(name = "samples_count") val samplesCount: Int,
    @ColumnInfo(name = "computed_at_epoch_ms") val computedAtEpochMs: Long,
)

@Entity(tableName = "resting_heart_rate_record", indices = [Index("local_date")])
data class RestingHeartRateEntity(
    @PrimaryKey @ColumnInfo(name = "hc_id") val hcId: String,
    @ColumnInfo(name = "time_epoch_ms") val timeEpochMs: Long,
    @ColumnInfo(name = "zone_offset_s") val zoneOffsetSeconds: Int?,
    @ColumnInfo(name = "bpm") val bpm: Int,
    @ColumnInfo(name = "origin_package") val originPackage: String,
    @ColumnInfo(name = "last_modified_epoch_ms") val lastModifiedEpochMs: Long,
    @ColumnInfo(name = "local_date") val localDate: LocalDate,
)
