package com.ruizurraca.healthmanager.core.database.dao

/** One record's epoch span, the only shape orphan reconciliation needs. */
data class StepsSpanRow(
    val id: String,
    @androidx.room3.ColumnInfo(name = "start_epoch_ms") val start: Long,
    @androidx.room3.ColumnInfo(name = "end_epoch_ms") val end: Long,
)
