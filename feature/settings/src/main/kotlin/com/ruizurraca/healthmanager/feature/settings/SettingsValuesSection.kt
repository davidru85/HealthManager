package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmCard
import com.ruizurraca.healthmanager.core.designsystem.HmGroupPosition
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmGroupPosition
import com.ruizurraca.healthmanager.core.designsystem.shape
import com.ruizurraca.healthmanager.core.model.UnitSystem

/**
 * DESIGN §6.2 splits the choices by section: the frequency belongs to Sync, the units to Data. The
 * blocks are separate so the screen can place each in its own card, and [SettingsValuesSection] is
 * both together, which is what the tests and previews use.
 */
@Composable
fun SettingsValuesSection(
    values: SettingsValues,
    onFrequency: (FrequencyChoice) -> Unit,
    onUnits: (UnitSystem?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsFrequencyBlock(values = values, onFrequency = onFrequency)
        SettingsUnitsBlock(values = values, onUnits = onUnits)
    }
}

/**
 * DESIGN §14.7: the frequency is its own section now, so the eyebrow comes from the screen and this
 * block draws only the disabled caption (when it applies) and its group of four rows.
 */
@Composable
fun SettingsFrequencyBlock(
    values: SettingsValues,
    onFrequency: (FrequencyChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (!values.syncChoicesEnabled) {
            Text(
                text = stringResource(R.string.settings_frequency_disabled),
                style = HmType.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FrequencyChoice.entries.forEachIndexed { index, choice ->
            ChoiceRow(
                label = stringResource(choice.labelRes()),
                selected = values.frequency == choice,
                enabled = values.syncChoicesEnabled,
                tag = "settings.frequency.${choice.name}",
                onSelect = { onFrequency(choice) },
                position = hmGroupPosition(index, FrequencyChoice.entries.size),
            )
        }
    }
}

@Composable
fun SettingsUnitsBlock(
    values: SettingsValues,
    onUnits: (UnitSystem?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(text = stringResource(R.string.settings_units), style = HmType.cardLabel)
        UnitChoice.entries.forEachIndexed { index, choice ->
            ChoiceRow(
                label = stringResource(choice.labelRes()),
                selected = values.units == choice.unit,
                enabled = true,
                tag = "settings.units.${choice.name}",
                onSelect = { onUnits(choice.unit) },
                position = hmGroupPosition(index, UnitChoice.entries.size),
            )
        }
    }
}

/** System default is `null`, not a fourth enum value: the resolver owns the resolution. */
private enum class UnitChoice(
    val unit: UnitSystem?,
) {
    SYSTEM(null),
    METRIC(UnitSystem.METRIC),
    IMPERIAL(UnitSystem.IMPERIAL),
    ;

    @Composable
    fun labelRes(): Int =
        when (this) {
            SYSTEM -> R.string.settings_units_system
            METRIC -> R.string.settings_units_metric
            IMPERIAL -> R.string.settings_units_imperial
        }
}

/** DESIGN §14.7: a radio row is a grouped `HmCard`, `cardPadding` across and `halfStep` down. */
@Composable
private fun ChoiceRow(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    tag: String,
    onSelect: () -> Unit,
    position: HmGroupPosition,
) {
    HmCard(
        shape = position.shape(),
        contentPadding = PaddingValues(horizontal = HmSpacing.cardPadding, vertical = HmSpacing.halfStep),
        tag = "settings.choice.card.$tag",
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    // At least 48 dp and selectable over the whole row, announced as a radio button: a tap
                    // anywhere works and a screen reader knows it is one choice of a group (DESIGN §6.2).
                    .defaultMinSize(minHeight = HmShape.minTouchTarget)
                    .testTag(tag)
                    .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = selected, onClick = null, enabled = enabled)
            Text(
                text = label,
                // DESIGN §14.2: the selected choice is emphasized, the others stay the plain body.
                style = if (selected) MaterialTheme.typography.bodyLargeEmphasized else HmType.body,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = HmSpacing.cardGap),
            )
        }
    }
}

private fun FrequencyChoice.labelRes(): Int =
    when (this) {
        FrequencyChoice.FIFTEEN -> R.string.settings_frequency_15
        FrequencyChoice.ONE_HOUR -> R.string.settings_frequency_1h
        FrequencyChoice.TWO_HOURS -> R.string.settings_frequency_2h
        FrequencyChoice.FOUR_HOURS -> R.string.settings_frequency_4h
    }

@Preview(name = "Values light", showBackground = true)
@Composable
private fun SettingsValuesSectionPreview() {
    HmTheme(darkTheme = false) {
        SettingsValuesSection(
            values =
                SettingsValues(
                    frequency = FrequencyChoice.FOUR_HOURS,
                    units = null,
                    syncChoicesEnabled = true,
                ),
            onFrequency = {},
            onUnits = {},
        )
    }
}

@Preview(name = "Values dark", showBackground = true)
@Composable
private fun SettingsValuesSectionDarkPreview() {
    HmTheme(darkTheme = true) {
        SettingsValuesSection(
            values =
                SettingsValues(
                    frequency = FrequencyChoice.FIFTEEN,
                    units = UnitSystem.METRIC,
                    syncChoicesEnabled = false,
                ),
            onFrequency = {},
            onUnits = {},
        )
    }
}
