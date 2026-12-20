package com.ruizurraca.healthmanager.feature.weight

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
 * The weight card. The trend carries an arrow and a sign, never colour alone, and the value node's
 * description includes the direction so a screen reader hears "down 0.3 kg since the previous record".
 */
@Composable
fun WeightCard(
    state: WeightCardUiState,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
    onOpen: (() -> Unit)? = null,
) {
    val accent = hmAccent(AccentKey.WEIGHT)
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .testTag("weight.card")
                .hmCardClickable(onOpen),
        shape = RoundedCornerShape(HmShape.CARD_RADIUS.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(HmShape.CARD_BORDER.dp, accent.copy(alpha = HmAccents.CARD_BORDER_ALPHA)),
    ) {
        Column(modifier = Modifier.padding(HmSpacing.CARD_PADDING.dp)) {
            HmCardHeader(
                label = stringResource(R.string.weight_caption),
                accent = accent,
                onOpenTag = if (onOpen != null) "weight.open" else null,
            )
            when (state) {
                is WeightCardUiState.Content -> Value(state.content, accent)
                is WeightCardUiState.Importing ->
                    if (state.content == null) {
                        HmCardCaption(text = stringResource(R.string.weight_loading))
                    } else {
                        Value(state.content, accent)
                    }

                is WeightCardUiState.PermissionMissing -> {
                    HmCardCaption(text = stringResource(R.string.weight_need_access), style = HmType.unit)
                    androidx.compose.material3.TextButton(
                        onClick = onGrant,
                        modifier = Modifier.testTag("weight.grant_button"),
                    ) {
                        Text(stringResource(R.string.weight_grant))
                    }
                    state.cached?.let { Value(it, accent) }
                }

                WeightCardUiState.Loading ->
                    HmCardCaption(text = stringResource(R.string.weight_loading))

                WeightCardUiState.NoData ->
                    HmCardCaption(text = stringResource(R.string.weight_no_data))
            }
        }
    }
}

@Composable
private fun Value(
    content: WeightContent,
    accent: androidx.compose.ui.graphics.Color,
) {
    Text(
        text = content.value,
        style = HmType.cardValue,
        color = MaterialTheme.colorScheme.onSurface,
        modifier =
            Modifier
                .testTag("weight.value")
                .clearAndSetSemantics { contentDescription = content.value },
    )
    Text(
        text =
            when (val date = content.date) {
                WeightDate.Today -> stringResource(R.string.weight_today)
                WeightDate.Yesterday -> stringResource(R.string.weight_yesterday)
                is WeightDate.Absolute -> date.text
            },
        style = HmType.caption,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("weight.date"),
    )
    content.trend?.let { trend ->
        Row(modifier = Modifier.testTag("weight.trend")) {
            // An arrow and a sign: the direction is never conveyed by colour alone.
            val arrow =
                when (trend.direction) {
                    TrendDirection.UP -> "▲"
                    TrendDirection.DOWN -> "▼"
                    TrendDirection.UNCHANGED -> "="
                }
            Text(
                text = stringResource(R.string.weight_vs_previous, arrow, trend.magnitude),
                style = HmType.unit,
                color = accent,
            )
        }
    }
}

@Preview(name = "Weight light", showBackground = true)
@Composable
private fun WeightCardPreview() {
    HmTheme(darkTheme = false) {
        WeightCard(
            state =
                WeightCardUiState.Content(
                    WeightContent("72.4 kg", WeightDate.Today, WeightTrend("0.3 kg", TrendDirection.DOWN)),
                ),
            onGrant = {},
        )
    }
}

@Preview(name = "Weight dark", showBackground = true)
@Composable
private fun WeightCardDarkPreview() {
    HmTheme(darkTheme = true) { WeightCard(state = WeightCardUiState.NoData, onGrant = {}) }
}
