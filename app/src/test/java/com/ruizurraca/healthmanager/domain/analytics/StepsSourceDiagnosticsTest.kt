package com.ruizurraca.healthmanager.domain.analytics

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class StepsSourceDiagnosticsTest {

    private val zone = ZoneId.of("UTC")
    private val date = LocalDate.of(2026, 5, 10)

    private fun steps(id: String, packageName: String, start: String, end: String, count: Long) =
        HealthRecord.Steps(
            id = id,
            lastModifiedTime = Instant.parse(start),
            packageName = packageName,
            startTime = Instant.parse(start),
            endTime = Instant.parse(end),
            count = count
        )

    @Test
    fun twoAppsRecordingTheSameWalkShowAsDuplicated() {
        val records = listOf(
            steps("a", "com.google.android.apps.fitness", "2026-05-10T08:00:00Z", "2026-05-10T09:00:00Z", 5000),
            steps("b", "com.sec.android.app.shealth", "2026-05-10T08:00:00Z", "2026-05-10T09:00:00Z", 5000)
        )

        val breakdown = StepsSourceDiagnostics.breakdown(date, records, aggregatedTotal = 5000, zone = zone)

        assertEquals(10_000L, breakdown.rawTotal)
        assertEquals(2.0, breakdown.inflationRatio, 0.001)
        assertTrue(breakdown.isLikelyDuplicated)
        assertEquals(2, breakdown.perPackage.size)
    }

    @Test
    fun singleSourceIsNotFlagged() {
        val records = listOf(
            steps("a", "com.google.android.apps.fitness", "2026-05-10T08:00:00Z", "2026-05-10T09:00:00Z", 5000)
        )

        val breakdown = StepsSourceDiagnostics.breakdown(date, records, aggregatedTotal = 5000, zone = zone)

        assertEquals(5000L, breakdown.rawTotal)
        assertEquals(1.0, breakdown.inflationRatio, 0.001)
        assertFalse(breakdown.isLikelyDuplicated)
    }

    @Test
    fun twoAppsCoveringDifferentPartsOfTheDayAreNotFlagged() {
        // A watch covering a workout the phone missed is legitimate, not duplication.
        val records = listOf(
            steps("a", "phone", "2026-05-10T08:00:00Z", "2026-05-10T09:00:00Z", 5000),
            steps("b", "watch", "2026-05-10T18:00:00Z", "2026-05-10T19:00:00Z", 400)
        )

        val breakdown = StepsSourceDiagnostics.breakdown(date, records, aggregatedTotal = 5400, zone = zone)

        assertEquals(5400L, breakdown.rawTotal)
        assertFalse(breakdown.isLikelyDuplicated)
    }

    @Test
    fun zeroAggregatedTotalDoesNotDivideByZero() {
        val breakdown = StepsSourceDiagnostics.breakdown(date, emptyList(), aggregatedTotal = 0, zone = zone)

        assertEquals(0.0, breakdown.inflationRatio, 0.001)
        assertEquals(0L, breakdown.rawTotal)
        assertFalse(breakdown.isLikelyDuplicated)
    }

    @Test
    fun recordsFromOtherDaysAreClippedOut() {
        val records = listOf(
            steps("a", "phone", "2026-05-10T08:00:00Z", "2026-05-10T09:00:00Z", 5000),
            steps("b", "phone", "2026-05-11T08:00:00Z", "2026-05-11T09:00:00Z", 9999)
        )

        val breakdown = StepsSourceDiagnostics.breakdown(date, records, aggregatedTotal = 5000, zone = zone)

        assertEquals(5000L, breakdown.rawTotal)
    }

    @Test
    fun perPackageIsSortedDescendingAndDropsEmptySources() {
        val records = listOf(
            steps("a", "small", "2026-05-10T08:00:00Z", "2026-05-10T09:00:00Z", 100),
            steps("b", "big", "2026-05-10T08:00:00Z", "2026-05-10T09:00:00Z", 900),
            steps("c", "otherDay", "2026-05-12T08:00:00Z", "2026-05-12T09:00:00Z", 700)
        )

        val breakdown = StepsSourceDiagnostics.breakdown(date, records, aggregatedTotal = 900, zone = zone)

        assertEquals(listOf("big", "small"), breakdown.perPackage.map { it.packageName })
    }

    @Test
    fun formatIsLocaleIndependentAndListsEverySource() {
        val records = listOf(
            steps("a", "pkg.one", "2026-05-10T08:00:00Z", "2026-05-10T09:00:00Z", 5000),
            steps("b", "pkg.two", "2026-05-10T08:00:00Z", "2026-05-10T09:00:00Z", 5000)
        )
        val breakdown = StepsSourceDiagnostics.breakdown(date, records, aggregatedTotal = 5000, zone = zone)

        val line = StepsSourceDiagnostics.format(breakdown)

        assertEquals(
            "steps 2026-05-10: hc=5000 raw=10000 x2.00 dup=true pkg.one=5000 pkg.two=5000",
            line
        )
    }
}
