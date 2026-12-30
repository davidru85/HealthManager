package com.ruizurraca.healthmanager.feature.steps.steps

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import java.time.LocalDate

/** A fixed day for the previews: a preview that followed the clock would drift every capture. */
private const val PREVIEW_YEAR = 2026
private const val PREVIEW_MONTH = 12
private const val PREVIEW_DAY = 15

/**
 * The steps list's previews, in their own file: the screen already sits at the file's function limit,
 * and a preview is an inspection aid, not screen behaviour.
 */
@Preview(name = "Steps list, light", showBackground = true)
@Composable
private fun StepsListLightPreview() = StepsListPreview(dark = false)

@Preview(name = "Steps list, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun StepsListDarkPreview() = StepsListPreview(dark = true)

@Composable
private fun StepsListPreview(dark: Boolean) {
    HmTheme(darkTheme = dark) {
        StepsListScreen(
            state = MetricsUiState.Content(previewContent()),
            onBack = {},
            onRefresh = {},
            onGrant = {},
            onOpenDay = {},
        )
    }
}

@Preview(name = "Steps list empty, light", showBackground = true)
@Preview(
    name = "Steps list empty, dark",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun StepsListEmptyPreview() {
    HmTheme {
        StepsListScreen(
            state = MetricsUiState.NoData,
            onBack = {},
            onRefresh = {},
            onGrant = {},
            onOpenDay = {},
        )
    }
}

@Preview(name = "Steps list permission, light", showBackground = true)
@Preview(
    name = "Steps list permission, dark",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun StepsListPermissionPreview() {
    HmTheme {
        StepsListScreen(
            state = MetricsUiState.PermissionMissing(cached = null),
            onBack = {},
            onRefresh = {},
            onGrant = {},
            onOpenDay = {},
        )
    }
}

private fun previewContent(): StepsListContent {
    val today = LocalDate.of(PREVIEW_YEAR, PREVIEW_MONTH, PREVIEW_DAY)
    return StepsListContent(
        rows =
            listOf(
                StepsListRow(today, StepDayLabel.Today, "12,345", "15 Dec"),
                StepsListRow(today.minusDays(1), StepDayLabel.Yesterday, "9,120", "14 Dec"),
                StepsListRow(today.minusDays(2), StepDayLabel.Weekday("SUNDAY 13 DEC"), "0", "13 Dec"),
            ),
        phase = TypePhase.UP_TO_DATE,
        importProgress = null,
        lastSuccessAt = null,
    )
}
