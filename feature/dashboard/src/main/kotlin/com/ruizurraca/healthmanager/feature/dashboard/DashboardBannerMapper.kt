package com.ruizurraca.healthmanager.feature.dashboard

import com.ruizurraca.healthmanager.core.domain.Freshness
import com.ruizurraca.healthmanager.core.domain.usecase.DegradedMode
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncStatus

/**
 * Turns the three inputs into at most two banners, in priority order: the error first, then the stale
 * warning, then the degraded notice. The cap is deliberate — a screen with four banners is a screen
 * nobody reads, and the design allows two.
 */
object DashboardBannerMapper {
    private const val MAX_BANNERS = 2

    fun errorMessage(failure: SyncFailure): DashboardBannerMessage =
        when (failure) {
            is SyncFailure.PermissionMissing -> DashboardBannerMessage.PERMISSION_MISSING
            is SyncFailure.Unavailable -> DashboardBannerMessage.UNAVAILABLE
            is SyncFailure.QuotaExceeded -> DashboardBannerMessage.QUOTA_EXCEEDED
            is SyncFailure.Transient -> DashboardBannerMessage.TRANSIENT
            is SyncFailure.StorageError -> DashboardBannerMessage.STORAGE_ERROR
            is SyncFailure.Unexpected -> DashboardBannerMessage.UNEXPECTED
        }

    fun map(
        syncStatus: SyncStatus,
        degradedMode: DegradedMode,
        freshness: Freshness,
    ): List<DashboardBanner> {
        val banners = mutableListOf<DashboardBanner>()
        (syncStatus as? SyncStatus.Failed)?.let { failed ->
            banners +=
                DashboardBanner(
                    kind = DashboardBannerKind.ERROR,
                    message = errorMessage(failed.reason),
                    // A permission problem is not fixed by retrying; it needs the system dialog.
                    action = if (failed.reason is SyncFailure.PermissionMissing) null else BannerAction.RETRY,
                )
        }
        // A failed sync never replaces a fresh or stale line with an error line; the banner reports
        // the failure and freshness keeps telling the truth about the data on screen.
        if (freshness is Freshness.Stale) {
            banners += DashboardBanner(DashboardBannerKind.STALE, DashboardBannerMessage.STALE, BannerAction.RETRY)
        }
        if (degradedMode != DegradedMode.NONE) {
            banners +=
                DashboardBanner(
                    kind = DashboardBannerKind.DEGRADED,
                    message = DashboardBannerMessage.DEGRADED,
                    action =
                        BannerAction.TURN_ON_BACKGROUND.takeIf {
                            degradedMode == DegradedMode.BACKGROUND_PERMISSION_MISSING
                        },
                )
        }
        return banners.take(MAX_BANNERS)
    }
}
