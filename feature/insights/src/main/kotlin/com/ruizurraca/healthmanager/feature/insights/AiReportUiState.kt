package com.ruizurraca.healthmanager.feature.insights

import com.ruizurraca.healthmanager.core.model.ai.AiFailure
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import com.ruizurraca.healthmanager.core.model.ai.AiReport

sealed interface AiReportUiState {
    /** Looking at the data and the providers; nothing has been sent. */
    data object Checking : AiReportUiState

    data object NeedsConsent : AiReportUiState

    /** Waiting for a tap: every request follows one, even when there is a single provider. */
    data class Choose(
        val providers: List<AiProviderId>,
        val canDownload: Boolean,
    ) : AiReportUiState

    data object Downloading : AiReportUiState

    data object Generating : AiReportUiState

    data class Report(
        val report: AiReport,
        val figures: AiReportFigures = AiReportFigures(),
        val exportFailed: Boolean = false,
    ) : AiReportUiState

    data class Failed(
        val failure: AiFailure,
    ) : AiReportUiState
}
