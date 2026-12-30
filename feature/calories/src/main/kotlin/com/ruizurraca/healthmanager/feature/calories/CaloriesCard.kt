package com.ruizurraca.healthmanager.feature.calories

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmCard
import com.ruizurraca.healthmanager.core.designsystem.HmCardCaption
import com.ruizurraca.healthmanager.core.designsystem.HmCardHeader
import com.ruizurraca.healthmanager.core.designsystem.HmTextButton
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.core.ui.ImportProgressBody
import com.ruizurraca.healthmanager.core.ui.R as HealthManagerCoreStrings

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
    onOpen: (() -> Unit)? = null,
) {
    val accent = hmAccent(AccentKey.CALORIES)
    HmCard(onClick = onOpen, modifier = modifier, tag = "calories.card") {
        HmCardHeader(
            label = stringResource(R.string.calories_caption),
            accent = AccentKey.CALORIES,
            badge =
                androidx.compose.ui.res.painterResource(
                    com.ruizurraca.healthmanager.core.designsystem.R.drawable.ic_flame,
                ),
            badgeTag = "calories.badge",
            onOpenTag = if (onOpen != null) "calories.open" else null,
        )
        when (state) {
            CaloriesCardUiState.NotSynced ->
                HmCardCaption(text = stringResource(HealthManagerCoreStrings.string.metrics_not_synced))
            is CaloriesCardUiState.Failed ->
                HmCardCaption(text = stringResource(HealthManagerCoreStrings.string.metrics_error_title_no_data))
            is CaloriesCardUiState.Content -> Value(state.content, accent)
            is CaloriesCardUiState.Importing ->
                if (state.content == null) {
                    ImportProgressBody(
                        progress = state.progress,
                        accent = AccentKey.CALORIES,
                        tagPrefix = "calories",
                    )
                } else {
                    Value(state.content, accent)
                }
            is CaloriesCardUiState.PermissionMissing -> {
                HmCardCaption(text = stringResource(R.string.calories_need_access), style = HmType.unit)
                HmTextButton(
                    onClick = onGrant,
                    modifier = Modifier.testTag("calories.grant_button"),
                ) {
                    Text(stringResource(R.string.calories_grant))
                }
                state.cached?.let { Value(it, accent) }
            }

            CaloriesCardUiState.Loading ->
                HmCardCaption(text = stringResource(R.string.calories_loading))

            CaloriesCardUiState.NoData ->
                HmCardCaption(text = stringResource(R.string.calories_no_data))
        }
    }
}

@Composable
private fun Value(
    content: CaloriesContent,
    accent: androidx.compose.ui.graphics.Color,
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
