package com.ruizurraca.healthmanager.feature.dashboard

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmTheme

/**
 * The dashboard at the sizes and font scales the design must survive. They live apart from the screen so
 * the screen file stays inside the function-count threshold, which is what keeps it reviewable.
 */
@Preview(name = "Dashboard light", showBackground = true)
@Composable
internal fun DashboardScreenPreview() {
    HmTheme(darkTheme = false, dynamicColor = false) {
        DashboardScreen(
            state = DashboardUiState(),
            onRefresh = {},
            onOpenSettings = {},
            onBannerAction = {},
            hero = { Text("hero") },
            cards = listOf({ Text("a") }, { Text("b") }),
        )
    }
}

@Preview(name = "Dashboard dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun DashboardScreenDarkPreview() {
    HmTheme(darkTheme = true, dynamicColor = false) {
        DashboardScreen(
            state = DashboardUiState(),
            onRefresh = {},
            onOpenSettings = {},
            onBannerAction = {},
            hero = { Text("hero") },
            cards = listOf({ Text("a") }),
        )
    }
}

/**
 * The header at the largest font scale the design must survive. It is the visual counterpart of
 * `DashboardScreenTest`'s bounds assertion: the title keeps the full width and the actions wrap
 * under it instead of squeezing it.
 */
@Preview(name = "Dashboard header, font scale 200 %", showBackground = true, fontScale = 2f)
@Composable
internal fun DashboardScreenFontScalePreview() {
    HmTheme(darkTheme = false, dynamicColor = false) {
        DashboardScreen(
            state = DashboardUiState(),
            onRefresh = {},
            onOpenSettings = {},
            onBannerAction = {},
            hero = { Text("hero") },
            cards = listOf({ Text("a") }, { Text("b") }),
        )
    }
}
