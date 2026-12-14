package com.ruizurraca.healthmanager.core.model

import java.time.Instant
import java.time.LocalDate

/** A local day's steps total as Health Connect aggregated it; a day without data has no row. */
data class DailySteps(
    val date: LocalDate,
    val total: Long,
    val computedAt: Instant,
) {
    init {
        require(total >= 0) { "total must not be negative, was $total" }
    }
}
