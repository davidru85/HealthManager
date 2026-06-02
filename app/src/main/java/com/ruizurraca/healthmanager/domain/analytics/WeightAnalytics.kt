package com.ruizurraca.healthmanager.domain.analytics

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * A single point on the weight-evolution chart: the local day it represents and
 * the body weight (kg) for that day. When several measurements exist on the same
 * day they are averaged into one point so the curve has at most one value per day.
 */
data class WeightPoint(
    val date: LocalDate,
    val weightKg: Double
)

/**
 * The weight series rendered by the evolution chart, together with the summary
 * figures the screen shows around it. [points] are chronological (oldest first)
 * so the line can be drawn left-to-right. An empty series has no points and zeroed
 * bounds.
 */
data class WeightSeries(
    val points: List<WeightPoint>,
    val minKg: Double,
    val maxKg: Double
) {
    val isEmpty: Boolean get() = points.isEmpty()

    /** Weight at the start of the window (oldest point), or null when empty. */
    val firstKg: Double? get() = points.firstOrNull()?.weightKg

    /** Most recent weight in the window (newest point), or null when empty. */
    val latestKg: Double? get() = points.lastOrNull()?.weightKg

    /** Net change across the window (latest − first), or null when empty. */
    val changeKg: Double?
        get() {
            val first = firstKg ?: return null
            val latest = latestKg ?: return null
            return latest - first
        }

    companion object {
        val EMPTY = WeightSeries(emptyList(), 0.0, 0.0)
    }
}

/**
 * Pure, side-effect-free transformations for the weight evolution chart. Kept in
 * the domain layer so they can be unit tested without Android/Compose dependencies.
 */
object WeightAnalytics {

    /**
     * Builds the chronological weight series for the [windowDays] ending at [now]
     * (defaults to the last 365 days). Records outside the window — older than the
     * cutoff or in the future relative to [now] — are ignored. Measurements sharing
     * a local calendar day are averaged into a single [WeightPoint].
     */
    fun lastYearSeries(
        records: List<HealthRecord.Weight>,
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault(),
        windowDays: Long = DEFAULT_WINDOW_DAYS
    ): WeightSeries {
        val cutoff = now.minus(windowDays, ChronoUnit.DAYS)

        val inWindow = records.filter { !it.time.isBefore(cutoff) && !it.time.isAfter(now) }
        if (inWindow.isEmpty()) return WeightSeries.EMPTY

        val points = inWindow
            .groupBy { it.time.atZone(zone).toLocalDate() }
            .map { (date, recs) -> WeightPoint(date, recs.map { it.weightKg }.average()) }
            .sortedBy { it.date }

        val weights = points.map { it.weightKg }
        return WeightSeries(
            points = points,
            minKg = weights.min(),
            maxKg = weights.max()
        )
    }

    private const val DEFAULT_WINDOW_DAYS = 365L
}
