package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.foundation.layout.Column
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
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.model.UnitSystem

/**
 * DESIGN §6.2 splits the choices by section: the frequency belongs to Sync, the history range and the
 * units to Data. The three blocks are separate so the screen can place each in its own card, and
 * [SettingsValuesSection] is the three of them together, which is what the tests and previews use.
 */
@Composable
fun SettingsValuesSection(
    values: SettingsValues,
    onFrequency: (FrequencyChoice) -> Unit,
    onHistory: (HistoryChoice) -> Unit,
    onUnits: (UnitSystem?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsFrequencyBlock(values = values, onFrequency = onFrequency)
        SettingsHistoryBlock(values = values, onHistory = onHistory)
        SettingsUnitsBlock(values = values, onUnits = onUnits)
    }
}

@Composable
fun SettingsFrequencyBlock(
    values: SettingsValues,
    onFrequency: (FrequencyChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(text = stringResource(R.string.settings_frequency), style = HmType.cardLabel)
        if (!values.syncChoicesEnabled) {
            Text(
                text = stringResource(R.string.settings_frequency_disabled),
                style = HmType.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FrequencyChoice.entries.forEach { choice ->
            ChoiceRow(
                label = stringResource(choice.labelRes()),
                selected = values.frequency == choice,
                enabled = values.syncChoicesEnabled,
                tag = "settings.frequency.${choice.name}",
                onSelect = { onFrequency(choice) },
            )
        }
    }
}

@Composable
fun SettingsHistoryBlock(
    values: SettingsValues,
    onHistory: (HistoryChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(text = stringResource(R.string.settings_history), style = HmType.cardLabel)
        // The desired value stays visible even when history access caps it in practice.
        if (!values.historyChoicesEnabled) {
            Text(
                text = stringResource(R.string.settings_history_needs_access),
                style = HmType.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HistoryChoice.entries.forEach { choice ->
            ChoiceRow(
                label = stringResource(choice.labelRes()),
                selected = values.history == choice,
                enabled = values.historyChoicesEnabled,
                tag = "settings.history.${choice.name}",
                onSelect = { onHistory(choice) },
            )
        }
        Text(
            text = stringResource(R.string.settings_history_applies_next),
            style = HmType.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
        UnitChoice.entries.forEach { choice ->
            ChoiceRow(
                label = stringResource(choice.labelRes()),
                selected = values.units == choice.unit,
                enabled = true,
                tag = "settings.units.${choice.name}",
                onSelect = { onUnits(choice.unit) },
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

@Composable
private fun ChoiceRow(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    tag: String,
    onSelect: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                // At least 48 dp and selectable over the whole row, announced as a radio button: a tap
                // anywhere works and a screen reader knows it is one choice of a group (DESIGN §6.2).
                .defaultMinSize(minHeight = HmShape.minTouchTarget)
                .testTag(tag)
                .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect)
                .padding(vertical = HmSpacing.grid),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Text(
            text = label,
            style = HmType.body,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = HmSpacing.cardGap),
        )
    }
}

private fun FrequencyChoice.labelRes(): Int =
    when (this) {
        FrequencyChoice.FIFTEEN -> R.string.settings_frequency_15
        FrequencyChoice.ONE_HOUR -> R.string.settings_frequency_1h
        FrequencyChoice.TWO_HOURS -> R.string.settings_frequency_2h
        FrequencyChoice.FOUR_HOURS -> R.string.settings_frequency_4h
    }

private fun HistoryChoice.labelRes(): Int =
    when (this) {
        HistoryChoice.THIRTY -> R.string.settings_history_30
        HistoryChoice.NINETY -> R.string.settings_history_90
        HistoryChoice.ONE_EIGHTY -> R.string.settings_history_180
        HistoryChoice.YEAR -> R.string.settings_history_365
    }

@Preview(name = "Values light", showBackground = true)
@Composable
private fun SettingsValuesSectionPreview() {
    HmTheme(darkTheme = false) {
        SettingsValuesSection(
            values =
                SettingsValues(
                    frequency = FrequencyChoice.FOUR_HOURS,
                    history = HistoryChoice.YEAR,
                    units = null,
                    syncChoicesEnabled = true,
                    historyChoicesEnabled = false,
                ),
            onFrequency = {},
            onHistory = {},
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
                    history = HistoryChoice.THIRTY,
                    units = UnitSystem.METRIC,
                    syncChoicesEnabled = false,
                    historyChoicesEnabled = true,
                ),
            onFrequency = {},
            onHistory = {},
            onUnits = {},
        )
    }
}
