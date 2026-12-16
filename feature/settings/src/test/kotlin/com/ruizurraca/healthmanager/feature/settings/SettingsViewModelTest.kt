package com.ruizurraca.healthmanager.feature.settings

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSyncOverviewUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.testing.MainDispatcherRule
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The manual trigger is exact: one call per accepted click, none while a run is in flight, and a
 * failure leaves the rows visible with a non-blocking error.
 */
class SettingsViewModelTest {
    @get:Rule
    val dispatcher = MainDispatcherRule()

    private val repository = FakeSyncRepository()

    private companion object {
        const val MAX_EMISSIONS = 20
    }

    /**
     * `stateIn` emits its initial value before the `combine` produces the real one, so every test
     * waits for the condition instead of guessing which item is which.
     */
    private suspend fun app.cash.turbine.ReceiveTurbine<SettingsUiState>.awaitWhere(
        predicate: (SettingsUiState) -> Boolean,
    ): SettingsUiState {
        repeat(MAX_EMISSIONS) {
            val item = awaitItem()
            if (predicate(item)) return item
        }
        error("condition not met within $MAX_EMISSIONS emissions")
    }

    private fun viewModel() =
        SettingsViewModel(
            observeOverview = ObserveSyncOverviewUseCase(repository),
            requestSync = RequestSyncUseCase(repository),
            syncRepository = repository,
            clock = Clock.fixed(TestDates.NOW, ZoneOffset.UTC),
        )

    @Test
    fun `given a click then exactly one manual sync is requested`() =
        runTest {
            val viewModel = viewModel()
            viewModel.state.test {
                awaitItem()

                viewModel.syncNow()
                advanceUntilIdle()

                assertEquals(listOf(SyncTrigger.MANUAL), repository.syncCalls)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a running sync then the button is disabled and a click does nothing`() =
        runTest {
            repository.status.value =
                SyncStatus.Running(
                    TestDates.NOW,
                    pending = setOf(com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS),
                )
            val viewModel = viewModel()

            viewModel.state.test {
                assertEquals(false, awaitWhere { !it.canSyncNow }.canSyncNow)

                viewModel.syncNow()
                advanceUntilIdle()

                // A second run on top of the first would double the Health Connect traffic.
                assertTrue(repository.syncCalls.isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a double click while the first request awaits then only one call is made`() =
        runTest {
            val viewModel = viewModel()
            viewModel.state.test {
                awaitItem()

                viewModel.syncNow()
                viewModel.syncNow()
                advanceUntilIdle()

                assertEquals(1, repository.syncCalls.size)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a failed run then rows stay and an error is shown`() =
        runTest {
            repository.failWith = IllegalStateException("boom")
            val viewModel = viewModel()

            viewModel.state.test {
                awaitItem()
                viewModel.syncNow()
                advanceUntilIdle()

                val state = awaitWhere { it.error != null }
                assertEquals(SettingsError.SYNC_FAILED, state.error)
                // The cached rows are still there: the error is non-blocking.
                assertTrue(state.rows.isNotEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given an error then dismissing clears it while rows stay`() =
        runTest {
            repository.failWith = IllegalStateException("boom")
            val viewModel = viewModel()

            viewModel.state.test {
                awaitItem()
                viewModel.syncNow()
                advanceUntilIdle()
                awaitWhere { it.error != null }

                viewModel.dismissError()
                advanceUntilIdle()

                val state = awaitWhere { it.error == null && it.rows.isNotEmpty() }
                assertNull(state.error)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a visit then no sync is launched from init`() =
        runTest {
            viewModel()
            advanceUntilIdle()

            // Opening settings must never start a sync: only the button does.
            assertTrue(repository.syncCalls.isEmpty())
        }

    @Test
    fun `given idle then the button is enabled`() =
        runTest {
            val viewModel = viewModel()

            viewModel.state.test {
                assertEquals(true, awaitWhere { it.canSyncNow }.canSyncNow)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
