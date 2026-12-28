package com.ruizurraca.healthmanager.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HistoryDepth
import com.ruizurraca.healthmanager.core.model.HistoryDepthState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * ADR-032: the requested depth and what it has loaded live per type on the `settings` DataStore. An
 * install coming from ADR-030 has the old `full_history_types` set, and its types keep the year they
 * already imported.
 */
class HistoryDepthPreferencesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun store(
        scope: CoroutineScope,
        file: File,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(scope = scope) { file }

    @Test
    fun `given nothing stored then the depth is thirty days`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val depths = HistoryDepthPreferences(store(scope, folder.newFile("fresh.preferences_pb")))

            val state = depths.get(HealthDataType.STEPS)

            assertEquals(HistoryDepthState(HistoryDepth.THIRTY_DAYS, HistoryDepth.THIRTY_DAYS), state)
            scope.cancel()
        }

    @Test
    fun `given the old full history flag then the depth is one year`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val file = folder.newFile("legacy.preferences_pb")
            val dataStore = store(scope, file)
            dataStore.edit { it[stringSetPreferencesKey(SettingsKeys.FULL_HISTORY_TYPES)] = setOf("STEPS") }
            val depths = HistoryDepthPreferences(dataStore)

            val state = depths.get(HealthDataType.STEPS)

            assertEquals(HistoryDepthState(HistoryDepth.ONE_YEAR, HistoryDepth.ONE_YEAR), state)
            assertEquals(HistoryDepth.THIRTY_DAYS, depths.get(HealthDataType.SLEEP).requested)
            scope.cancel()
        }

    @Test
    fun `given a stored depth when set then observe emits it`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val depths = HistoryDepthPreferences(store(scope, folder.newFile("set.preferences_pb")))

            depths.setRequested(HealthDataType.STEPS, HistoryDepth.THREE_MONTHS)
            depths.setLoaded(HealthDataType.STEPS, HistoryDepth.THIRTY_DAYS)

            assertEquals(
                HistoryDepthState(HistoryDepth.THREE_MONTHS, HistoryDepth.THIRTY_DAYS),
                depths.observe(HealthDataType.STEPS).first(),
            )
            scope.cancel()
        }

    @Test
    fun `given the declined flag when set then it is observed`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val depths = HistoryDepthPreferences(store(scope, folder.newFile("declined.preferences_pb")))

            assertFalse(depths.observeAccessDeclined().first())
            depths.setAccessDeclined()
            assertTrue(depths.observeAccessDeclined().first())
            scope.cancel()
        }

    @Test
    fun `given a legacy flag when a type is cleared then both keys and the flag are gone`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val dataStore = store(scope, folder.newFile("clear.preferences_pb"))
            dataStore.edit { it[stringSetPreferencesKey(SettingsKeys.FULL_HISTORY_TYPES)] = setOf("STEPS") }
            val depths = HistoryDepthPreferences(dataStore)
            depths.setRequested(HealthDataType.STEPS, HistoryDepth.ONE_YEAR)

            depths.clear(HealthDataType.STEPS)

            assertEquals(
                HistoryDepthState(HistoryDepth.THIRTY_DAYS, HistoryDepth.THIRTY_DAYS),
                depths.get(HealthDataType.STEPS),
            )
            assertFalse(
                dataStore.data
                    .first()[stringSetPreferencesKey(SettingsKeys.FULL_HISTORY_TYPES)]
                    .orEmpty()
                    .contains("STEPS"),
            )
            scope.cancel()
        }
}
