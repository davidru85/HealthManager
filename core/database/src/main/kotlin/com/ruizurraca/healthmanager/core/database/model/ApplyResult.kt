package com.ruizurraca.healthmanager.core.database.model

import java.time.LocalDate

data class ApplyResult(
    val written: Int,
    val skippedStale: Int,
    val deleted: Int,
    val dirtyDays: Set<LocalDate>,
)
