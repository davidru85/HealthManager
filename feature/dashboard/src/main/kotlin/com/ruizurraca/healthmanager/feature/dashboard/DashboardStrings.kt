package com.ruizurraca.healthmanager.feature.dashboard

/**
 * The resource key for each banner message. Kept as one exhaustive mapping so a new message cannot
 * be added without deciding its copy, and the screen never builds a sentence in code.
 */
internal fun DashboardBannerMessage.stringRes(): Int =
    when (this) {
        DashboardBannerMessage.PERMISSION_MISSING -> R.string.sync_error_permission_missing
        DashboardBannerMessage.UNAVAILABLE -> R.string.sync_error_unavailable
        DashboardBannerMessage.QUOTA_EXCEEDED -> R.string.sync_error_quota
        DashboardBannerMessage.TRANSIENT -> R.string.sync_error_transient
        DashboardBannerMessage.STORAGE_ERROR -> R.string.sync_error_storage
        DashboardBannerMessage.UNEXPECTED -> R.string.sync_error_unexpected
        DashboardBannerMessage.STALE -> R.string.stale_banner
        DashboardBannerMessage.DEGRADED -> R.string.degraded_banner
    }

internal fun BannerAction.stringRes(): Int =
    when (this) {
        BannerAction.RETRY -> R.string.banner_action_retry
        BannerAction.TURN_ON_BACKGROUND -> R.string.banner_action_turn_on_background
    }
