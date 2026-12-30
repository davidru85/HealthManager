package com.ruizurraca.healthmanager.feature.exercise

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.ruizurraca.healthmanager.core.model.ExerciseType
import com.ruizurraca.healthmanager.core.ui.ImportProgressBody

/**
 * The exercise card. The type label is resolved by an exhaustive `when`, so a new `ExerciseType` becomes
 * a compile error rather than a silently blank row.
 */
@Composable
fun ExerciseCard(
    state: ExerciseCardUiState,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
    onOpen: (() -> Unit)? = null,
) {
    val accent = hmAccent(AccentKey.EXERCISE)
    HmCard(onClick = onOpen, modifier = modifier, tag = "exercise.card") {
        HmCardHeader(
            label = stringResource(R.string.exercise_caption),
            accent = AccentKey.EXERCISE,
            badge =
                androidx.compose.ui.res.painterResource(
                    com.ruizurraca.healthmanager.core.designsystem.R.drawable.ic_exercise,
                ),
            badgeTag = "exercise.badge",
            onOpenTag = if (onOpen != null) "exercise.open" else null,
        )
        when (state) {
            ExerciseCardUiState.NotSynced ->
                HmCardCaption(text = stringResource(com.ruizurraca.healthmanager.core.ui.R.string.metrics_not_synced))
            is ExerciseCardUiState.Failed ->
                HmCardCaption(
                    text = stringResource(com.ruizurraca.healthmanager.core.ui.R.string.metrics_error_title_no_data),
                )
            is ExerciseCardUiState.Content -> Value(state.content, accent)
            is ExerciseCardUiState.Importing ->
                if (state.content == null) {
                    ImportProgressBody(
                        progress = state.progress,
                        accent = AccentKey.EXERCISE,
                        tagPrefix = "exercise",
                    )
                } else {
                    Value(state.content, accent)
                }

            is ExerciseCardUiState.PermissionMissing -> {
                HmCardCaption(text = stringResource(R.string.exercise_need_access), style = HmType.unit)
                HmTextButton(
                    onClick = onGrant,
                    modifier = Modifier.testTag("exercise.grant_button"),
                ) {
                    Text(stringResource(R.string.exercise_grant))
                }
                state.cached?.let { Value(it, accent) }
            }

            ExerciseCardUiState.Loading ->
                HmCardCaption(text = stringResource(R.string.exercise_loading))

            ExerciseCardUiState.NoData ->
                HmCardCaption(text = stringResource(R.string.exercise_no_data))
        }
    }
}

@Composable
private fun Value(
    content: ExerciseContent,
    accent: Color,
) {
    val unit = stringResource(R.string.exercise_unit)
    Text(
        text = content.todayCount,
        style = HmType.cardValue,
        color = MaterialTheme.colorScheme.onSurface,
        modifier =
            Modifier
                .testTag("exercise.value")
                .clearAndSetSemantics { contentDescription = "${content.todayCount} $unit" },
    )
    Text(text = unit, style = HmType.unit, color = accent)
    content.latest?.let { latest ->
        Text(
            text = stringResource(R.string.exercise_latest, typeLabel(latest.type), latest.duration),
            style = HmType.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("exercise.latest"),
        )
    }
}

/** Exhaustive on purpose: a new type must be a compile error here, not a blank label. */
@Composable
private fun typeLabel(type: ExerciseType): String =
    when (type) {
        ExerciseType.RUNNING -> stringResource(R.string.exercise_type_running)
        ExerciseType.WALKING -> stringResource(R.string.exercise_type_walking)
        ExerciseType.BIKING -> stringResource(R.string.exercise_type_biking)
        ExerciseType.STRENGTH_TRAINING -> stringResource(R.string.exercise_type_strength)
        ExerciseType.SWIMMING -> stringResource(R.string.exercise_type_swimming)
        ExerciseType.YOGA -> stringResource(R.string.exercise_type_yoga)
        ExerciseType.OTHER, ExerciseType.UNKNOWN -> stringResource(R.string.exercise_type_other)
    }

@Preview(name = "Exercise light", showBackground = true)
@Composable
private fun ExerciseCardPreview() {
    HmTheme(darkTheme = false) {
        ExerciseCard(
            state =
                ExerciseCardUiState.Content(
                    ExerciseContent("2", LatestExercise(ExerciseType.RUNNING, "45 min")),
                ),
            onGrant = {},
        )
    }
}

@Preview(name = "Exercise dark", showBackground = true)
@Composable
private fun ExerciseCardDarkPreview() {
    HmTheme(darkTheme = true) { ExerciseCard(state = ExerciseCardUiState.NoData, onGrant = {}) }
}
