package com.ruizurraca.healthmanager.feature.settings

import com.ruizurraca.healthmanager.core.domain.usecase.SyncOverviewRow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.ImportProgress
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.TypePhase
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals

/**
 * The row's priority is the whole contract: permission → syncing → failed → age → never synced.
 * Each case is tested with the higher-priority conditions also true, so an order mistake fails.
 */
class SyncRowMapperTest {
    private val now = Instant.parse("2026-12-16T12:00:00Z")
    private val mapper = SyncRowMapper(Clock.fixed(now, ZoneOffset.UTC))

    private fun row(
        phase: TypePhase = TypePhase.UP_TO_DATE,
        lastSuccessAt: Instant? = now.minus(Duration.ofMinutes(10)),
        lastFailure: SyncFailure? = null,
        isRunning: Boolean = false,
    ) = SyncOverviewRow(
        type = HealthDataType.STEPS,
        phase = phase,
        lastSuccessAt = lastSuccessAt,
        lastFailure = lastFailure,
        isRunning = isRunning,
    )

    @Test
    fun `given permission missing then that wins over everything`() {
        val state =
            mapper.map(
                row(phase = TypePhase.PERMISSION_MISSING, isRunning = true, lastFailure = SyncFailure.QuotaExceeded),
            )

        assertEquals(SyncRowDetail.PermissionNeeded, state.detail)
    }

    @Test
    fun `given running then syncing wins over failure and age`() {
        val state =
            mapper.map(row(phase = TypePhase.FAILED, isRunning = true, lastFailure = SyncFailure.Transient))

        assertEquals(SyncRowDetail.Syncing, state.detail)
        assertEquals(true, state.isRunning)
    }

    @Test
    fun `given failed and not running then the failure is shown over the age`() {
        val state = mapper.map(row(phase = TypePhase.FAILED, lastFailure = SyncFailure.QuotaExceeded))

        assertEquals(SyncRowDetail.Failed(FailureCopy.QUOTA), state.detail)
    }

    @Test
    fun `given a success then its age is shown`() {
        val state = mapper.map(row(lastSuccessAt = now.minus(Duration.ofMinutes(10))))

        assertEquals(SyncRowDetail.LastSynced(AgeCopy.Minutes(10)), state.detail)
    }

    @Test
    fun `given never synced then the empty copy is shown`() {
        val state = mapper.map(row(phase = TypePhase.NEVER_SYNCED, lastSuccessAt = null))

        assertEquals(SyncRowDetail.NeverSynced, state.detail)
    }

    @Test
    fun `given every failure then each maps to its own copy`() {
        val cases =
            mapOf(
                SyncFailure.PermissionMissing to FailureCopy.PERMISSION,
                SyncFailure.Unavailable to FailureCopy.UNAVAILABLE,
                SyncFailure.QuotaExceeded to FailureCopy.QUOTA,
                SyncFailure.Transient to FailureCopy.TRANSIENT,
                SyncFailure.StorageError to FailureCopy.STORAGE,
                SyncFailure.Unexpected("boom") to FailureCopy.UNEXPECTED,
            )

        cases.forEach { (failure, expected) ->
            val state = mapper.map(row(phase = TypePhase.FAILED, lastFailure = failure))
            assertEquals(SyncRowDetail.Failed(expected), state.detail, "for $failure")
        }
    }

    @Test
    fun `given a future success then the age is just now, never negative`() {
        val state = mapper.map(row(lastSuccessAt = now.plus(Duration.ofMinutes(5))))

        assertEquals(SyncRowDetail.LastSynced(AgeCopy.JustNow), state.detail)
    }

    @Test
    fun `given ages either side of every boundary then the bucket is exact`() {
        fun ageOf(minutes: Long) = mapper.map(row(lastSuccessAt = now.minus(Duration.ofMinutes(minutes)))).detail

        // 0 min is "just now"; 1 min is minutes; 60 min is 1 h; 1440 min is 1 d.
        assertEquals(SyncRowDetail.LastSynced(AgeCopy.JustNow), ageOf(0))
        assertEquals(SyncRowDetail.LastSynced(AgeCopy.Minutes(1)), ageOf(1))
        assertEquals(SyncRowDetail.LastSynced(AgeCopy.Hours(1)), ageOf(60))
        assertEquals(SyncRowDetail.LastSynced(AgeCopy.Days(1)), ageOf(1_440))
    }

    @Test
    fun `given importing and pending then the row says syncing`() {
        val state =
            mapper.map(
                SyncOverviewRow(
                    type = HealthDataType.STEPS,
                    phase = TypePhase.IMPORTING,
                    lastSuccessAt = null,
                    lastFailure = null,
                    isRunning = true,
                ),
            )

        assertEquals(SyncRowDetail.Syncing, state.detail)
    }

    @Test
    fun `given an importing row with progress then the detail carries it`() {
        val state =
            mapper.map(
                SyncOverviewRow(
                    type = HealthDataType.STEPS,
                    phase = TypePhase.IMPORTING,
                    lastSuccessAt = null,
                    lastFailure = null,
                    isRunning = false,
                    importProgress = ImportProgress(completedBlocks = 2, totalBlocks = 5),
                ),
            )

        assertEquals(SyncRowDetail.Importing(completed = 2, total = 5), state.detail)
    }

    @Test
    fun `given an age of two hours then the detail carries the bucket, not a bare label`() {
        val at = now.minus(Duration.ofHours(2))
        val state =
            mapper.map(
                SyncOverviewRow(
                    type = HealthDataType.STEPS,
                    phase = TypePhase.UP_TO_DATE,
                    lastSuccessAt = at,
                    lastFailure = null,
                    isRunning = false,
                ),
            )

        assertEquals(SyncRowDetail.LastSynced(AgeCopy.Hours(2)), state.detail)
    }
}
