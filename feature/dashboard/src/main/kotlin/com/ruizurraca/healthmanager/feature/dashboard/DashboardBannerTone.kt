package com.ruizurraca.healthmanager.feature.dashboard

/**
 * DESIGN §5.3: the three banner tones. `warning` and `onWarning` are not Material roles, so the
 * mapping lives here as a pure value and the screen only turns it into colours.
 *
 * The one distinction this pins is that **stale data is a warning, not an error**: old data is not a
 * failure, and drawing it in the error colour says something broke.
 */
enum class BannerTone { ERROR, WARNING, INFO }

object DashboardBannerTone {
    fun of(kind: DashboardBannerKind): BannerTone =
        when (kind) {
            DashboardBannerKind.ERROR -> BannerTone.ERROR
            DashboardBannerKind.STALE -> BannerTone.WARNING
            DashboardBannerKind.DEGRADED -> BannerTone.INFO
        }
}
