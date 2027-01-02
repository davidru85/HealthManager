package com.ruizurraca.healthmanager.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.ruizurraca.healthmanager.core.domain.DomainConstants
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.UnitSystem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SettingsRepositoryImplTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun repository(
        scope: CoroutineScope,
        file: File,
    ): SettingsRepositoryImpl {
        val store: DataStore<Preferences> = PreferenceDataStoreFactory.create(scope = scope) { file }
        return SettingsRepositoryImpl(store)
    }

    @Test
    fun `given nothing stored when the sync interval is read then it is one hour`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val repository = repository(scope, folder.newFile("one-hour.preferences_pb"))

            val settings = repository.settings.first()

            assertEquals(Duration.ofHours(1), settings.syncInterval)
            scope.cancel()
        }

    @Test
    fun `given the domain default when the DataStore default is read then they are the same value`() {
        // POT-001: the DataStore literal and the domain constant carried different values with nothing
        // comparing them, which is how the 1-hour requirement and the 4-hour build drifted apart.
        assertEquals(
            DomainConstants.DEFAULT_SYNC_INTERVAL.toMinutes(),
            SettingsKeys.DEFAULT_SYNC_INTERVAL_MINUTES,
        )
    }

    @Test
    fun `given one hour stored when the sync interval is read then the stored choice is kept`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val repository = repository(scope, folder.newFile("kept.preferences_pb"))

            repository.setSyncInterval(Duration.ofHours(1))

            assertEquals(Duration.ofHours(1), repository.settings.first().syncInterval)
            scope.cancel()
        }

    @Test
    fun `given no stored value then the defaults are read`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val repository = repository(scope, folder.newFile("defaults.preferences_pb"))

            val settings = repository.settings.first()

            assertEquals(Duration.ofHours(1), settings.syncInterval)
            assertEquals(false, settings.onboardingCompleted)
            assertEquals(emptySet(), settings.pendingRevocationPrompts)
            assertNull(settings.unitsOverride)
            scope.cancel()
        }

    @Test
    fun `given each setter then the value round-trips`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val repository = repository(scope, folder.newFile("roundtrip.preferences_pb"))

            repository.setSyncInterval(Duration.ofHours(2))
            repository.setOnboardingCompleted(true)
            repository.addPendingRevocationPrompt(HealthDataType.SLEEP)
            repository.setUnitsOverride(UnitSystem.IMPERIAL)
            repository.setLastReminderAt(java.time.Instant.ofEpochMilli(1_000))

            val settings = repository.settings.first()
            assertEquals(Duration.ofHours(2), settings.syncInterval)
            assertTrue(settings.onboardingCompleted)
            assertEquals(setOf(HealthDataType.SLEEP), settings.pendingRevocationPrompts)
            assertEquals(UnitSystem.IMPERIAL, settings.unitsOverride)
            assertEquals(1_000, settings.lastReminderAt?.toEpochMilli())
            scope.cancel()
        }

    @Test
    fun `given an interval below fifteen minutes then it throws and keeps the stored value`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val repository = repository(scope, folder.newFile("min.preferences_pb"))

            assertFailsWith<IllegalArgumentException> { repository.setSyncInterval(Duration.ofMinutes(14)) }

            assertEquals(Duration.ofHours(1), repository.settings.first().syncInterval)
            scope.cancel()
        }

    @Test
    fun `given the same prompt added twice then it is idempotent`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val repository = repository(scope, folder.newFile("prompt.preferences_pb"))

            repository.addPendingRevocationPrompt(HealthDataType.STEPS)
            repository.addPendingRevocationPrompt(HealthDataType.STEPS)

            assertEquals(setOf(HealthDataType.STEPS), repository.settings.first().pendingRevocationPrompts)
            scope.cancel()
        }

    @Test
    fun `given resetToDefaults then every value is default and the legacy flag stays done`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val repository = repository(scope, folder.newFile("reset.preferences_pb"))
            repository.setSyncInterval(Duration.ofHours(2))
            repository.setOnboardingCompleted(true)
            repository.setDone()

            repository.resetToDefaults()

            val settings = repository.settings.first()
            assertEquals(Duration.ofHours(1), settings.syncInterval)
            assertEquals(false, settings.onboardingCompleted)
            assertTrue(repository.isDone())
            scope.cancel()
        }

    @Test
    fun `given two collectors then both see the update`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val repository = repository(scope, folder.newFile("collectors.preferences_pb"))

            val first = repository.settings.first()
            repository.setSyncInterval(Duration.ofHours(2))
            val second = repository.settings.first()

            assertEquals(Duration.ofHours(1), first.syncInterval)
            assertEquals(Duration.ofHours(2), second.syncInterval)
            scope.cancel()
        }
}
