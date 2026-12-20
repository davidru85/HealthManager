package com.ruizurraca.healthmanager.core.database.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import java.time.LocalDate

/**
 * One local clock hour of steps (ADR-024).
 *
 * Keyed by (`local_date`, `hour`) because a hour is the unit the day detail draws and the backfill
 * recomputes: re-running a day replaces its hours instead of appending them.
 *
 * A hour with no Health Connect bucket has **no row**; a hour whose aggregate is really zero has `total = 0`.
 * The two must not collapse, or the chart would claim the user walked nothing when nothing was recorded.
 */
@Entity(
    tableName = "hourly_steps",
    primaryKeys = ["local_date", "hour"],
    indices = [Index("local_date")],
)
data class HourlyStepsEntity(
    @ColumnInfo(name = "local_date") val localDate: LocalDate,
    @ColumnInfo(name = "hour") val hour: Int,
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
    primaryKeys = ["local_date", "hour"],
    indices = [Index("local_date")],
)
data class HourlyCaloriesEntity(
    @ColumnInfo(name = "local_date") val localDate: LocalDate,
    @ColumnInfo(name = "hour") val hour: Int,
    @ColumnInfo(name = "total_kcal") val totalKcal: Double?,
    @ColumnInfo(name = "active_kcal") val activeKcal: Double?,
    @ColumnInfo(name = "computed_at_epoch_ms") val computedAtEpochMs: Long,
)
