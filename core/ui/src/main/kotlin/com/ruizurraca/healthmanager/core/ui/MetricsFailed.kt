package com.ruizurraca.healthmanager.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTextButton
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType

/**
 * The failed state's banner (P16-25): a title that names whether saved data is on screen, then the
 * reason on a second line, then a retry that is hidden when retrying cannot help (a missing grant).
 */
@Composable
fun MetricsFailed(
    state: MetricsUiState.Failed<*>,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val title =
        stringResource(
            if (state.cached != null) R.string.metrics_error_title else R.string.metrics_error_title_no_data,
        )
    val reason = stringResource(state.reason.messageRes())
    Row(
        modifier = modifier.fillMaxWidth().testTag("metrics.banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HmSpacing.grid),
    ) {
        Text(
            text = "$title\n$reason",
            style = HmType.caption,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f),
        )
        if (onRetry != null && state.reason !is com.ruizurraca.healthmanager.core.model.SyncFailure.PermissionMissing) {
            HmTextButton(onClick = onRetry, modifier = Modifier.testTag("metrics.banner_action")) {
                Text(stringResource(R.string.metrics_retry))
            }
        }
    }
}

@Preview(name = "Failed, light", showBackground = true)
@Preview(name = "Failed, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MetricsFailedPreview() {
    HmTheme {
        MetricsFailed(
            state =
                MetricsUiState.Failed(
                    cached = "rows",
                    reason = com.ruizurraca.healthmanager.core.model.SyncFailure.Transient,
                ),
            onRetry = {},
        )
    }
}
