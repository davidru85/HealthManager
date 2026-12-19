package com.ruizurraca.healthmanager.feature.calories

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
 * The calories card. Total is the headline; active is a secondary line and is never added to it.
 *
 * The value node carries a merged description so a screen reader hears "1,234 kcal" instead of the
 * number and the unit as two disconnected fragments.
 */
@Composable
fun CaloriesCard(
    state: CaloriesCardUiState,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = hmAccent(AccentKey.CALORIES)
    Surface(
        modifier = modifier.fillMaxWidth().testTag("calories.card"),
        shape =
            androidx.compose.foundation.shape
                .RoundedCornerShape(HmShape.CARD_RADIUS.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(HmShape.CARD_BORDER.dp, accent.copy(alpha = HmAccents.CARD_BORDER_ALPHA)),
    ) {
        Column(modifier = Modifier.padding(HmSpacing.CARD_PADDING.dp)) {
            Text(
                text = stringResource(R.string.calories_caption),
                style = HmType.cardLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (state) {
                is CaloriesCardUiState.Content -> Value(state.content, accent)
                is CaloriesCardUiState.Importing ->
                    if (state.content == null) {
                        Text(
                            text = stringResource(R.string.calories_importing_narrow),
                            style = HmType.caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Value(state.content, accent, state.progress)
                    }
                is CaloriesCardUiState.PermissionMissing -> {
                    Text(
                        text = stringResource(R.string.calories_need_access),
                        style = HmType.unit,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    androidx.compose.material3.TextButton(
                        onClick = onGrant,
                        modifier = Modifier.testTag("calories.grant_button"),
                    ) {
                        Text(stringResource(R.string.calories_grant))
                    }
                    state.cached?.let { Value(it, accent) }
                }

                CaloriesCardUiState.Loading ->
                    Text(
                        text = stringResource(R.string.calories_loading),
                        style = HmType.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                CaloriesCardUiState.NoData ->
                    Text(
                        text = stringResource(R.string.calories_no_data),
                        style = HmType.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
            }
        }
    }
}

@Composable
private fun Value(
    content: CaloriesContent,
    accent: androidx.compose.ui.graphics.Color,
    progress: com.ruizurraca.healthmanager.core.model.ImportProgress? = null,
) {
    val total = content.total
    val unit = stringResource(R.string.calories_unit)
    val spoken =
        if (total == null) {
            stringResource(R.string.calories_no_data)
        } else {
            "$total $unit"
        }
    Text(
        text = total ?: stringResource(R.string.calories_no_value),
        style = HmType.cardValue,
        color = MaterialTheme.colorScheme.onSurface,
        modifier =
            Modifier
                .testTag("calories.value")
                .clearAndSetSemantics { contentDescription = spoken },
    )
    Text(text = unit, style = HmType.unit, color = accent)
    content.active?.let { active ->
        Text(
            text = stringResource(R.string.calories_active, active),
            style = HmType.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("calories.active"),
        )
    }
    progress?.let {
        Text(
            text = stringResource(R.string.calories_importing, it.completedBlocks, it.totalBlocks),
            style = HmType.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("calories.progress"),
        )
    }
}

@Preview(name = "Calories light", showBackground = true)
@Composable
private fun CaloriesCardPreview() {
    HmTheme(darkTheme = false) {
        CaloriesCard(
            state = CaloriesCardUiState.Content(CaloriesContent(total = "1,234", active = "320")),
            onGrant = {},
        )
    }
}

@Preview(name = "Calories dark", showBackground = true)
@Composable
private fun CaloriesCardDarkPreview() {
    HmTheme(darkTheme = true) {
        CaloriesCard(state = CaloriesCardUiState.NoData, onGrant = {})
    }
}
