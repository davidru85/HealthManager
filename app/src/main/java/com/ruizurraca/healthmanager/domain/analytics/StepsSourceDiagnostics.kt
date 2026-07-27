package com.ruizurraca.healthmanager.domain.analytics

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/** Raw (un-deduplicated) step total contributed by a single writing app. */
data class PackageStepTotal(val packageName: String, val count: Long)

/**
 * Side-by-side comparison of what Health Connect reports for a day against what naively
 * summing this app's cached raw records produces, broken down by writing app.
 */
data class StepsSourceBreakdown(
    val date: LocalDate,
    /** Health Connect's own de-duplicated total — what Google Health shows. */
    val aggregatedTotal: Long,
    /** Naive sum over every cached raw record, regardless of source. */
    val rawTotal: Long,
    /** Per-writing-app raw totals, largest first. */
    val perPackage: List<PackageStepTotal>
) {
    val inflationRatio: Double =
        if (aggregatedTotal == 0L) 0.0 else rawTotal.toDouble() / aggregatedTotal

    /**
     * Two or more apps writing steps *and* a materially inflated raw total is the signature of
     * several apps recording the same physical activity. The 1.15 floor leaves room for
     * legitimate partial overlap (e.g. a watch covering a workout the phone missed).
     */
    val isLikelyDuplicated: Boolean = perPackage.size > 1 && inflationRatio >= DUPLICATE_RATIO_FLOOR

    private companion object {
        const val DUPLICATE_RATIO_FLOOR = 1.15
    }
}

/**
 * Builds [StepsSourceBreakdown]s. Pure and Android-free so the comparison logic is unit
 * testable; the caller supplies both sides.
 */
object StepsSourceDiagnostics {

    /**
     * [rawRecords] may span more than [date] — each record is clipped to the day exactly the
     * way the old display path clipped it, via [StepsAnalytics.hourlyBuckets], so the raw side
     * of the comparison reproduces the number the app used to show.
     */
    fun breakdown(
        date: LocalDate,
        rawRecords: List<HealthRecord.Steps>,
        aggregatedTotal: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): StepsSourceBreakdown {
        val perPackage = rawRecords
            .groupBy { it.packageName }
            .map { (packageName, records) ->
                PackageStepTotal(packageName, StepsAnalytics.hourlyBuckets(records, date, zone).sum())
            }
            .filter { it.count > 0 }
            .sortedByDescending { it.count }

        return StepsSourceBreakdown(
            date = date,
            aggregatedTotal = aggregatedTotal,
            rawTotal = perPackage.sumOf { it.count },
            perPackage = perPackage
        )
    }

    /** Single logcat-friendly line. */
    fun format(breakdown: StepsSourceBreakdown): String = buildString {
        append("steps ${breakdown.date}: ")
        append("hc=${breakdown.aggregatedTotal} raw=${breakdown.rawTotal} ")
        append("x${String.format(Locale.ROOT, "%.2f", breakdown.inflationRatio)} ")
        append("dup=${breakdown.isLikelyDuplicated}")
        breakdown.perPackage.forEach { append(" ${it.packageName}=${it.count}") }
    }
}
