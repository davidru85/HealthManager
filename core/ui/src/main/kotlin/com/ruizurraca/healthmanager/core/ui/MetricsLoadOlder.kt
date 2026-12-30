package com.ruizurraca.healthmanager.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmOutlinedButton
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmTonalButton
import com.ruizurraca.healthmanager.core.model.LoadOlderState
import com.ruizurraca.healthmanager.core.ui.R

/**
 * The last row of every list (ADR-032). `HIDDEN` renders nothing, and the screen does not even add the
 * item; the spinner replaces the button in place, so the list does not jump.
 */
@Composable
internal fun MetricsLoadOlder(
    state: LoadOlderState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        when (state) {
            LoadOlderState.HIDDEN -> Unit
            // DESIGN §6.3 and §14.6: the permission path is outlined, the ordinary one tonal. Two
            // filled buttons in one footer said "two equally likely choices" for one action.
            LoadOlderState.NEEDS_ACCESS ->
                HmOutlinedButton(onClick = onClick, modifier = Modifier.testTag("metrics.older.access")) {
                    Text(stringResource(R.string.metrics_load_older_access))
                }
            LoadOlderState.AVAILABLE ->
                HmTonalButton(onClick = onClick, modifier = Modifier.testTag("metrics.older.button")) {
                    Text(stringResource(R.string.metrics_load_older))
                }
            LoadOlderState.LOADING ->
                Column(
                    modifier = Modifier.padding(vertical = HmSpacing.grid),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(HmShape.progressSize).testTag("metrics.older.spinner"),
                    )
                    Text(
                        text = stringResource(R.string.metrics_load_older_loading),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
        }
    }
}

@Preview(name = "Load more available, light", showBackground = true)
@Composable
private fun MetricsLoadOlderPreview() {
    HmTheme(darkTheme = false) { MetricsLoadOlder(state = LoadOlderState.AVAILABLE, onClick = {}) }
}

@Preview(name = "Load more available, dark", showBackground = true)
@Composable
private fun MetricsLoadOlderDarkPreview() {
    HmTheme(darkTheme = true) { MetricsLoadOlder(state = LoadOlderState.AVAILABLE, onClick = {}) }
}

@Preview(name = "Load more needs access, light", showBackground = true)
@Composable
private fun MetricsLoadOlderAccessPreview() {
    HmTheme(darkTheme = false) { MetricsLoadOlder(state = LoadOlderState.NEEDS_ACCESS, onClick = {}) }
}

@Preview(name = "Load more loading, dark", showBackground = true)
@Composable
private fun MetricsLoadOlderLoadingPreview() {
    HmTheme(darkTheme = true) { MetricsLoadOlder(state = LoadOlderState.LOADING, onClick = {}) }
}
