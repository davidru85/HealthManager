package com.ruizurraca.healthmanager.feature.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmExtendedColors
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.LocalHmExtendedColors
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

/** The tone and background of one banner, resolved once so the screen never branches on the kind. */
private data class BannerPalette(
    val foreground: androidx.compose.ui.graphics.Color,
    val border: androidx.compose.ui.graphics.Color,
    val background: androidx.compose.ui.graphics.Color,
    val icon: Int,
)

/**
 * DESIGN §5.3: a banner is a card with a leading icon, the message and an optional text button. The
 * icon is what carries the kind for a colour-blind reader, so each kind has its own and the colour is
 * never the only difference.
 */
@Composable
internal fun DashboardBannerRow(
    banner: DashboardBanner,
    onAction: () -> Unit,
) {
    val colors = bannerPalette(DashboardBannerTone.of(banner.kind), LocalHmExtendedColors.current)
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = HmSpacing.screenMargin, vertical = HmSpacing.grid)
                .heightIn(min = HmShape.minTouchTarget)
                .testTag("dashboard.banner.${banner.kind.name.lowercase()}"),
        shape = MaterialTheme.shapes.medium,
        color = colors.background,
        border = BorderStroke(HmShape.cardBorder, colors.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = HmSpacing.cardGap, vertical = HmSpacing.grid),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HmSpacing.grid),
        ) {
            Icon(
                painter = painterResource(colors.icon),
                contentDescription = null,
                tint = colors.foreground,
                modifier =
                    Modifier
                        .size(HmShape.iconSize)
                        .testTag("dashboard.banner.${banner.kind.name.lowercase()}.icon"),
            )
            Text(
                text = stringResource(banner.message.stringRes()),
                style = HmType.caption,
                color = colors.foreground,
                modifier = Modifier.weight(1f),
            )
            banner.action?.let { action ->
                TextButton(
                    onClick = onAction,
                    modifier = Modifier.testTag("dashboard.banner_action"),
                ) {
                    Text(stringResource(action.stringRes()))
                }
            }
        }
    }
}

/**
 * Each tone's colours and icon, resolved once: a banner has to be recognisable without its colour, so
 * the three kinds never share an icon and never differ only in tint.
 */
@Composable
private fun bannerPalette(
    tone: BannerTone,
    extended: HmExtendedColors,
): BannerPalette =
    when (tone) {
        BannerTone.ERROR ->
            BannerPalette(
                foreground = MaterialTheme.colorScheme.onError,
                border = MaterialTheme.colorScheme.error,
                background = MaterialTheme.colorScheme.error,
                icon = DsR.drawable.ic_error,
            )

        BannerTone.WARNING ->
            BannerPalette(
                // The design measured onWarning on warning, not warning on surface: a 12 % tint would
                // drop it under 4.5:1, which is the whole reason the pair exists.
                foreground = extended.onWarning,
                border = extended.warning,
                background = extended.warning,
                icon = DsR.drawable.ic_warning,
            )

        BannerTone.INFO ->
            BannerPalette(
                foreground = MaterialTheme.colorScheme.onSurface,
                border = MaterialTheme.colorScheme.outline,
                background = MaterialTheme.colorScheme.surface,
                icon = DsR.drawable.ic_info,
            )
    }

@Preview(name = "Banners light", showBackground = true)
@Composable
private fun DashboardBannersLightPreview() = BannerBoard(dark = false)

@Preview(name = "Banners dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DashboardBannersDarkPreview() = BannerBoard(dark = true)

@Composable
private fun BannerBoard(dark: Boolean) {
    HmTheme(darkTheme = dark, dynamicColor = false) {
        androidx.compose.foundation.layout.Column {
            DashboardBannerRow(
                banner =
                    DashboardBanner(
                        DashboardBannerKind.ERROR,
                        DashboardBannerMessage.TRANSIENT,
                        BannerAction.RETRY,
                    ),
                onAction = {},
            )
            DashboardBannerRow(
                banner = DashboardBanner(DashboardBannerKind.STALE, DashboardBannerMessage.STALE, BannerAction.RETRY),
                onAction = {},
            )
            DashboardBannerRow(
                banner = DashboardBanner(DashboardBannerKind.DEGRADED, DashboardBannerMessage.DEGRADED, null),
                onAction = {},
            )
        }
    }
}
