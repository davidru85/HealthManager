package com.ruizurraca.healthmanager.core.model

import java.time.Instant
import java.time.LocalDate

/** Total is the primary figure, active is secondary; a day without data has no row (ADR-014). */
data class DailyCalories(
    val date: LocalDate,
    val totalKcal: Double?,
    val activeKcal: Double?,
    val computedAt: Instant,
) {
    init {
        require(totalKcal != null || activeKcal != null) {
            "a DailyCalories row needs at least one of totalKcal and activeKcal"
        }
        require((totalKcal ?: 0.0) >= 0.0) { "totalKcal must not be negative" }
        require((activeKcal ?: 0.0) >= 0.0) { "activeKcal must not be negative" }
    }
}
