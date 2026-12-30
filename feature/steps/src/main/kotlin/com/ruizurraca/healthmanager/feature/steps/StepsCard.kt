package com.ruizurraca.healthmanager.feature.steps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmHeroCard
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTextButton
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.core.ui.ImportProgressBody

/**
 * The steps hero card. Stateless: every value comes from the mapper, and the only outbound action is
 * the grant request.
 *
 * The seven-day strip is a `Canvas` rather than Vico: ADR-022 decided Vico, but the strip is 7 bars
 * with no axes, and adding the dependency before a chart that needs it would be weight for nothing.
 * The decision still stands for the richer charts; this is the simple case the design shows.
 */
@Composable
fun StepsCard(
    state: StepsCardUiState,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
    onOpen: (() -> Unit)? = null,
) {
    // The hero has no arrow: it opens the list but draws no affordance the design omits. It keeps the
    // gradient of DESIGN §14.1 through `HmHeroCard`, and the label is in the type's accent rather than
    // the muted card tone.
    HmHeroCard(accent = AccentKey.STEPS, onClick = onOpen, modifier = modifier, tag = "steps.card") {
        // DESIGN §5.2 and the P13-04 card anatomy: the accent label precedes the state body in every
        // state, so the empty hero still says which card it is.
        Text(
            text = stringResource(R.string.steps_caption),
            style = HmType.cardLabel,
            color = hmAccent(AccentKey.STEPS),
        )
        when (state) {
            StepsCardUiState.NotSynced ->
                Text(
                    text = stringResource(com.ruizurraca.healthmanager.core.ui.R.string.metrics_not_synced),
                    style = HmType.caption,
                )
            is StepsCardUiState.Failed ->
                Text(
                    text = stringResource(com.ruizurraca.healthmanager.core.ui.R.string.metrics_error_title_no_data),
                    style = HmType.caption,
                )
            StepsCardUiState.Loading -> LoadingBody()
            is StepsCardUiState.Content -> ContentBody(state.content)
            StepsCardUiState.NoData -> Text(text = stringResource(R.string.steps_no_data), style = HmType.body)
            is StepsCardUiState.Importing -> ImportingBody(state)
            is StepsCardUiState.PermissionMissing -> PermissionBody(state, onGrant)
        }
    }
}

@Composable
private fun LoadingBody() {
    // A skeleton, not a spinner: the design forbids an all-screen loader and a card is small.
    Row(modifier = Modifier.height(HmShape.minTouchTarget), verticalAlignment = Alignment.CenterVertically) {
        Text(text = stringResource(R.string.steps_loading), style = HmType.caption)
    }
}

@Composable
private fun ContentBody(content: StepsContent) {
    // "0 steps" and "no data" must never look the same: one is a value, the other a sentence, and
    // both come from resources so the copy is translated.
    // A week with data but nothing today is not "no data": the hero says only what today lacks.
    val noToday = stringResource(R.string.steps_no_data_today)
    val spoken = content.value ?: noToday
    // DESIGN §5.2 and §14.7: the unit sits on the value's baseline, in the accent colour, written
    // once. A `FlowRow` aligned at the bottom keeps it there at any scale and lets it **wrap below**
    // the figure rather than clip when a 52 sp number fills the card.
    androidx.compose.foundation.layout
        .FlowRow(
            itemVerticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(HmSpacing.grid),
        ) {
            Text(
                text = content.value ?: "--",
                style = HmType.heroValue,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("steps.value").clearAndSetSemantics { contentDescription = spoken },
            )
            Text(
                text = stringResource(com.ruizurraca.healthmanager.core.designsystem.R.string.steps_unit),
                style = HmType.unit,
                color = hmAccent(AccentKey.STEPS),
                modifier = Modifier.padding(bottom = HmSpacing.grid),
            )
        }
    if (content.value == null) {
        Text(text = noToday, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    WeekChart(days = content.week)
}

@Composable
private fun ImportingBody(state: StepsCardUiState.Importing) {
    ImportProgressBody(progress = state.progress, accent = AccentKey.STEPS, tagPrefix = "steps")
    state.content?.let { ContentBody(it) }
}

@Composable
private fun PermissionBody(
    state: StepsCardUiState.PermissionMissing,
    onGrant: () -> Unit,
) {
    Text(text = stringResource(R.string.steps_permission_missing), style = HmType.body)
    HmTextButton(onClick = onGrant, modifier = Modifier.testTag("steps.grant_button")) {
        Text(stringResource(R.string.steps_grant))
    }
    // Cached content stays visible: losing a permission is not a reason to hide what is already read.
    state.cached?.let { ContentBody(it) }
}

private fun sampleWeek() =
    listOf(
        StepsWeekDay("Wed", "3,100", false, count = 3_100),
        StepsWeekDay("Thu", null, false),
        StepsWeekDay("Fri", "9,800", false, count = 9_800),
        StepsWeekDay("Sat", "0", false, count = 0),
        StepsWeekDay("Sun", "4,020", false, count = 4_020),
        StepsWeekDay("Mon", "7,400", false, count = 7_400),
        StepsWeekDay("Tue", "12,345", true, count = 12_345),
    )

private fun sampleContent() = StepsContent(value = "12,345", week = sampleWeek())

@Preview(name = "Steps content", showBackground = true)
@Composable
private fun StepsCardContentPreview() {
    HmTheme { StepsCard(state = StepsCardUiState.Content(sampleContent()), onGrant = {}) }
}

@Preview(name = "Steps no data", showBackground = true)
@Composable
private fun StepsCardNoDataPreview() {
    HmTheme { StepsCard(state = StepsCardUiState.NoData, onGrant = {}) }
}

@Preview(name = "Steps permission missing", showBackground = true)
@Composable
private fun StepsCardPermissionPreview() {
    HmTheme { StepsCard(state = StepsCardUiState.PermissionMissing(sampleContent()), onGrant = {}) }
}
