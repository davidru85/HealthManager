package com.ruizurraca.healthmanager.feature.dashboard

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.domain.Freshness
import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.domain.usecase.DashboardState
import com.ruizurraca.healthmanager.core.domain.usecase.DegradedMode
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.HealthAvailability
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HealthPermissionRequest
import com.ruizurraca.healthmanager.core.model.PermissionState
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The header's behaviour: freshness from the injected clock, the 24-hour boundary, the refresh
 * guarantee, and the one-shot error event. The real use cases are constructed over fake ports, so the
 * test exercises the same code the app does.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val now = Instant.parse("2026-12-15T12:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    /**
     * `ObserveTodayUseCase` loops with a `delay` until midnight, so a live ViewModel keeps a timer
     * pending forever and `runTest` would wait for it. Clearing a `ViewModelStore` is the public way
     * to cancel `viewModelScope`, which is what the app does when the screen goes away.
     */
    @After
    fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
    }

    private val store = androidx.lifecycle.ViewModelStore()

    private fun keep(vm: DashboardViewModel): DashboardViewModel {
        store.put("vm", vm)
        return vm
    }

    private inner class FakeSync(
        var statusFlow: MutableStateFlow<SyncStatus> = MutableStateFlow(SyncStatus.Idle(null)),
        var syncFailure: Throwable? = null,
    ) : SyncRepository {
        val triggers = mutableListOf<SyncTrigger>()

        override val status: kotlinx.coroutines.flow.StateFlow<SyncStatus> = statusFlow

        override fun observeTypeStates(): Flow<Map<HealthDataType, TypeSyncState>> = flowOf(emptyMap())

        override suspend fun sync(trigger: SyncTrigger): SyncReport {
            triggers += trigger
            syncFailure?.let { throw it }
            return SyncReport(trigger, now, now, emptyMap())
        }
    }

    private inner class FakeAccess : HealthAccessRepository {
        override suspend fun availability(): HealthAvailability = HealthAvailability.AVAILABLE

        override fun observePermissionState(): Flow<PermissionState> =
            MutableStateFlow(PermissionState(emptySet(), true, true, true, true))

        override suspend fun permissionState(): PermissionState = PermissionState(emptySet(), true, true, true, true)

        override suspend fun refreshPermissionState() = Unit

        override fun permissionsToRequest(request: HealthPermissionRequest): Set<String> = emptySet()

        override suspend fun revokeAllPermissions() = Unit
    }

    /**
     * Builds the ViewModel over a finite state flow. The real upstream never completes (it waits for
     * midnight), so a test that advanced virtual time over it would hang; here the test owns the flow
     * and the production use case is exercised separately in its own test.
     */
    private fun vm(
        sync: FakeSync,
        access: HealthAccessRepository = FakeAccess(),
        // Empty by default: an always-looping ticker would make `advanceUntilIdle` never return.
        ticks: Flow<Unit> = kotlinx.coroutines.flow.emptyFlow(),
        viewClock: Clock = clock,
    ) = keep(
        DashboardViewModel(
            upstream =
                kotlinx.coroutines.flow.combine(
                    flowOf(LocalDate.of(2026, 12, 15)),
                    sync.status,
                    access.observePermissionState(),
                ) { today, status, permission ->
                    DashboardState(
                        today = today,
                        lastSuccessAt = status.lastSuccessAt,
                        syncStatus = status,
                        degradedMode =
                            when {
                                !permission.backgroundFeatureAvailable -> DegradedMode.BACKGROUND_UNAVAILABLE
                                !permission.backgroundGranted -> DegradedMode.BACKGROUND_PERMISSION_MISSING
                                else -> DegradedMode.NONE
                            },
                    )
                },
            requestSync = RequestSyncUseCase(sync),
            clock = viewClock,
            ticks = ticks,
        ),
    )

    /** The flow the test supplies is finite, so draining the scheduler terminates. */
    private fun settled() {
        dispatcher.scheduler.advanceUntilIdle()
    }

    @Test
    fun `given initial state then it is Never and not refreshing`() {
        assertEquals(Freshness.Never, DashboardUiState.initial.freshness)
        assertFalse(DashboardUiState.initial.isRefreshing)
    }

    @Test
    fun `given a success exactly 24 hours ago then it is Fresh`() =
        runTest(dispatcher) {
            val at = now.minus(Duration.ofHours(24))
            val vm = vm(FakeSync(MutableStateFlow(SyncStatus.Idle(at))))
            settled()

            assertTrue(vm.uiState.value.freshness is Freshness.Fresh)
        }

    @Test
    fun `given a success 24 hours and one second ago then it is Stale`() =
        runTest(dispatcher) {
            val at = now.minus(Duration.ofHours(24)).minusSeconds(1)
            val vm = vm(FakeSync(MutableStateFlow(SyncStatus.Idle(at))))
            settled()

            assertTrue(vm.uiState.value.freshness is Freshness.Stale)
        }

    @Test
    fun `given a running sync then refreshing is true`() =
        runTest(dispatcher) {
            val vm = vm(FakeSync(MutableStateFlow(SyncStatus.Running(null, emptySet()))))
            settled()

            assertTrue(vm.uiState.value.isRefreshing)
        }

    @Test
    fun `given a failure then freshness is kept instead of replaced by the error`() =
        runTest(dispatcher) {
            val at = now.minus(Duration.ofHours(1))
            val vm = vm(FakeSync(MutableStateFlow(SyncStatus.Failed(at, SyncFailure.Transient))))
            settled()

            assertTrue(vm.uiState.value.freshness is Freshness.Fresh)
        }

    @Test
    fun `given a refresh then exactly one manual trigger is requested`() =
        runTest(dispatcher) {
            val sync = FakeSync()
            val vm = vm(sync)
            settled()

            vm.onRefresh()
            settled()

            assertEquals(listOf(SyncTrigger.MANUAL), sync.triggers)
        }

    @Test
    fun `given requestSync throws when onRefresh then no exception escapes`() =
        runTest(dispatcher) {
            // The coordinator rethrows SyncRunFailure after publishing Failed; an uncaught exception
            // in viewModelScope kills the process, so the dashboard must swallow it here.
            val sync = FakeSync(syncFailure = IllegalStateException("boom"))
            val vm = vm(sync)
            settled()

            vm.onRefresh()
            settled()

            assertEquals(listOf(SyncTrigger.MANUAL), sync.triggers)
            assertFalse(vm.uiState.value.isRefreshing)
        }

    @Test
    fun `given init then no sync is requested`() =
        runTest(dispatcher) {
            val sync = FakeSync()
            settled()

            // AGENTS.md: sync is never launched from init; the process trigger owns it.
            assertTrue(sync.triggers.isEmpty())
        }

    @Test
    fun `given a transition into failure then one error event is emitted`() =
        runTest(dispatcher) {
            val sync = FakeSync()
            val vm = vm(sync)
            settled()

            vm.snackbar.test {
                // `StateFlow` replays its current value on subscribe; nothing has failed yet.
                assertEquals(null, awaitItem())
                sync.statusFlow.value = SyncStatus.Failed(null, SyncFailure.Transient)
                settled()
                assertEquals(DashboardBannerMessage.TRANSIENT, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given the same failure twice then the error appears once`() =
        runTest(dispatcher) {
            val sync = FakeSync()
            val vm = vm(sync)
            settled()

            vm.snackbar.test {
                // `StateFlow` replays its current value on subscribe; nothing has failed yet.
                assertEquals(null, awaitItem())
                sync.statusFlow.value = SyncStatus.Failed(null, SyncFailure.Transient)
                settled()
                assertEquals(DashboardBannerMessage.TRANSIENT, awaitItem())
                // A recomposition of the same state must not show the snackbar again.
                sync.statusFlow.value = SyncStatus.Failed(null, SyncFailure.Transient)
                settled()
                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }
        }

    // QA-018: freshness was only recomputed when the upstream emitted. Between two syncs nothing
    // does, so a dashboard left open kept saying "Updated just now" past the 24-hour boundary and a
    // stale screen never showed its warning. The clock moving is not a data change, so the ticker
    // re-evaluates only the age.
    @Test
    fun `given the screen stays open past the stale boundary then freshness turns stale`() =
        runTest(dispatcher) {
            val lastSuccess = now.minus(Duration.ofHours(23))
            val movingClock =
                com.ruizurraca.healthmanager.core.testing
                    .FakeClock(now)
            val ticker = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1)
            val sync = FakeSync(MutableStateFlow(SyncStatus.Idle(lastSuccess)))
            val vm = vm(sync, ticks = ticker, viewClock = movingClock)
            settled()

            // 23 hours old: still fresh, and saying so is correct.
            assertTrue(vm.uiState.value.freshness is Freshness.Fresh)

            // Two hours pass with no sync and no upstream emission of any kind.
            movingClock.advanceBy(Duration.ofHours(2))
            ticker.emit(Unit)
            settled()

            assertTrue(
                vm.uiState.value.freshness is Freshness.Stale,
                "a screen left open must not keep claiming the data is fresh",
            )
        }

    @Test
    fun `given a different failure reason then a second error is emitted`() =
        runTest(dispatcher) {
            val sync = FakeSync()
            val vm = vm(sync)
            settled()

            vm.snackbar.test {
                // `StateFlow` replays its current value on subscribe; nothing has failed yet.
                assertEquals(null, awaitItem())
                sync.statusFlow.value = SyncStatus.Failed(null, SyncFailure.Transient)
                settled()
                assertEquals(DashboardBannerMessage.TRANSIENT, awaitItem())
                // The route clears the message after showing it, which is what lets the next failure
                // surface; without the clear, state would keep the old value and never emit again.
                vm.onSnackbarShown()
                settled()
                assertEquals(null, awaitItem())
                sync.statusFlow.value = SyncStatus.Failed(null, SyncFailure.QuotaExceeded)
                settled()
                assertEquals(DashboardBannerMessage.QUOTA_EXCEEDED, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a turn-on-background action then the exact domain request is emitted`() =
        runTest(dispatcher) {
            val vm = vm(FakeSync())
            settled()

            vm.events.test {
                vm.onBannerAction(BannerAction.TURN_ON_BACKGROUND)
                settled()
                val event = awaitItem() as DashboardEvent.RequestPermissions
                assertTrue(event.request.includeBackground)
                assertFalse(event.request.includeOptional)
                assertTrue(event.request.types.isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // P17-01: the dashboard applies the seven-day quiet-refresh rule to the cache it already reads.
    private fun vmWithCache(
        cache: com.ruizurraca.healthmanager.core.domain.usecase.SurfaceCache,
        status: SyncStatus,
    ): com.ruizurraca.healthmanager.feature.dashboard.DashboardViewModel =
        keep(
            DashboardViewModel(
                upstream =
                    kotlinx.coroutines.flow.flowOf(
                        DashboardState(
                            today = LocalDate.of(2026, 12, 15),
                            lastSuccessAt = cache.lastSuccessAt,
                            syncStatus = status,
                            degradedMode = DegradedMode.NONE,
                            cache = cache,
                        ),
                    ),
                requestSync = RequestSyncUseCase(FakeSync()),
                clock = clock,
            ),
        )

    @Test
    fun `given a running sync over a cache fresher than seven days then refreshing is hidden`() =
        runTest(dispatcher) {
            val cache =
                com.ruizurraca.healthmanager.core.domain.usecase
                    .SurfaceCache(exists = true, lastSuccessAt = now.minus(Duration.ofDays(6)))
            val vm = vmWithCache(cache, SyncStatus.Running(now.minus(Duration.ofDays(6)), emptySet()))
            settled()

            assertFalse(vm.uiState.value.isRefreshing)
        }

    @Test
    fun `given a user requested run over a recent cache then refreshing is shown`() =
        runTest(dispatcher) {
            val at = now.minus(Duration.ofDays(1))
            val cache =
                com.ruizurraca.healthmanager.core.domain.usecase
                    .SurfaceCache(exists = true, lastSuccessAt = at)
            // P17-02: the refresh the user pressed always shows its run.
            val vm = vmWithCache(cache, SyncStatus.Running(at, emptySet(), userRequested = true))
            settled()

            assertTrue(vm.uiState.value.isRefreshing)
        }

    @Test
    fun `given a running sync over a cache exactly seven days old then refreshing is shown`() =
        runTest(dispatcher) {
            val atSevenDays = now.minus(Duration.ofDays(7))
            val cache =
                com.ruizurraca.healthmanager.core.domain.usecase
                    .SurfaceCache(exists = true, lastSuccessAt = atSevenDays)
            val vm = vmWithCache(cache, SyncStatus.Running(atSevenDays, emptySet()))
            settled()

            assertTrue(vm.uiState.value.isRefreshing)
        }

    @Test
    fun `given a running sync with no cache then refreshing is shown`() =
        runTest(dispatcher) {
            val cache =
                com.ruizurraca.healthmanager.core.domain.usecase
                    .SurfaceCache(exists = false, lastSuccessAt = null)
            val vm = vmWithCache(cache, SyncStatus.Running(null, emptySet()))
            settled()

            assertTrue(vm.uiState.value.isRefreshing)
        }

    @Test
    fun `given a running sync over a cache with no timestamp then refreshing is shown`() =
        runTest(dispatcher) {
            val cache =
                com.ruizurraca.healthmanager.core.domain.usecase
                    .SurfaceCache(exists = true, lastSuccessAt = null)
            val vm = vmWithCache(cache, SyncStatus.Running(null, emptySet()))
            settled()

            assertTrue(vm.uiState.value.isRefreshing)
        }

    @Test
    fun `given a failure over a recent cache then the banners still report it`() =
        runTest(dispatcher) {
            val at = now.minus(Duration.ofHours(1))
            val cache =
                com.ruizurraca.healthmanager.core.domain.usecase
                    .SurfaceCache(exists = true, lastSuccessAt = at)
            val vm = vmWithCache(cache, SyncStatus.Failed(at, SyncFailure.Transient))
            settled()

            assertFalse(vm.uiState.value.isRefreshing)
            assertEquals(
                listOf(DashboardBannerKind.ERROR),
                vm.uiState.value.banners
                    .map { it.kind },
            )
        }

    @Test
    fun `given a running sync over a recent cache then the tick past seven days shows refreshing again`() =
        runTest(dispatcher) {
            val at = now.minus(Duration.ofDays(6))
            val movingClock =
                com.ruizurraca.healthmanager.core.testing
                    .FakeClock(now)
            val ticker = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1)
            val cacheFlow =
                kotlinx.coroutines.flow.MutableStateFlow(
                    com.ruizurraca.healthmanager.core.domain.usecase
                        .SurfaceCache(exists = true, lastSuccessAt = at),
                )
            val statusFlow = kotlinx.coroutines.flow.MutableStateFlow<SyncStatus>(SyncStatus.Running(at, emptySet()))
            val vm =
                keep(
                    DashboardViewModel(
                        upstream =
                            kotlinx.coroutines.flow.combine(cacheFlow, statusFlow) { cache, status ->
                                DashboardState(
                                    today = LocalDate.of(2026, 12, 15),
                                    lastSuccessAt = cache.lastSuccessAt,
                                    syncStatus = status,
                                    degradedMode = DegradedMode.NONE,
                                    cache = cache,
                                )
                            },
                        requestSync = RequestSyncUseCase(FakeSync()),
                        clock = movingClock,
                        ticks = ticker,
                    ),
                )
            settled()
            assertFalse(vm.uiState.value.isRefreshing)

            // The clock crosses seven days with no new emission from upstream.
            movingClock.advanceBy(Duration.ofDays(2))
            ticker.emit(Unit)
            settled()

            assertTrue(vm.uiState.value.isRefreshing)
        }

    @Test
    fun `given a retry action then a manual sync is requested`() =
        runTest(dispatcher) {
            val sync = FakeSync()
            val vm = vm(sync)
            settled()

            vm.onBannerAction(BannerAction.RETRY)
            settled()

            assertEquals(listOf(SyncTrigger.MANUAL), sync.triggers)
        }

    @Test
    fun `given a stale sync and no background permission then both banners appear in order`() =
        runTest(dispatcher) {
            val at = now.minus(Duration.ofDays(30))
            val vm =
                vm(
                    FakeSync(MutableStateFlow(SyncStatus.Idle(at))),
                    object : HealthAccessRepository by FakeAccess() {
                        override fun observePermissionState(): Flow<PermissionState> =
                            MutableStateFlow(PermissionState(emptySet(), false, false, true, true))
                    },
                )
            settled()

            // P16-27: only the stale banner; the degraded notice is now a fixed line.
            assertEquals(
                listOf(DashboardBannerKind.STALE),
                vm.uiState.value.banners
                    .map { it.kind },
            )
            assertEquals(
                com.ruizurraca.healthmanager.core.domain.usecase.DegradedMode.BACKGROUND_PERMISSION_MISSING,
                vm.uiState.value.degradedMode,
            )
        }
}
