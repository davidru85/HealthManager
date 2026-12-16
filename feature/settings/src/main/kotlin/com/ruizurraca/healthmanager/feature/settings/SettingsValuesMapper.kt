package com.ruizurraca.healthmanager.feature.settings

import com.ruizurraca.healthmanager.core.model.AppSettings
import java.time.Duration

/**
 * Maps the stored settings to the choices the screen can show.
 *
 * A stored value that is not one of the offered choices is matched to the closest lower choice
 * rather than silently changed: the UI must display what is stored, and only a user action writes.
 */
class SettingsValuesMapper {
    fun map(
        settings: AppSettings,
        syncChoicesEnabled: Boolean,
        historyChoicesEnabled: Boolean,
    ): SettingsValues =
        SettingsValues(
            frequency = frequencyOf(settings.syncInterval),
            history = historyOf(settings.historyRange),
            units = settings.unitsOverride,
            syncChoicesEnabled = syncChoicesEnabled,
            historyChoicesEnabled = historyChoicesEnabled,
        )

    /** The exact choice when it is one; otherwise the greatest choice not above the stored value. */
    private fun frequencyOf(interval: Duration): FrequencyChoice {
        val minutes = interval.toMinutes()
        return FrequencyChoice.entries.lastOrNull { it.minutes <= minutes } ?: FrequencyChoice.FIFTEEN
    }

    private fun historyOf(range: Duration): HistoryChoice {
        val days = range.toDays()
        return HistoryChoice.entries.lastOrNull { it.days <= days } ?: HistoryChoice.THIRTY
    }
}
