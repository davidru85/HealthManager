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
import kotlin.test.Test
import kotlin.test.assertEquals

/** ADR-030's per-type flag: a set that round-trips and that the wipe's reset clears. */
class FullHistoryPreferencesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun dataStore(
        scope: CoroutineScope,
        file: File,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(scope = scope) { file }

    @Test
    fun `given no request then no type is flagged`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val store = dataStore(scope, folder.newFile("nohist.preferences_pb"))

            assertEquals(emptySet(), FullHistoryPreferences(store).fullHistoryTypes())
            scope.cancel()
        }

    @Test
    fun `given two requests then both types are flagged`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val store = dataStore(scope, folder.newFile("twohist.preferences_pb"))

            FullHistoryPreferences(store).addFullHistoryType(HealthDataType.STEPS)
            FullHistoryPreferences(store).addFullHistoryType(HealthDataType.WEIGHT)

            assertEquals(
                setOf(HealthDataType.STEPS, HealthDataType.WEIGHT),
                FullHistoryPreferences(store).fullHistoryTypes(),
            )
            scope.cancel()
        }

    @Test
    fun `given a removed type then only the other stays`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val store = dataStore(scope, folder.newFile("removedhist.preferences_pb"))

            FullHistoryPreferences(store).addFullHistoryType(HealthDataType.STEPS)
            FullHistoryPreferences(store).addFullHistoryType(HealthDataType.WEIGHT)
            FullHistoryPreferences(store).removeFullHistoryType(HealthDataType.STEPS)

            assertEquals(setOf(HealthDataType.WEIGHT), FullHistoryPreferences(store).fullHistoryTypes())
            scope.cancel()
        }

    @Test
    fun `given resetToDefaults then no type is flagged`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val store = dataStore(scope, folder.newFile("resethist.preferences_pb"))

            FullHistoryPreferences(store).addFullHistoryType(HealthDataType.STEPS)
            SettingsRepositoryImpl(store).resetToDefaults()

            assertEquals(emptySet(), FullHistoryPreferences(store).fullHistoryTypes())
            scope.cancel()
        }
}
