package com.ruizurraca.healthmanager.feature.sleep

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmAccents
import com.ruizurraca.healthmanager.core.designsystem.HmCardCaption
import com.ruizurraca.healthmanager.core.designsystem.HmCardHeader
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.core.designsystem.hmCardClickable

/**
 * The sleep card. Stages and naps are separate lines, and a night without stage data says so instead of
 * showing zeros.
 */
@Composable
fun SleepCard(
    state: SleepCardUiState,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
    onOpen: (() -> Unit)? = null,
) {
    val accent = hmAccent(AccentKey.SLEEP)
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .testTag("sleep.card")
                .hmCardClickable(onOpen),
        shape = RoundedCornerShape(HmShape.CARD_RADIUS.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(HmShape.CARD_BORDER.dp, accent.copy(alpha = HmAccents.CARD_BORDER_ALPHA)),
    ) {
        Column(modifier = Modifier.padding(HmSpacing.CARD_PADDING.dp)) {
            HmCardHeader(
                label = stringResource(R.string.sleep_caption),
                accent = accent,
                onOpenTag = if (onOpen != null) "sleep.open" else null,
            )
            when (state) {
                is SleepCardUiState.Content -> Value(state.content, accent)
                is SleepCardUiState.Importing ->
                    if (state.content == null) {
                        HmCardCaption(text = stringResource(R.string.sleep_loading))
                    } else {
                        Value(state.content, accent)
                    }

                is SleepCardUiState.PermissionMissing -> {
                    HmCardCaption(text = stringResource(R.string.sleep_need_access), style = HmType.unit)
                    androidx.compose.material3.TextButton(
                        onClick = onGrant,
                        modifier = Modifier.testTag("sleep.grant_button"),
                    ) {
                        Text(stringResource(R.string.sleep_grant))
                    }
                    state.cached?.let { Value(it, accent) }
                }

                SleepCardUiState.Loading ->
                    HmCardCaption(text = stringResource(R.string.sleep_loading))

                SleepCardUiState.NoData ->
                    HmCardCaption(text = stringResource(R.string.sleep_no_data))
            }
        }
    }
}

@Composable
private fun Value(
    content: SleepContent,
    accent: Color,
) {
    val asleep = content.asleep
    val description = asleep ?: stringResource(R.string.sleep_no_records_value)
    Text(
        text = asleep ?: "--",
        style = HmType.cardValue,
        color = MaterialTheme.colorScheme.onSurface,
        modifier =
            Modifier
                .testTag("sleep.value")
                .clearAndSetSemantics { contentDescription = description },
    )
    Text(
        text = stringResource(R.string.sleep_asleep),
        style = HmType.unit,
        color = accent,
    )
    content.stages?.let { stages ->
        Text(
            text = stringResource(R.string.sleep_stages, stages.deep, stages.rem),
            style = HmType.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("sleep.stages"),
        )
    } ?: HmCardCaption(text = stringResource(R.string.sleep_no_stages), modifier = Modifier.testTag("sleep.no_stages"))
    content.naps?.let { naps ->
        Text(
            text =
                androidx.compose.ui.res.pluralStringResource(
                    R.plurals.sleep_naps,
                    // The quantity, then the arguments the resource uses: %1$d is the count.
                    naps.count,
                    naps.count,
                    naps.totalDuration,
                ),
            style = HmType.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("sleep.naps"),
        )
    }
}

@Preview(name = "Sleep light", showBackground = true)
@Composable
private fun SleepCardPreview() {
    HmTheme(darkTheme = false) {
        SleepCard(
            state =
                SleepCardUiState.Content(
                    SleepContent("7 h 30 min", SleepStages("1 h 30 min", "1 h 20 min"), NapSummary(1, "40 min")),
                ),
            onGrant = {},
        )
    }
}

@Preview(name = "Sleep dark", showBackground = true)
@Composable
private fun SleepCardDarkPreview() {
    HmTheme(darkTheme = true) { SleepCard(state = SleepCardUiState.NoData, onGrant = {}) }
}
