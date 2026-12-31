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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

/**
 * ADR-032 from the list's footer: one state per type from the decision table, and a press that widens
 * only that type's import.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class HistoryRepositoryImplTest {
    private companion object {
        val LOAD_TIMEOUT = kotlin.time.Duration.parse("5s")
        val POLL = kotlin.time.Duration.parse("10ms")
        const val ROUNDS = 200
    }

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
    fun `given a load running then the footer spins until it finishes`() =
        // Real dispatchers and real time: the load reads Room on its own threads, so virtual time
        // cannot drive or drain it. `runTest` was the wrong tool here (its `withTimeout` is virtual),
        // and letting the load outlive `use` closed the database underneath it on CI. The load is held
        // at a gate so `LOADING` is a state, not a transient sampled across threads: without the gate
        // the flag could clear before the first read and the test failed one run in five.
        runBlocking(Dispatchers.Default) {
            rig().use { rig ->
                val gate = CompletableDeferred<Unit>()
                val depths =
                    object : FakeHistoryDepthStore() {
                        override suspend fun setRequested(
                            type: HealthDataType,
                            depth: HistoryDepth,
                        ) {
                            super.setRequested(type, depth)
                            gate.await()
                            // Only now is the request loaded, so `settle` answers and the load ends.
                            setLoaded(type, depth)
                        }
                    }
                val repository =
                    repository(
                        rig,
                        depths,
                        FakeHealthAccessRepository().apply { setPermissionState(granted()) },
                        CoroutineScope(Dispatchers.Default),
                    )

                assertEquals(LoadOlderState.AVAILABLE, repository.observeLoadOlder(HealthDataType.STEPS).first())
                repository.loadOlder(HealthDataType.STEPS)
                // Held at the gate: the spinner replaces the button and stays.
                assertEquals(LoadOlderState.LOADING, repository.observeLoadOlder(HealthDataType.STEPS).first())
                gate.complete(Unit)
                // And it clears when the load is over, instead of a spinner that never ends.
                withTimeout(LOAD_TIMEOUT) {
                    while (repository.observeLoadOlder(HealthDataType.STEPS).first() != LoadOlderState.AVAILABLE) {
                        delay(POLL)
                    }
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

    @Test
    fun `given six types loaded concurrently when all jobs finish then none stays loading`() =
        runBlocking {
            rig().use { rig ->
                // Real threads on purpose: the bug is a lost update between read-modify-write pairs.
                // Both depths move together so `settle` answers without Room: this test is about the
                // `loading` set, not about the sync that a widened import would start.
                val depths =
                    object : FakeHistoryDepthStore() {
                        override suspend fun setRequested(
                            type: HealthDataType,
                            depth: HistoryDepth,
                        ) {
                            super.setRequested(type, depth)
                            setLoaded(type, depth)
                        }
                    }
                HealthDataType.entries.forEach { depths.setRequested(it, HistoryDepth.THIRTY_DAYS) }
                val access = FakeHealthAccessRepository().apply { setPermissionState(granted()) }
                val scope = CoroutineScope(Dispatchers.Default)
                val repository = repository(rig, depths, access, scope)

                try {
                    repeat(ROUNDS) {
                        withTimeout(LOAD_TIMEOUT) {
                            coroutineScope {
                                HealthDataType.entries
                                    .map { type ->
                                        async(Dispatchers.Default) { repository.loadOlder(type) }
                                    }.awaitAll()
                            }
                        }
                        withTimeout(LOAD_TIMEOUT) {
                            coroutineScope {
                                HealthDataType.entries
                                    .map { type ->
                                        async(Dispatchers.Default) {
                                            // The footer may leave LOADING only after the launched job removed
                                            // the type.
                                            withTimeout(LOAD_TIMEOUT) {
                                                repository.observeLoadOlder(type).first {
                                                    it != LoadOlderState.LOADING
                                                }
                                            }
                                        }
                                    }.awaitAll()
                            }
                        }
                    }
                } finally {
                    // A timed-out round must not leak its threads into the next test.
                    scope.cancel()
                }
            }
        }
}
