package com.ruizurraca.healthmanager.core.data.repository

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.data.sync.EngineTestRig
import com.ruizurraca.healthmanager.core.data.sync.SyncLogger
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HistoryDepth
import com.ruizurraca.healthmanager.core.model.LoadOlderState
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHealthAccessRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHistoryDepthStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals

/**
 * ADR-032 from the list's footer: one state per type from the decision table, and a press that widens
 * only that type's import.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryRepositoryImplTest {
    private fun rig(): EngineTestRig = EngineTestRig(clock = FakeClock(TestDates.NOW))

    private fun repository(
        rig: EngineTestRig,
        depths: FakeHistoryDepthStore,
        access: FakeHealthAccessRepository,
        scope: CoroutineScope,
    ) = HistoryRepositoryImpl(
        depths = depths,
        settle = HistorySettle(depths, SyncStateStore(rig.databaseAccess)),
        coordinator = coordinator(rig),
        healthAccess = access,
        scope = scope,
        logger = SyncLogger { },
    )

    /** A real coordinator over a runner that records its runs and imports whatever the depth asks. */
    private fun coordinator(rig: EngineTestRig): com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator =
        com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator(
            runner = { trigger, _ ->
                runs += 1
                com.ruizurraca.healthmanager.core.model.SyncReport(
                    trigger = trigger,
                    startedAt = rig.clock.instant(),
                    finishedAt = rig.clock.instant(),
                    results = emptyMap(),
                )
            },
            clock = rig.clock,
            throttleWindow = java.time.Duration.ofMinutes(5),
            lastRunAtEpochMs = { null },
        )

    private var runs = 0

    private fun granted(history: Boolean = true) =
        com.ruizurraca.healthmanager.core.model.PermissionState(
            grantedTypes = setOf(HealthDataType.STEPS),
            backgroundGranted = false,
            historyGranted = history,
            backgroundFeatureAvailable = true,
            historyFeatureAvailable = true,
        )

    @Test
    fun `given the history feature unavailable then the footer is hidden`() =
        runTest {
            rig().use { rig ->
                val access =
                    FakeHealthAccessRepository().apply {
                        setPermissionState(granted().copy(historyFeatureAvailable = false))
                    }
                val repository =
                    repository(rig, FakeHistoryDepthStore(), access, TestScope(StandardTestDispatcher(testScheduler)))

                repository.observeLoadOlder(HealthDataType.STEPS).test {
                    assertEquals(LoadOlderState.HIDDEN, awaitItem())
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

    @Test
    fun `given a year loaded then the footer is hidden`() =
        runTest {
            rig().use { rig ->
                val depths = FakeHistoryDepthStore()
                depths.setLoaded(HealthDataType.STEPS, HistoryDepth.ONE_YEAR)
                val repository =
                    repository(
                        rig,
                        depths,
                        FakeHealthAccessRepository().apply {
                            setPermissionState(granted())
                        },
                        TestScope(StandardTestDispatcher(testScheduler)),
                    )

                repository.observeLoadOlder(HealthDataType.STEPS).test {
                    assertEquals(LoadOlderState.HIDDEN, awaitItem())
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

    @Test
    fun `given history not granted and not declined then the footer asks for access`() =
        runTest {
            rig().use { rig ->
                val repository =
                    repository(
                        rig,
                        FakeHistoryDepthStore(),
                        FakeHealthAccessRepository().apply {
                            setPermissionState(granted(history = false))
                        },
                        TestScope(StandardTestDispatcher(testScheduler)),
                    )

                repository.observeLoadOlder(HealthDataType.STEPS).test {
                    assertEquals(LoadOlderState.NEEDS_ACCESS, awaitItem())
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

    @Test
    fun `given history not granted and declined then the footer is hidden`() =
        runTest {
            rig().use { rig ->
                val depths = FakeHistoryDepthStore().apply { setAccessDeclined() }
                val repository =
                    repository(
                        rig,
                        depths,
                        FakeHealthAccessRepository().apply {
                            setPermissionState(granted(history = false))
                        },
                        TestScope(StandardTestDispatcher(testScheduler)),
                    )

                repository.observeLoadOlder(HealthDataType.STEPS).test {
                    assertEquals(LoadOlderState.HIDDEN, awaitItem())
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

    @Test
    fun `given a load running then the footer spins`() =
        runTest {
            rig().use { rig ->
                val repository =
                    repository(
                        rig,
                        FakeHistoryDepthStore(),
                        FakeHealthAccessRepository().apply {
                            setPermissionState(granted())
                        },
                        CoroutineScope(StandardTestDispatcher(testScheduler)),
                    )

                repository.observeLoadOlder(HealthDataType.STEPS).test {
                    assertEquals(LoadOlderState.AVAILABLE, awaitItem())
                    repository.loadOlder(HealthDataType.STEPS)
                    // The state while the load runs is all this test owns; the work itself continues
                    // in the application scope and the next test covers its outcome.
                    assertEquals(LoadOlderState.LOADING, awaitItem())
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

    @Test
    fun `given access and a next depth then the footer offers it`() =
        runTest {
            rig().use { rig ->
                val repository =
                    repository(
                        rig,
                        FakeHistoryDepthStore(),
                        FakeHealthAccessRepository().apply {
                            setPermissionState(granted())
                        },
                        TestScope(StandardTestDispatcher(testScheduler)),
                    )

                repository.observeLoadOlder(HealthDataType.STEPS).test {
                    assertEquals(LoadOlderState.AVAILABLE, awaitItem())
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

    @Test
    fun `given thirty days when load older then that type asks for three months and no other type is widened`() =
        runTest {
            rig().use { rig ->
                val depths = FakeHistoryDepthStore()
                val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
                val repository =
                    repository(rig, depths, FakeHealthAccessRepository().apply { setPermissionState(granted()) }, scope)

                repository.loadOlder(HealthDataType.STEPS)
                advanceUntilIdle()

                assertEquals(HistoryDepth.THREE_MONTHS, depths.get(HealthDataType.STEPS).requested)
                assertEquals(HistoryDepth.THIRTY_DAYS, depths.get(HealthDataType.SLEEP).requested)
                scope.cancel()
            }
        }

    @Test
    fun `given access granted after the dialog then three months are requested`() =
        runTest {
            rig().use { rig ->
                val depths = FakeHistoryDepthStore()
                val access = FakeHealthAccessRepository().apply { setPermissionState(granted(history = false)) }
                val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
                val repository = repository(rig, depths, access, scope)

                access.setPermissionState(granted(history = true))
                repository.onAccessResult(HealthDataType.STEPS)
                advanceUntilIdle()

                assertEquals(HistoryDepth.THREE_MONTHS, depths.get(HealthDataType.STEPS).requested)
                scope.cancel()
            }
        }

    @Test
    fun `given access denied then the flag is set and nothing is requested`() =
        runTest {
            rig().use { rig ->
                val depths = FakeHistoryDepthStore()
                val access = FakeHealthAccessRepository().apply { setPermissionState(granted(history = false)) }
                val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
                val repository = repository(rig, depths, access, scope)

                repository.onAccessResult(HealthDataType.STEPS)
                advanceUntilIdle()

                assertEquals(true, depths.declined.value)
                assertEquals(HistoryDepth.THIRTY_DAYS, depths.get(HealthDataType.STEPS).requested)
                scope.cancel()
            }
        }

    @Test
    fun `given access denied before and granted later then the footer returns`() =
        runTest {
            rig().use { rig ->
                val depths = FakeHistoryDepthStore().apply { setAccessDeclined() }
                val access = FakeHealthAccessRepository().apply { setPermissionState(granted(history = false)) }
                val repository = repository(rig, depths, access, TestScope(StandardTestDispatcher(testScheduler)))

                access.setPermissionState(granted(history = true))

                repository.observeLoadOlder(HealthDataType.STEPS).test {
                    // A grant made later in Settings brings the button back, the flag notwithstanding.
                    assertEquals(LoadOlderState.AVAILABLE, awaitItem())
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }
}
