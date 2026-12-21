package com.ruizurraca.healthmanager.core.database.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import java.time.LocalDate

/**
 * One steps bucket (ADR-024, amended 2026-12-20 by P11-08).
 *
 * The key is the bucket's **real start instant**, not the wall-clock hour: on a DST fall-back day two
 * buckets share local hour 2, and on a westbound trip two local hours repeat. Keyed by hour they would
 * collide and one value would be silently lost, so `bucket_start_epoch_ms` is the identity and the
 * local date, hour and offset are derived at write time for presentation.
 *
 * A bucket with no Health Connect data has **no row**; a bucket whose aggregate is really zero has
 * `total = 0`. The two must not collapse, or the chart would claim the user walked nothing.
 */
@Entity(
    tableName = "hourly_steps",
    primaryKeys = ["bucket_start_epoch_ms"],
    indices = [Index("local_date")],
)
data class HourlyStepsEntity(
    @ColumnInfo(name = "bucket_start_epoch_ms") val bucketStartEpochMs: Long,
    @ColumnInfo(name = "local_date") val localDate: LocalDate,
    @ColumnInfo(name = "hour") val hour: Int,
    @ColumnInfo(name = "utc_offset_seconds") val utcOffsetSeconds: Int,
    @ColumnInfo(name = "total") val total: Long,
    @ColumnInfo(name = "computed_at_epoch_ms") val computedAtEpochMs: Long,
)

/**
 * One local clock hour of calories (ADR-024).
 *
 * Both figures are nullable and at least one is expected non-null: total calories and active calories come
 * from the same aggregate but need different permissions, so one can exist while the other does not. A null
 * means "not recorded or not permitted", never zero.
 */
@Entity(
    tableName = "hourly_calories",
    primaryKeys = ["bucket_start_epoch_ms"],
    indices = [Index("local_date")],
)
data class HourlyCaloriesEntity(
    @ColumnInfo(name = "bucket_start_epoch_ms") val bucketStartEpochMs: Long,
    @ColumnInfo(name = "local_date") val localDate: LocalDate,
    @ColumnInfo(name = "hour") val hour: Int,
    @ColumnInfo(name = "utc_offset_seconds") val utcOffsetSeconds: Int,
    @ColumnInfo(name = "total_kcal") val totalKcal: Double?,
    @ColumnInfo(name = "active_kcal") val activeKcal: Double?,
    @ColumnInfo(name = "computed_at_epoch_ms") val computedAtEpochMs: Long,
)
