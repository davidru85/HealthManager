package com.ruizurraca.healthmanager.feature.dashboard

import com.ruizurraca.healthmanager.core.domain.Freshness
import com.ruizurraca.healthmanager.core.model.HealthPermissionRequest

/** The six failure reasons the header can show; `Unexpected` never exposes its class or message. */
enum class DashboardBannerKind { ERROR, STALE }

enum class DashboardBannerMessage {
    PERMISSION_MISSING,
    UNAVAILABLE,
    QUOTA_EXCEEDED,
    TRANSIENT,
    STORAGE_ERROR,
    UNEXPECTED,
    STALE,
}

enum class BannerAction { RETRY, TURN_ON_BACKGROUND }

data class DashboardBanner(
    val kind: DashboardBannerKind,
    val message: DashboardBannerMessage,
    val action: BannerAction?,
)

sealed interface DashboardEvent {
    data class RequestPermissions(
        val request: HealthPermissionRequest,
    ) : DashboardEvent

    data class ShowError(
        val message: DashboardBannerMessage,
    ) : DashboardEvent
}

/**
 * The dashboard header's state. `initial` is `Never` and not a spinner: the design forbids an
 * all-screen skeleton, so the first frame says "not synced" and the cards own their own loading.
 */
data class DashboardUiState(
    val freshness: Freshness = Freshness.Never,
    val isRefreshing: Boolean = false,
    val banners: List<DashboardBanner> = emptyList(),
    /** P16-27: the degraded notice is a fixed line by the freshness line, never a banner. */
    val degradedMode: com.ruizurraca.healthmanager.core.domain.usecase.DegradedMode =
        com.ruizurraca.healthmanager.core.domain.usecase.DegradedMode.NONE,
) {
    companion object {
        val initial = DashboardUiState()
    }
}
