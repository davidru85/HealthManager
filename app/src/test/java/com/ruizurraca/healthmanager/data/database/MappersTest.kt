package com.ruizurraca.healthmanager.data.database

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.model.SyncMetadata
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class MappersTest {

    private val t = Instant.parse("2026-05-15T10:00:00Z")

    @Test
    fun stepsRoundTrip() {
        val domain = HealthRecord.Steps("id", t, "pkg", t, t.plusSeconds(60), 1234)
        assertEquals(domain, domain.toEntity().toDomain())
    }

    @Test
    fun weightRoundTrip() {
        val domain = HealthRecord.Weight("id", t, "pkg", t, 75.4)
        assertEquals(domain, domain.toEntity().toDomain())
    }

    @Test
    fun sleepRoundTrip() {
        val domain = HealthRecord.Sleep("id", t, "pkg", t, t.plusSeconds(3600), 420)
        assertEquals(domain, domain.toEntity().toDomain())
    }

    @Test
    fun heartRateRoundTripIncludingSamples() {
        val domain = HealthRecord.HeartRate(
            "id", t, "pkg", t, t.plusSeconds(60), 50, 120, 70,
            listOf(HealthRecord.HeartRateSample(t, 72))
        )
        assertEquals(domain, domain.toEntity().toDomain())
    }

    @Test
    fun caloriesRoundTripPreservesEnumType() {
        val active = HealthRecord.Calories("id", t, "pkg", t, t, 300.0, HealthRecord.Calories.CalorieType.ACTIVE)
        val basal = HealthRecord.Calories("id2", t, "pkg", t, t, 1500.0, HealthRecord.Calories.CalorieType.BASAL)
        assertEquals(active, active.toEntity().toDomain())
        assertEquals(basal, basal.toEntity().toDomain())
    }

    @Test
    fun exerciseRoundTripWithNullableFields() {
        val withNulls = HealthRecord.ExerciseActivity("id", t, "pkg", t, t.plusSeconds(60), "Running", null, null)
        val withValues = HealthRecord.ExerciseActivity("id2", t, "pkg", t, t.plusSeconds(60), "Biking", "Title", "Notes")
        assertEquals(withNulls, withNulls.toEntity().toDomain())
        assertEquals(withValues, withValues.toEntity().toDomain())
    }

    @Test
    fun syncMetadataRoundTripPreservesStatusAndNullables() {
        val metadata = SyncMetadata(
            category = "steps",
            lastFullSyncStatus = SyncMetadata.SyncStatus.COMPLETED,
            fullSyncStartBoundary = t,
            fullSyncEndBoundary = t.plusSeconds(60),
            lastImportedTimeWindow = null,
            changesToken = "token",
            lastIncrementalSyncTime = t,
            lastSyncFailureTime = null,
            lastSyncFailureReason = null
        )
        assertEquals(metadata, metadata.toEntity().toDomain())
    }
}
