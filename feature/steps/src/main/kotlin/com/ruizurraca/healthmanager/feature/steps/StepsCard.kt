package com.ruizurraca.healthmanager.feature.steps

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent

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
    // wash of DESIGN §3.3 and the accent border through `HmHeroCard`, and the label is in the type's
    // accent rather than the muted card tone.
    HmHeroCard(accent = AccentKey.STEPS, onClick = onOpen, modifier = modifier, tag = "steps.card") {
        // DESIGN §5.2 and the P14-04 card anatomy: the accent label precedes the state body in every
        // state, so the empty hero still says which card it is.
        Text(
            text = stringResource(R.string.steps_caption),
            style = HmType.cardLabel,
            color = hmAccent(AccentKey.STEPS),
        )
        when (state) {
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
    // DESIGN §5.2: the unit sits inline on the same baseline as the value, in the accent colour, and
    // is written once (problem 2 of the reference). A `Row` aligned on the baseline is what keeps it
    // there when the value grows at 200 % font scale.
    Row(verticalAlignment = Alignment.Bottom) {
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
            modifier = Modifier.padding(start = HmSpacing.grid, bottom = HmSpacing.grid),
        )
    }
    if (content.value == null) {
        Text(text = noToday, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    WeekChart(days = content.week)
}

@Composable
private fun ImportingBody(state: StepsCardUiState.Importing) {
    // The numbers, not just the bar: a first import of a year takes minutes, and "week 2 of 5" is the
    // only thing that tells the user it will end. The block index is clamped, so a completed run never
    // reads "week 6 of 5".
    val week = state.progress.completedBlocks.coerceIn(1, state.progress.totalBlocks)
    Text(
        text =
            stringResource(
                R.string.steps_importing_progress,
                week,
                state.progress.totalBlocks,
            ),
        style = HmType.caption,
        modifier = Modifier.testTag("steps.importing_text"),
    )
    LinearProgressIndicator(
        progress = {
            state.progress.completedBlocks.toFloat() / state.progress.totalBlocks.toFloat()
        },
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = HmSpacing.grid)
                .testTag("steps.progress"),
    )
    state.content?.let { ContentBody(it) }
}

@Composable
private fun PermissionBody(
    state: StepsCardUiState.PermissionMissing,
    onGrant: () -> Unit,
) {
    Text(text = stringResource(R.string.steps_permission_missing), style = HmType.body)
    TextButton(onClick = onGrant, modifier = Modifier.testTag("steps.grant_button")) {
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
