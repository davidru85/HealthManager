package com.ruizurraca.healthmanager.domain.model

import java.time.LocalDate

/**
 * Totals produced by Health Connect's own aggregation API.
 *
 * These differ from a manual sum over [HealthRecord]s: Health Connect de-duplicates
 * overlapping records across data origins using its app-priority rules, so when several apps
 * (Google Health, Samsung Health, the phone's own sensor…) each record the same walk, only one
 * of them contributes. Summing the raw records instead inflates the total, often by ~2x.
 *
 * These are therefore the source of truth for every displayed total; raw records remain for
 * detail lists and diagnostics.
 */
data class DailyStepTotal(val date: LocalDate, val count: Long)

/** One local hour ([hour] in 0..23) of [date]. */
data class HourlyStepTotal(val date: LocalDate, val hour: Int, val count: Long)

/**
 * Daily calorie totals. [basalKcal] comes from `BASAL_CALORIES_TOTAL`, which integrates the
 * basal metabolic *rate* over the day — summing raw `BasalMetabolicRateRecord` samples instead
 * multiplies the true figure by the number of samples recorded.
 */
data class DailyCalorieTotal(val date: LocalDate, val activeKcal: Double, val basalKcal: Double)
