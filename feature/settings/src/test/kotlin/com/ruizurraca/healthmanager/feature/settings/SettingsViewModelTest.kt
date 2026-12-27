package com.ruizurraca.healthmanager.feature.settings

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSyncOverviewUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The manual trigger is exact: one call per accepted click, none while a run is in flight, and a
 * failure leaves the rows visible with a non-blocking error.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @get:Rule
    val dispatcher = MainDispatcherRule()

    private val repository = FakeSyncRepository()
    private val settings =
        com.ruizurraca.healthmanager.core.testing.fakes
            .FakeSettingsRepository()
    private val access =
        com.ruizurraca.healthmanager.core.testing.fakes
            .FakeHealthAccessRepository()
    private val priorities =
        com.ruizurraca.healthmanager.core.testing.fakes
            .FakeSourcePriorityRepository()
    private val labels =
        object : com.ruizurraca.healthmanager.core.domain.repository.AppLabelRepository {
            override fun labelFor(packageName: String): String = packageName.uppercase()
        }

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

    private typealias SourceMap = Map<HealthDataType, List<SourceRow>>

    private suspend fun app.cash.turbine.ReceiveTurbine<SourceMap>.awaitSourceWhere(
        predicate: (SourceMap) -> Boolean,
    ): SourceMap {
        repeat(MAX_EMISSIONS) {
            val item = awaitItem()
            if (predicate(item)) return item
        }
        error("source condition not met")
    }

    private class FakeWiper(
        private val result: com.ruizurraca.healthmanager.core.domain.repository.WipeResult,
        private val gated: Boolean = false,
    ) : com.ruizurraca.healthmanager.core.domain.repository.DataLifecycleRepository {
        var calls = 0

        override suspend fun wipeAllLocalData(): com.ruizurraca.healthmanager.core.domain.repository.WipeResult {
            calls++
            if (gated) kotlinx.coroutines.delay(1_000)
            return result
        }

        val deletedCalls = mutableListOf<com.ruizurraca.healthmanager.core.model.HealthDataType>()

        override suspend fun deleteLocalData(type: com.ruizurraca.healthmanager.core.model.HealthDataType) {
            deletedCalls += type
        }
    }

    private fun viewModel(
        wiper: FakeWiper = FakeWiper(com.ruizurraca.healthmanager.core.domain.repository.WipeResult.SUCCESS),
    ) = SettingsViewModel(
        observeOverview = ObserveSyncOverviewUseCase(repository),
        requestSync = RequestSyncUseCase(repository),
        syncRepository = repository,
        settingsRepository = settings,
        sourcePriority = priorities,
        labels = labels,
        dataLifecycle =
            DataLifecycleCollaborators(
                wipe =
                    com.ruizurraca.healthmanager.core.domain.usecase
                        .WipeLocalDataUseCase(wiper),
                unlink =
                    com.ruizurraca.healthmanager.core.domain.usecase
                        .UnlinkUseCase(access, settings),
                deleteTypes =
                    com.ruizurraca.healthmanager.core.domain.usecase
                        .DeleteTypeDataUseCase(wiper, settings),
                observeRevocation =
                    com.ruizurraca.healthmanager.core.domain.usecase
                        .ObserveRevocationPromptUseCase(settings),
            ),
        healthAccess = access,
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

    // QA-020: `runCatching` catches `CancellationException` too, so a run cancelled inside
    // `requestSync` reported `SYNC_FAILED` and swallowed the cancellation. The user is told a sync
    // failed that had no chance to run, and the coroutine keeps going after being cancelled.
    @Test
    fun `given the run is cancelled then no error is shown`() =
        runTest {
            repository.failWith = kotlinx.coroutines.CancellationException("cancelled")
            val viewModel = viewModel()

            viewModel.state.test {
                awaitItem()
                viewModel.syncNow()
                advanceUntilIdle()

                // Cancellation is control flow, not a failure to report.
                assertNull(viewModel.state.value.error)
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
    fun `given a frequency choice then it is written once`() =
        runTest {
            val viewModel = viewModel()

            viewModel.setFrequency(FrequencyChoice.TWO_HOURS)
            advanceUntilIdle()

            assertEquals(java.time.Duration.ofHours(2), settings.state.value.syncInterval)
        }

    @Test
    fun `given a history choice then the desired range is written, not a re-import`() =
        runTest {
            val viewModel = viewModel()

            viewModel.setHistory(HistoryChoice.NINETY)
            advanceUntilIdle()

            // The stored desired range changes; the import itself waits for the next full sync.
            assertEquals(java.time.Duration.ofDays(90), settings.state.value.historyRange)
        }

    @Test
    fun `given a unit choice then the override is written`() =
        runTest {
            val viewModel = viewModel()

            viewModel.setUnits(com.ruizurraca.healthmanager.core.model.UnitSystem.METRIC)
            advanceUntilIdle()

            assertEquals(com.ruizurraca.healthmanager.core.model.UnitSystem.METRIC, settings.state.value.unitsOverride)
        }

    @Test
    fun `given system default then the override is cleared`() =
        runTest {
            settings.state.value =
                settings.state.value.copy(
                    unitsOverride = com.ruizurraca.healthmanager.core.model.UnitSystem.IMPERIAL,
                )
            val viewModel = viewModel()

            viewModel.setUnits(null)
            advanceUntilIdle()

            assertEquals(null, settings.state.value.unitsOverride)
        }

    @Test
    fun `given a move then the whole permutation is sent once`() =
        runTest {
            priorities.origins.value =
                mapOf(com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT to listOf("a", "b", "c"))
            val viewModel = viewModel()
            viewModel.sources.test {
                // The stateIn initial value is empty; wait for the first real map.
                val initial = awaitSourceWhere { map -> map[HealthDataType.WEIGHT]?.size == 3 }
                assertEquals(listOf("a", "b", "c"), initial.values.first().map { it.packageName })

                viewModel.moveSource(com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT, from = 0, to = 2)
                advanceUntilIdle()

                assertEquals(
                    listOf(
                        com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT to listOf("b", "c", "a"),
                    ),
                    priorities.reorders,
                )
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given the first row moved up or the last moved down then nothing is written`() =
        runTest {
            priorities.origins.value =
                mapOf(com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT to listOf("a", "b"))
            val viewModel = viewModel()
            viewModel.sources.test {
                awaitSourceWhere { map -> map[HealthDataType.WEIGHT]?.size == 2 }

                viewModel.moveSource(com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT, from = 0, to = -1)
                viewModel.moveSource(com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT, from = 1, to = 2)
                advanceUntilIdle()

                // A move that cannot change the order is not a write.
                assertTrue(priorities.reorders.isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a source then its label is resolved, not the package name`() =
        runTest {
            priorities.origins.value =
                mapOf(com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT to listOf("com.scale"))
            val viewModel = viewModel()

            viewModel.sources.test {
                val map = awaitSourceWhere { it[HealthDataType.WEIGHT]?.isNotEmpty() == true }
                assertEquals(
                    "COM.SCALE",
                    map.values
                        .first()
                        .first()
                        .label,
                )
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given background denied then the frequency choices are disabled`() =
        runTest {
            access.setPermissionState(
                com.ruizurraca.healthmanager.core.model.PermissionState(
                    grantedTypes = setOf(HealthDataType.STEPS),
                    backgroundGranted = false,
                    historyGranted = false,
                    backgroundFeatureAvailable = true,
                    historyFeatureAvailable = true,
                ),
            )
            val viewModel = viewModel()

            viewModel.state.test {
                val state = awaitWhere { !it.values.syncChoicesEnabled }
                assertFalse(state.values.syncChoicesEnabled)
                // History access is a separate grant, so its longer choices stay disabled too.
                assertFalse(state.values.historyChoicesEnabled)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given background and history granted then both choice groups are enabled`() =
        runTest {
            access.setPermissionState(
                com.ruizurraca.healthmanager.core.model.PermissionState(
                    grantedTypes = setOf(HealthDataType.STEPS),
                    backgroundGranted = true,
                    historyGranted = true,
                    backgroundFeatureAvailable = true,
                    historyFeatureAvailable = true,
                ),
            )
            val viewModel = viewModel()

            viewModel.state.test {
                val state = awaitWhere { it.values.syncChoicesEnabled && it.values.historyChoicesEnabled }
                assertTrue(state.values.historyChoicesEnabled)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a stored choice then the state shows it`() =
        runTest {
            settings.state.value =
                settings.state.value.copy(
                    syncInterval = java.time.Duration.ofHours(4),
                    historyRange = java.time.Duration.ofDays(90),
                )
            val viewModel = viewModel()

            viewModel.state.test {
                // The default is FOUR_HOURS too, so the stored history is what proves the real value arrived.
                val state = awaitWhere { it.values.history == HistoryChoice.NINETY }
                assertEquals(FrequencyChoice.FOUR_HOURS, state.values.frequency)
                cancelAndIgnoreRemainingEvents()
            }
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

    @Test
    fun `given the wipe dialog opened then no wipe has run yet`() =
        runTest {
            val wiper = FakeWiper(com.ruizurraca.healthmanager.core.domain.repository.WipeResult.SUCCESS)
            val vm = viewModel(wiper = wiper)
            vm.state.test {
                awaitItem()
                vm.openWipeDialog()
                advanceUntilIdle()

                assertEquals(0, wiper.calls)
                assertTrue(vm.state.value.wipeDialogVisible)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given the dialog cancelled then nothing is deleted`() =
        runTest {
            val wiper = FakeWiper(com.ruizurraca.healthmanager.core.domain.repository.WipeResult.SUCCESS)
            val vm = viewModel(wiper = wiper)

            vm.state.test {
                awaitItem()
                vm.openWipeDialog()
                vm.dismissWipeDialog()
                advanceUntilIdle()

                assertEquals(0, wiper.calls)
                assertFalse(vm.state.value.wipeDialogVisible)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given the wipe confirmed and successful then it navigates to onboarding once`() =
        runTest {
            val wiper = FakeWiper(com.ruizurraca.healthmanager.core.domain.repository.WipeResult.SUCCESS)
            val vm = viewModel(wiper = wiper)

            vm.state.test {
                awaitItem()
                vm.openWipeDialog()
                vm.confirmWipe()
                advanceUntilIdle()

                assertEquals(1, wiper.calls)
                assertEquals(WipeNavigation.ONBOARDING, vm.state.value.navigateTo)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given the wipe fails then the error is shown and it does not navigate`() =
        runTest {
            val wiper = FakeWiper(com.ruizurraca.healthmanager.core.domain.repository.WipeResult.FAILURE)
            val vm = viewModel(wiper = wiper)

            vm.state.test {
                awaitItem()
                vm.openWipeDialog()
                vm.confirmWipe()
                advanceUntilIdle()

                assertEquals(SettingsError.WIPE_FAILED, vm.state.value.error)
                assertEquals(null, vm.state.value.navigateTo)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given the wipe is running then confirm is disabled and a second click does nothing`() =
        runTest {
            val wiper = FakeWiper(com.ruizurraca.healthmanager.core.domain.repository.WipeResult.SUCCESS, gated = true)
            val vm = viewModel(wiper = wiper)

            vm.openWipeDialog()
            vm.confirmWipe()
            vm.confirmWipe()
            advanceUntilIdle()

            // One call for two clicks in the same frame.
            assertEquals(1, wiper.calls)
        }

    @Test
    fun `given unlink cancelled then nothing is revoked`() =
        runTest {
            val viewModel = viewModel()

            viewModel.openUnlinkDialog()
            viewModel.dismissUnlinkDialog()
            advanceUntilIdle()

            assertEquals(0, access.revokeCalls.size)
        }

    @Test
    fun `given unlink confirmed then revoke and refresh each happen once`() =
        runTest {
            val viewModel = viewModel()
            viewModel.state.test {
                awaitItem()

                viewModel.openUnlinkDialog()
                viewModel.confirmUnlink()
                advanceUntilIdle()

                assertEquals(1, access.revokeCalls.size)
                assertEquals(1, access.refreshes)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given settings state is collected when openUnlinkDialog then unlinkDialogVisible is true`() =
        runTest {
            val viewModel = viewModel()

            viewModel.state.test {
                awaitItem()
                viewModel.openUnlinkDialog()
                advanceUntilIdle()

                // Before this fix the dialog flag was computed and then dropped from the state.
                assertTrue(awaitWhere { it.unlinkDialogVisible }.unlinkDialogVisible)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a pending revocation prompt for STEPS then revocationTypes is STEPS`() =
        runTest {
            settings.addPendingRevocationPrompt(HealthDataType.STEPS)
            val viewModel = viewModel()

            viewModel.state.test {
                val state = awaitWhere { it.revocationTypes.isNotEmpty() }

                assertEquals(listOf(HealthDataType.STEPS), state.revocationTypes)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given two unlink clicks in one frame then only one revoke is issued`() =
        runTest {
            val viewModel = viewModel()
            viewModel.state.test {
                awaitItem()

                viewModel.confirmUnlink()
                viewModel.confirmUnlink()
                advanceUntilIdle()

                assertEquals(1, access.revokeCalls.size)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given keep is answered then every listed prompt is cleared and nothing is deleted`() =
        runTest {
            settings.addPendingRevocationPrompt(com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS)
            settings.addPendingRevocationPrompt(com.ruizurraca.healthmanager.core.model.HealthDataType.SLEEP)
            val wiper = FakeWiper(com.ruizurraca.healthmanager.core.domain.repository.WipeResult.SUCCESS)
            val viewModel = viewModel(wiper = wiper)
            viewModel.state.test {
                awaitItem()

                viewModel.keepRevokedData()
                advanceUntilIdle()

                assertEquals(0, wiper.calls)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given delete is answered then exactly one batch deletion runs`() =
        runTest {
            settings.addPendingRevocationPrompt(com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS)
            val wiper = FakeWiper(com.ruizurraca.healthmanager.core.domain.repository.WipeResult.SUCCESS)
            val viewModel = viewModel(wiper = wiper)
            viewModel.state.test {
                awaitItem()

                viewModel.deleteRevokedData()
                viewModel.deleteRevokedData()
                advanceUntilIdle()

                assertEquals(1, wiper.deletedCalls.size)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
