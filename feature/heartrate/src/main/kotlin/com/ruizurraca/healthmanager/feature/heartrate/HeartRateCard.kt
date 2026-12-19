package com.ruizurraca.healthmanager.feature.heartrate

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmAccents
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent

/**
 * The heart-rate card. The secondary line joins the parts that exist and omits the rest, so a missing
 * maximum never leaves a dangling separator.
 */
@Composable
fun HeartRateCard(
    state: HeartRateCardUiState,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = hmAccent(AccentKey.HEART_RATE)
    Surface(
        modifier = modifier.fillMaxWidth().testTag("heartrate.card"),
        shape = RoundedCornerShape(HmShape.CARD_RADIUS.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(HmShape.CARD_BORDER.dp, accent.copy(alpha = HmAccents.CARD_BORDER_ALPHA)),
    ) {
        Column(modifier = Modifier.padding(HmSpacing.CARD_PADDING.dp)) {
            Text(
                text = stringResource(R.string.heart_caption),
                style = HmType.cardLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (state) {
                is HeartRateCardUiState.Content -> Value(state.content, accent)
                is HeartRateCardUiState.Importing ->
                    if (state.content == null) {
                        Text(
                            text = stringResource(R.string.heart_loading),
                            style = HmType.caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Value(state.content, accent)
                    }

                is HeartRateCardUiState.PermissionMissing -> {
                    Text(
                        text = stringResource(R.string.heart_need_access),
                        style = HmType.unit,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    androidx.compose.material3.TextButton(
                        onClick = onGrant,
                        modifier = Modifier.testTag("heartrate.grant_button"),
                    ) {
                        Text(stringResource(R.string.heartrate_grant))
                    }
                    state.cached?.let { Value(it, accent) }
                }

                HeartRateCardUiState.Loading ->
                    Text(
                        text = stringResource(R.string.heart_loading),
                        style = HmType.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                HeartRateCardUiState.NoData ->
                    Text(
                        text = stringResource(R.string.heart_no_data),
                        style = HmType.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
            }
        }
    }
}

@Composable
private fun Value(
    content: HeartRateContent,
    accent: Color,
) {
    val average = content.average
    val description =
        if (average == null) {
            stringResource(R.string.heart_no_records_value)
        } else {
            stringResource(R.string.heart_value_description, average)
        }
    Text(
        text = average ?: "--",
        style = HmType.cardValue,
        color = MaterialTheme.colorScheme.onSurface,
        modifier =
            Modifier
                .testTag("heartrate.value")
                .clearAndSetSemantics { contentDescription = description },
    )
    Text(text = stringResource(R.string.heart_unit), style = HmType.unit, color = accent)
    secondaryLine(content)?.let { line ->
        Text(
            text = line,
            style = HmType.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("heartrate.secondary"),
        )
    }
}

/** Joins the parts that exist; null parts never produce a dangling separator. */
@Composable
private fun secondaryLine(content: HeartRateContent): String? {
    val parts = mutableListOf<String>()
    val minimum = content.minimum
    val maximum = content.maximum
    if (minimum != null && maximum != null) {
        parts += stringResource(R.string.heart_range, minimum, maximum)
    } else if (minimum != null) {
        parts += stringResource(R.string.heart_min_only, minimum)
    } else if (maximum != null) {
        parts += stringResource(R.string.heart_max_only, maximum)
    }
    content.resting?.let { parts += stringResource(R.string.heart_resting, it) }
    return if (parts.isEmpty()) null else parts.joinToString(" · ")
}

@Preview(name = "Heart rate light", showBackground = true)
@Composable
private fun HeartRateCardPreview() {
    HmTheme(darkTheme = false) {
        HeartRateCard(state = HeartRateCardUiState.Content(HeartRateContent("72", "60", "90", "58")), onGrant = {})
    }
}

@Preview(name = "Heart rate dark", showBackground = true)
@Composable
private fun HeartRateCardDarkPreview() {
    HmTheme(darkTheme = true) { HeartRateCard(state = HeartRateCardUiState.NoData, onGrant = {}) }
}
