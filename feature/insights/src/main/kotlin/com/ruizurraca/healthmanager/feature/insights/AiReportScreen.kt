package com.ruizurraca.healthmanager.feature.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.ruizurraca.healthmanager.core.designsystem.HmButton
import com.ruizurraca.healthmanager.core.designsystem.HmCard
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmSection
import com.ruizurraca.healthmanager.core.model.ai.AiFailure
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import com.ruizurraca.healthmanager.core.model.ai.AiReport
import com.ruizurraca.healthmanager.core.ui.AiConsentDialog
import com.ruizurraca.healthmanager.core.ui.MetricsScreen
import com.ruizurraca.healthmanager.core.ui.R as UiR

/** Which title the screen carries, by what the report is about. */
enum class AiReportTitle { GENERAL, TREND, DAY, SESSION }

data class AiReportActions(
    val back: () -> Unit = {},
    val allowCloud: () -> Unit = {},
    val declineCloud: () -> Unit = {},
    /** Null is automatic mode. */
    val generate: (AiProviderId?) -> Unit = {},
    val download: () -> Unit = {},
    val retry: () -> Unit = {},
)

/** The report screen: the metrics frame without the AI pill. */
@Composable
fun AiReportScreen(
    title: AiReportTitle,
    state: AiReportUiState,
    actions: AiReportActions,
    modifier: Modifier = Modifier,
) {
    if (state == AiReportUiState.NeedsConsent) {
        AiConsentDialog(onAllow = actions.allowCloud, onDecline = actions.declineCloud)
    }
    MetricsScreen(
        eyebrow = stringResource(UiR.string.ai_analysis),
        title = stringResource(title.textRes()),
        onBack = actions.back,
        modifier = modifier,
    ) {
        hmSection(key = "body") { Body(state, actions) }
    }
}

@Composable
private fun Body(
    state: AiReportUiState,
    actions: AiReportActions,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(HmSpacing.cardGap),
    ) {
        when (state) {
            AiReportUiState.Checking, AiReportUiState.NeedsConsent -> Progress(text = null)
            AiReportUiState.Downloading -> Progress(stringResource(R.string.ai_download_model))
            AiReportUiState.Generating -> Progress(stringResource(R.string.ai_generating))
            is AiReportUiState.Choose -> Choice(state, actions)
            is AiReportUiState.Report -> Report(state.report)
            is AiReportUiState.Failed -> Failure(state.failure, actions.retry)
        }
    }
}

@Composable
private fun Progress(text: String?) {
    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().testTag("ai.report.progress"))
    text?.let { Text(it, style = HmType.body, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}

@Composable
private fun Choice(
    state: AiReportUiState.Choose,
    actions: AiReportActions,
) {
    // The name, not the enum, survives a rotation or a process death without a custom saver.
    var pickedName by rememberSaveable { mutableStateOf<String?>(null) }
    val picked = state.providers.firstOrNull { it.name == pickedName }
    if (state.providers.isNotEmpty()) {
        Text(
            text = stringResource(R.string.ai_choose_provider),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        HmCard(tag = "ai.report.providers") {
            Column(modifier = Modifier.selectableGroup()) {
                ProviderRow("auto", stringResource(R.string.ai_provider_auto), null, picked == null) {
                    pickedName = null
                }
                state.providers.forEach { provider ->
                    ProviderRow(
                        key = provider.name,
                        label = provider.displayName(),
                        hint = stringResource(provider.hintRes()),
                        selected = picked == provider,
                    ) { pickedName = provider.name }
                }
            }
        }
        HmButton(
            onClick = { actions.generate(picked) },
            modifier = Modifier.fillMaxWidth().testTag("ai.report.generate"),
        ) { Text(stringResource(R.string.ai_generate)) }
    }
    if (state.canDownload) {
        HmButton(
            onClick = actions.download,
            modifier = Modifier.fillMaxWidth().testTag("ai.report.download"),
        ) { Text(stringResource(R.string.ai_download_model)) }
    }
}

@Composable
private fun ProviderRow(
    key: String,
    label: String,
    hint: String?,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = HmShape.minTouchTarget)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
                .testTag("ai.report.provider.$key"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HmSpacing.grid),
    ) {
        RadioButton(selected = selected, onClick = null)
        Column {
            Text(label, style = HmType.body, color = MaterialTheme.colorScheme.onSurface)
            hint?.let { Text(it, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun Report(report: AiReport) {
    AiMarkdownView(report.content.findings.joinToString("\n\n") { it.text })
    Text(
        text = "${report.provider.displayName()} · ${report.model}",
        style = HmType.caption,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("ai.report.writer"),
    )
}

@Composable
private fun Failure(
    failure: AiFailure,
    onRetry: () -> Unit,
) {
    Text(
        text = stringResource(failure.message()),
        style = HmType.body,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.testTag("ai.report.error"),
    )
    HmButton(onClick = onRetry, modifier = Modifier.testTag("ai.report.retry")) {
        Text(stringResource(R.string.ai_retry))
    }
}
