package com.ruizurraca.healthmanager.core.database.model

import androidx.room3.ColumnInfo
import java.time.LocalDate

data class RecordVersion(
    @ColumnInfo("hc_id") val hcId: String,
    @ColumnInfo("last_modified_epoch_ms") val lastModifiedEpochMs: Long,
    @ColumnInfo("local_date_start") val localDateStart: LocalDate,
    @ColumnInfo("local_date_end") val localDateEnd: LocalDate,
)
