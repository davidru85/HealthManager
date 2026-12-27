package com.ruizurraca.healthmanager.core.data.access

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.healthconnect.HcAvailability
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.HealthPermissions
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDailyAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDurationAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthAvailability
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HealthPermissionRequest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HealthAccessRepositoryImplTest {
    private class FakeDataSource : HealthConnectDataSource {
        var granted: Set<String> = emptySet()
        var backgroundFeature = true
        var historyFeature = true
        var availability = HcAvailability.AVAILABLE
        var revokes = 0

        override suspend fun availability() = availability

        override suspend fun grantedPermissions() = granted

        override suspend fun isBackgroundReadAvailable() = backgroundFeature

        override suspend fun isHistoryReadAvailable() = historyFeature

        override suspend fun changesToken(
            type: HealthDataType,
            recordClasses: Set<HcRecordClass>,
        ) = "token"

        override suspend fun changes(
            type: HealthDataType,
            token: String,
        ) = HcChangesPage(emptyList(), emptyList(), token, hasMore = false, tokenExpired = false)

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ) = HcRecordsPage(emptyList(), null)

        override suspend fun aggregateDaily(
            type: HealthDataType,
            days: ClosedRange<LocalDate>,
            recordClasses: Set<HcRecordClass>,
        ): List<HcDailyAggregate> = emptyList()

        override suspend fun aggregateHourly(
            type: HealthDataType,
            start: LocalDateTime,
            endExclusive: LocalDateTime,
            recordClasses: Set<HcRecordClass>,
        ): List<HcDurationAggregate> = emptyList()

        override suspend fun revokeAllPermissions() {
            revokes += 1
        }
    }

    private val dataSource = FakeDataSource()
    private val settings =
        com.ruizurraca.healthmanager.core.data.settings
            .SettingsRepositoryImpl(store())
    private val repository = HealthAccessRepositoryImpl(dataSource, settings)

    private fun store(): androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences> =
        object : androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences> {
            private val state =
                kotlinx.coroutines.flow.MutableStateFlow(
                    androidx.datastore.preferences.core
                        .emptyPreferences(),
                )

            override val data: kotlinx.coroutines.flow.Flow<androidx.datastore.preferences.core.Preferences> = state

            override suspend fun updateData(
                transform: suspend (
                    t: androidx.datastore.preferences.core.Preferences,
                ) -> androidx.datastore.preferences.core.Preferences,
            ): androidx.datastore.preferences.core.Preferences {
                val next = transform(state.value)
                state.value = next
                return next
            }
        }

    @Test
    fun `given no snapshot yet then the first collection seeds itself and emits`() =
        runTest {
            // The device already holds a grant before anything subscribes: the cold-start case the
            // defect broke, where the flow emitted nothing and the periodic work was never scheduled.
            dataSource.granted = setOf(HealthPermissions.required(HealthDataType.STEPS).single())

            repository.observePermissionState().test {
                assertEquals(setOf(HealthDataType.STEPS), awaitItem().grantedTypes)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a snapshot when asking twice then it is cached`() =
        runTest {
            dataSource.granted = setOf(HealthPermissions.required(HealthDataType.STEPS).single())
            repository.refreshPermissionState()

            val first = repository.permissionState()
            val second = repository.permissionState()

            assertEquals(first, second)
        }

    @Test
    fun `given permissionState with no snapshot then it refreshes once`() =
        runTest {
            dataSource.granted = setOf(HealthPermissions.required(HealthDataType.STEPS).single())

            val state = repository.permissionState()

            assertEquals(setOf(HealthDataType.STEPS), state.grantedTypes)
        }

    @Test
    fun `given only required permissions then the type is granted`() =
        runTest {
            dataSource.granted = setOf(HealthPermissions.required(HealthDataType.HEART_RATE).single())

            repository.refreshPermissionState()

            assertTrue(HealthDataType.HEART_RATE in repository.permissionState().grantedTypes)
        }

    @Test
    fun `given the optional resting permission is lost then the type stays granted`() =
        runTest {
            dataSource.granted =
                setOf(
                    HealthPermissions.required(HealthDataType.HEART_RATE).single(),
                    HealthPermissions.optional(HealthDataType.HEART_RATE).single(),
                )
            repository.refreshPermissionState()
            dataSource.granted = setOf(HealthPermissions.required(HealthDataType.HEART_RATE).single())

            repository.refreshPermissionState()

            assertEquals(setOf(HealthDataType.HEART_RATE), repository.permissionState().grantedTypes)
        }

    @Test
    fun `given an initial grant of nothing then no type is revoked`() =
        runTest {
            repository.refreshPermissionState()

            assertEquals(emptySet(), repository.revokedTypes.value)
        }

    @Test
    fun `given a granted type that loses its grant then exactly that type is revoked`() =
        runTest {
            dataSource.granted =
                setOf(
                    HealthPermissions.required(HealthDataType.STEPS).single(),
                    HealthPermissions.required(HealthDataType.HEART_RATE).single(),
                )
            repository.refreshPermissionState()
            dataSource.granted = setOf(HealthPermissions.required(HealthDataType.STEPS).single())

            repository.refreshPermissionState()

            assertEquals(setOf(HealthDataType.HEART_RATE), repository.revokedTypes.value)
            // Persisted, so the question survives a restart rather than only the process.
            assertEquals(
                setOf(HealthDataType.HEART_RATE),
                settings.settings.first().pendingRevocationPrompts,
            )
        }

    @Test
    fun `given repeated refreshes then revocation is idempotent`() =
        runTest {
            dataSource.granted = setOf(HealthPermissions.required(HealthDataType.STEPS).single())
            repository.refreshPermissionState()
            dataSource.granted = emptySet()
            repository.refreshPermissionState()
            repository.refreshPermissionState()

            assertEquals(setOf(HealthDataType.STEPS), repository.revokedTypes.value)
        }

    @Test
    fun `given a partial grant then only the granted types are present`() =
        runTest {
            dataSource.granted = setOf(HealthPermissions.required(HealthDataType.STEPS).single())

            repository.refreshPermissionState()

            assertEquals(setOf(HealthDataType.STEPS), repository.permissionState().grantedTypes)
        }

    @Test
    fun `given feature flags then they are copied`() =
        runTest {
            dataSource.backgroundFeature = false
            dataSource.historyFeature = true

            repository.refreshPermissionState()

            assertFalse(repository.permissionState().backgroundFeatureAvailable)
            assertTrue(repository.permissionState().historyFeatureAvailable)
        }

    @Test
    fun `given availability then it maps to the domain`() =
        runTest {
            dataSource.availability = HcAvailability.UPDATE_REQUIRED

            assertEquals(HealthAvailability.UPDATE_REQUIRED, repository.availability())
        }

    @Test
    fun `given a request when asking for permissions then the SDK strings are returned`() {
        val permissions =
            repository.permissionsToRequest(
                HealthPermissionRequest(types = setOf(HealthDataType.STEPS), includeBackground = true),
            )

        assertTrue(HealthPermissions.required(HealthDataType.STEPS).single() in permissions)
    }

    @Test
    fun `given revokeAllPermissions then the cache is cleared`() =
        runTest {
            dataSource.granted = setOf(HealthPermissions.required(HealthDataType.STEPS).single())
            repository.refreshPermissionState()

            repository.revokeAllPermissions()

            assertEquals(1, dataSource.revokes)
            assertEquals(emptySet(), repository.revokedTypes.value)
        }

    @Test
    fun `given stored granted types and no current grant then a fresh repository still prompts`() =
        runTest {
            // Exactly the restart case: the in-memory snapshot is null, so only the persisted set
            // knows that STEPS used to be granted.
            settings.setLastGrantedTypes(setOf(HealthDataType.STEPS))
            dataSource.granted = emptySet()

            HealthAccessRepositoryImpl(dataSource, settings).refreshPermissionState()

            assertEquals(
                setOf(HealthDataType.STEPS),
                settings.settings.first().pendingRevocationPrompts,
            )
        }

    @Test
    fun `given a throwing probe on first observation then the collector survives`() =
        runTest {
            val throwing =
                object : HealthConnectDataSource by dataSource {
                    override suspend fun grantedPermissions(): Set<String> = throw java.io.IOException("binder died")
                }
            val repository = HealthAccessRepositoryImpl(throwing, settings)

            // A dead collector here stops the periodic scheduler, so the flow must not throw; it
            // waits for a snapshot instead of completing with an exception.
            val emitted =
                kotlinx.coroutines.withTimeoutOrNull(100) {
                    repository.observePermissionState().first()
                }

            assertEquals(null, emitted)
        }

    @Test
    fun `given a pending revocation prompt when the type is granted again then the prompt is cleared`() =
        runTest {
            val steps = setOf(HealthPermissions.required(HealthDataType.STEPS).single())
            dataSource.granted = steps
            repository.refreshPermissionState()
            dataSource.granted = emptySet()
            repository.refreshPermissionState()
            dataSource.granted = steps
            repository.refreshPermissionState()

            assertEquals(emptySet(), settings.settings.first().pendingRevocationPrompts)
        }

    @Test
    fun `given Health Connect unavailable when refreshing then no type looks revoked`() =
        runTest {
            // The provider was granted everything, then the service went away (an update, a disabled
            // provider). `grantedPermissions()` answers with an empty set in that state, so the
            // refresh used to read six revocations out of an outage.
            val steps = setOf(HealthPermissions.required(HealthDataType.STEPS).single())
            val weight = setOf(HealthPermissions.required(HealthDataType.WEIGHT).single())
            dataSource.granted = steps + weight
            repository.refreshPermissionState()

            dataSource.availability = HcAvailability.UNAVAILABLE
            dataSource.granted = emptySet()
            repository.refreshPermissionState()

            assertEquals(emptySet(), settings.settings.first().pendingRevocationPrompts)
            assertEquals(emptySet(), repository.revokedTypes.value)
            // The cached grants stay: the outage says nothing about what the user still allows.
            assertTrue(HealthDataType.STEPS in repository.permissionState().grantedTypes)
        }

    @Test
    fun `given Health Connect available again after an outage then the real revocation is still seen`() =
        runTest {
            val steps = setOf(HealthPermissions.required(HealthDataType.STEPS).single())
            dataSource.granted = steps
            repository.refreshPermissionState()

            dataSource.availability = HcAvailability.UNAVAILABLE
            dataSource.granted = emptySet()
            repository.refreshPermissionState()

            // The outage held the cached grant; once the service answers, the revocation is real.
            dataSource.availability = HcAvailability.AVAILABLE
            repository.refreshPermissionState()

            assertEquals(
                setOf(HealthDataType.STEPS),
                settings.settings.first().pendingRevocationPrompts,
            )
        }

    @Test
    fun `given an in-app unlink when the next launch sees no grants then nothing is asked`() =
        runTest {
            dataSource.granted = setOf(HealthPermissions.required(HealthDataType.STEPS).single())
            repository.refreshPermissionState()
            repository.revokeAllPermissions()
            // The platform still reports the grant until the process dies.
            repository.refreshPermissionState()
            dataSource.granted = emptySet()
            HealthAccessRepositoryImpl(dataSource, settings).refreshPermissionState()

            assertEquals(emptySet(), settings.settings.first().pendingRevocationPrompts)
        }

    @Test
    fun `given an unlink then isUnlinked is true until access is asked for again`() =
        runTest {
            // QA-003: the dialog promises the app stops reading. The flag is what the sync path asks;
            // before this it lived only inside the instance and no sync path consulted it.
            dataSource.granted = setOf(HealthPermissions.required(HealthDataType.STEPS).single())

            repository.revokeAllPermissions()
            assertTrue(repository.isUnlinked)

            repository.permissionsToRequest(
                HealthPermissionRequest(types = setOf(HealthDataType.STEPS)),
            )
            assertFalse(repository.isUnlinked)
        }

}
