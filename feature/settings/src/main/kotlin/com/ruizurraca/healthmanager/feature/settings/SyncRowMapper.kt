package com.ruizurraca.healthmanager.feature.settings

import com.ruizurraca.healthmanager.core.domain.AgeBucket
import com.ruizurraca.healthmanager.core.domain.toAgeBucket
import com.ruizurraca.healthmanager.core.domain.usecase.SyncOverviewRow
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.TypePhase
import java.time.Clock
import java.time.Duration

/**
 * Turns one row into the single line it should show, in the order the design fixes:
 * permission → syncing → failed → age → not synced. First match wins, so a row never claims two
 * states at once.
 *
 * The age comes from the injected clock; nothing here reads a default zone or the system time.
 */
class SyncRowMapper(
    private val clock: Clock,
) {
    fun map(row: SyncOverviewRow): SyncRowUiState =
        SyncRowUiState(
            type = row.type,
            phase = row.phase,
            detail = detail(row),
            isRunning = row.isRunning,
        )

    private fun detail(row: SyncOverviewRow): SyncRowDetail =
        when {
            // Permission outranks everything: nothing can run without it, running included.
            row.phase == TypePhase.PERMISSION_MISSING -> SyncRowDetail.PermissionNeeded
            // An import says how far it is: the bar is the only thing that makes a long first sync
            // look like progress rather than a hang.
            row.phase == TypePhase.IMPORTING && row.importProgress != null ->
                row.importProgress?.let { progress ->
                    SyncRowDetail.Importing(
                        completed = progress.completedBlocks,
                        total = progress.totalBlocks,
                    )
                } ?: SyncRowDetail.Syncing
            row.isRunning -> runningDetail()
            row.phase == TypePhase.FAILED -> SyncRowDetail.Failed(failureCopy(row.lastFailure))
            // `lastSuccessAt` is a property of another module, so it is read once into a local: a
            // second read cannot be smart-cast and would need `!!`, a crash waiting for a refactor.
            else -> row.lastSuccessAt?.let { SyncRowDetail.LastSynced(ageCopy(it)) } ?: SyncRowDetail.NeverSynced
        }

    /** While a type runs, the row says so; its stored phase is not reinterpreted here. */
    private fun runningDetail(): SyncRowDetail = SyncRowDetail.Syncing

    private fun ageCopy(lastSuccessAt: java.time.Instant): AgeCopy {
        val age = Duration.between(lastSuccessAt, clock.instant())
        return when (val bucket = (if (age.isNegative) Duration.ZERO else age).toAgeBucket()) {
            AgeBucket.JustNow -> AgeCopy.JustNow
            is AgeBucket.Minutes -> AgeCopy.Minutes(bucket.n)
            is AgeBucket.Hours -> AgeCopy.Hours(bucket.n)
            is AgeBucket.Days -> AgeCopy.Days(bucket.n)
        }
    }

    /** Exhaustive on purpose: a new `SyncFailure` becomes a compile error, not a blank row. */
    private fun failureCopy(failure: SyncFailure?): FailureCopy =
        when (failure) {
            is SyncFailure.PermissionMissing -> FailureCopy.PERMISSION
            is SyncFailure.Unavailable -> FailureCopy.UNAVAILABLE
            is SyncFailure.QuotaExceeded -> FailureCopy.QUOTA
            is SyncFailure.Transient -> FailureCopy.TRANSIENT
            is SyncFailure.StorageError -> FailureCopy.STORAGE
            is SyncFailure.Unexpected, null -> FailureCopy.UNEXPECTED
        }
}
