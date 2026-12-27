package com.ruizurraca.healthmanager.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** One ISO date per type on the `settings` DataStore; a wipe or a type delete must be able to clear it. */
class RecentReadPreferencesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun store(
        scope: CoroutineScope,
        file: File,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(scope = scope) { file }

    @Test
    fun `given a date stored when read then it is returned and clear removes it`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val preferences = RecentReadPreferences(store(scope, folder.newFile("recent.preferences_pb")))
            val date = LocalDate.of(2026, 12, 15)

            preferences.setLastReadOn(HealthDataType.STEPS, date)

            assertEquals(date, preferences.lastReadOn(HealthDataType.STEPS))
            preferences.clear(HealthDataType.STEPS)
            assertNull(preferences.lastReadOn(HealthDataType.STEPS))
            scope.cancel()
        }

    @Test
    fun `given two types then each keeps its own date`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val preferences = RecentReadPreferences(store(scope, folder.newFile("per-type.preferences_pb")))

            preferences.setLastReadOn(HealthDataType.STEPS, LocalDate.of(2026, 12, 15))
            preferences.setLastReadOn(HealthDataType.SLEEP, LocalDate.of(2026, 12, 14))

            assertEquals(LocalDate.of(2026, 12, 15), preferences.lastReadOn(HealthDataType.STEPS))
            assertEquals(LocalDate.of(2026, 12, 14), preferences.lastReadOn(HealthDataType.SLEEP))
            assertNull(preferences.lastReadOn(HealthDataType.WEIGHT))
            scope.cancel()
        }
}
