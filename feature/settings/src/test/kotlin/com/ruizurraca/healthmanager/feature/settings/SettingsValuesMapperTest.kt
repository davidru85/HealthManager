package com.ruizurraca.healthmanager.feature.settings

import com.ruizurraca.healthmanager.core.model.AppSettings
import com.ruizurraca.healthmanager.core.model.UnitSystem
import org.junit.Test
import java.time.Duration
import kotlin.test.assertEquals

/** The mapper shows what is stored; it never rounds a value up into a choice the user did not pick. */
class SettingsValuesMapperTest {
    private val mapper = SettingsValuesMapper()

    private fun map(
        interval: Duration = Duration.ofHours(1),
        units: UnitSystem? = null,
        syncEnabled: Boolean = true,
    ) = mapper.map(
        AppSettings(syncInterval = interval, unitsOverride = units),
        syncChoicesEnabled = syncEnabled,
    )

    @Test
    fun `given each exact choice then it is shown as itself`() {
        FrequencyChoice.entries.forEach { choice ->
            assertEquals(choice, map(interval = Duration.ofMinutes(choice.minutes)).frequency)
        }
    }

    @Test
    fun `given a value between choices then the lower choice is shown`() {
        // Showing 2 h for a stored 90 min would claim the user chose 2 h.
        assertEquals(FrequencyChoice.ONE_HOUR, map(interval = Duration.ofMinutes(90)).frequency)
    }

    @Test
    fun `given a value below the first choice then the first choice is shown`() {
        assertEquals(FrequencyChoice.FIFTEEN, map(interval = Duration.ofMinutes(15)).frequency)
    }

    @Test
    fun `given disabled sections then the flag follows`() {
        val values = map(syncEnabled = false)

        assertEquals(false, values.syncChoicesEnabled)
    }

    @Test
    fun `given a unit override then it is passed through untouched`() {
        assertEquals(UnitSystem.IMPERIAL, map(units = UnitSystem.IMPERIAL).units)
        assertEquals(null, map(units = null).units)
    }
}
