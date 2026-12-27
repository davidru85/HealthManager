package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.sync.EngineTestRig
import com.ruizurraca.healthmanager.core.data.sync.HistoryWindowPolicy
import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.data.sync.SyncRunner
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.domain.DomainConstants
import com.ruizurraca.healthmanager.core.healthconnect.HealthPermissions
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeFullHistoryStore
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * ADR-030's request: flag the type, then sync until the stored window covers the target range. Opening
 * a list is a user action, so the trigger is MANUAL and is never throttled; the run lives in the
 * application scope, so leaving the list does not cancel it.
 */
@RunWith(RobolectricTestRunner::class)
class HistoryRepositoryImplTest {
    private val now = TestDates.NOW
    private val month = DomainConstants.INITIAL_IMPORT_RANGE

    private class CountingRunner(
        private val action: suspend () -> Unit = {},
    ) : SyncRunner {
        var calls = 0

        override suspend fun run(
            trigger: SyncTrigger,
            status: (Set<HealthDataType>) -> Unit,
        ): SyncReport {
            calls += 1
            action()
            return SyncReport(trigger, TestDates.NOW, TestDates.NOW, emptyMap())
        }
    }

    private suspend fun seedCompletedImport(
        store: SyncStateStore,
        range: Duration,
    ) {
        store.saveToken(HealthDataType.STEPS, "token", now, emptySet())
        store.saveImportProgress(HealthDataType.STEPS, now.minus(range), now, 1, 1, now)
        store.markInitialCompleted(HealthDataType.STEPS, now)
    }

    private fun TestScope.repository(
        rig: EngineTestRig,
        runner: CountingRunner,
        flags: FakeFullHistoryStore,
        grants: Set<String>,
        mayRun: suspend () -> Boolean = { true },
    ): HistoryRepositoryImpl {
        rig.fake.grants = grants
        val store = SyncStateStore(rig.databaseAccess)
        return HistoryRepositoryImpl(
            fullHistory = flags,
            windows = HistoryWindowPolicy(rig.settings, flags, store),
            store = store,
            coordinator = SyncCoordinator(runner, rig.clock, Duration.ofMinutes(5), { null }, mayRun = mayRun),
            dataSource = rig.dataSource,
            scope = this,
            logger =
                com.ruizurraca.healthmanager.core.data.sync
                    .SyncLogger { },
        )
    }

    private fun grantsWithHistory() = HealthPermissions.required(HealthDataType.STEPS) + HealthPermissions.HISTORY

    @Test
    fun `given a type imported for thirty days when requested then it is flagged and synced until covered`() =
        runTest {
            EngineTestRig().use { rig ->
                val flags = FakeFullHistoryStore()
                val store = SyncStateStore(rig.databaseAccess)
                seedCompletedImport(store, month)
                val runner =
                    CountingRunner {
                        store.saveImportProgress(
                            HealthDataType.STEPS,
                            now.minus(DomainConstants.DEFAULT_HISTORY_RANGE),
                            now,
                            52,
                            52,
                            now,
                        )
                        store.markInitialCompleted(HealthDataType.STEPS, now)
                    }
                val repository = repository(rig, runner, flags, grantsWithHistory())

                repository.request(HealthDataType.STEPS).join()

                assertEquals(1, runner.calls)
                assertTrue(HealthDataType.STEPS in flags.types)
            }
        }

    @Test
    fun `given a type already covering the range when requested then nothing is synced`() =
        runTest {
            EngineTestRig().use { rig ->
                val flags = FakeFullHistoryStore()
                val store = SyncStateStore(rig.databaseAccess)
                seedCompletedImport(store, DomainConstants.DEFAULT_HISTORY_RANGE)
                val runner = CountingRunner()
                val repository = repository(rig, runner, flags, grantsWithHistory())

                repository.request(HealthDataType.STEPS).join()

                assertEquals(0, runner.calls)
            }
        }

    @Test
    fun `given the permission is missing when requested then the type is flagged and nothing is synced`() =
        runTest {
            EngineTestRig().use { rig ->
                val flags = FakeFullHistoryStore()
                val runner = CountingRunner()
                val runnerGrants = emptySet<String>()
                val repository = repository(rig, runner, flags, runnerGrants)

                repository.request(HealthDataType.STEPS).join()

                assertEquals(0, runner.calls)
                assertTrue(HealthDataType.STEPS in flags.types)
            }
        }

    @Test
    fun `given the first run did not reach the type when requested then a second run is made`() =
        runTest {
            EngineTestRig().use { rig ->
                val flags = FakeFullHistoryStore()
                val store = SyncStateStore(rig.databaseAccess)
                seedCompletedImport(store, month)
                val runner = CountingRunner()
                val repository = repository(rig, runner, flags, grantsWithHistory())

                repository.request(HealthDataType.STEPS).join()

                assertEquals(3, runner.calls)
            }
        }

    @Test
    fun `given no history permission and thirty days stored when requested then nothing is synced`() =
        runTest {
            EngineTestRig().use { rig ->
                val flags = FakeFullHistoryStore()
                val store = SyncStateStore(rig.databaseAccess)
                seedCompletedImport(store, month)
                val runner = CountingRunner()
                val repository =
                    repository(rig, runner, flags, HealthPermissions.required(HealthDataType.STEPS))

                repository.request(HealthDataType.STEPS).join()

                assertEquals(0, runner.calls)
            }
        }

    @Test
    fun `given a sync that fails when requested then nothing escapes`() =
        runTest {
            EngineTestRig().use { rig ->
                val flags = FakeFullHistoryStore()
                val store = SyncStateStore(rig.databaseAccess)
                seedCompletedImport(store, month)
                val runner = CountingRunner { throw java.io.IOException("x") }
                val repository = repository(rig, runner, flags, grantsWithHistory())

                repository.request(HealthDataType.STEPS).join()
            }
        }

    @Test
    fun `given a wipe ended onboarding while a history request waits then nothing is read again`() =
        runTest {
            // QA-004 on a real database: the wipe empties sync_state and clears onboarding while the
            // repository still has attempts queued; without the guard each attempt re-imports.
            EngineTestRig().use { rig ->
                val flags = FakeFullHistoryStore()
                val store = SyncStateStore(rig.databaseAccess)
                seedCompletedImport(store, month)
                var onboarding = true
                val runner =
                    CountingRunner {
                        if (!onboarding) {
                            seedCompletedImport(store, month)
                        }
                    }
                val repository =
                    repository(rig, runner, flags, grantsWithHistory(), mayRun = { onboarding })

                onboarding = false
                rig.databaseAccess.write { it.clearAllTables() }
                repository.request(HealthDataType.STEPS).join()

                assertEquals(0, runner.calls)
                assertEquals(null, store.get(HealthDataType.STEPS))
            }
        }

}
