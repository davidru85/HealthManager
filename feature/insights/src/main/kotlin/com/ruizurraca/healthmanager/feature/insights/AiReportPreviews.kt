package com.ruizurraca.healthmanager.feature.insights

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.ai.AiFailure
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId

@Composable
private fun Sample(
    state: AiReportUiState,
    dark: Boolean = false,
) {
    HmTheme(darkTheme = dark) { AiReportScreen(AiReportTitle.GENERAL, state, AiReportActions()) }
}

@Preview(name = "Choose", showBackground = true)
@Composable
private fun AiReportChoosePreview() {
    Sample(AiReportUiState.Choose(listOf(AiProviderId.ON_DEVICE, AiProviderId.GEMINI), canDownload = false))
}

@Preview(name = "Generating, dark", showBackground = true)
@Composable
private fun AiReportGeneratingPreview() {
    Sample(AiReportUiState.Generating, dark = true)
}

@Preview(name = "Failed, large font", showBackground = true, fontScale = 2f)
@Composable
private fun AiReportFailedPreview() {
    Sample(AiReportUiState.Failed(AiFailure.Offline))
}
