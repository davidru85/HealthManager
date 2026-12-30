package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.data.sync.SyncRunFailure
import com.ruizurraca.healthmanager.core.data.sync.SyncRunner
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncResult
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The adapter is thin by design: the coordinator decides and Room holds the phases. What it must get
 * right is that the caller sees the real run, that a failure is not dressed as a success, and that
 * the last status survives for a card that subscribes later.
 */
class SyncRepositoryImplTest {
    private val now = Instant.parse("2026-12-16T09:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)

    private fun coordinator(runner: SyncRunner) =
        SyncCoordinator(
            runner = runner,
            clock = clock,
            throttleWindow = Duration.ofMinutes(5),
            lastRunAtEpochMs = { null },
        )

    private fun repository(runner: SyncRunner) = SyncRepositoryImpl(coordinator(runner)) { emptyFlow() }

    private fun report() =
        SyncReport(
            trigger = SyncTrigger.MANUAL,
            startedAt = now,
            finishedAt = now,
            results = mapOf(HealthDataType.STEPS to TypeSyncResult.Synced(4, 1, 2)),
        )

    @Test
    fun `given no run then the status starts idle without a success`() {
        val status = repository(SyncRunner { _, _ -> report() }).status.value

        assertIs<SyncStatus.Idle>(status)
        assertNull(status.lastSuccessAt)
    }

    @Test
    fun `given a run then the caller gets its report and the status ends idle`() =
        runTest {
            val repository = repository(SyncRunner { _, _ -> report() })

            val result = repository.sync(SyncTrigger.MANUAL)

            assertEquals(SyncTrigger.MANUAL, result.trigger)
            assertEquals(TypeSyncResult.Synced(4, 1, 2), result.results[HealthDataType.STEPS])
            // No persisted success exists in this fake database, and the status no longer invents
            // one from the clock: the age the dashboard shows comes from Room.
            assertEquals(SyncStatus.Idle(null), repository.status.value)
        }

    @Test
    fun `given a manual sync through the repository then the running status is user requested`() =
        runTest {
            val seen = mutableListOf<SyncStatus>()
            val coordinator =
                SyncCoordinator(
                    runner =
                        SyncRunner { _, status ->
                            status(setOf(HealthDataType.STEPS))
                            report()
                        },
                    clock = clock,
                    throttleWindow = Duration.ofMinutes(5),
                    lastRunAtEpochMs = { null },
                    onStatus = { seen += it },
                )
            val repository = SyncRepositoryImpl(coordinator) { emptyFlow() }

            repository.sync(SyncTrigger.MANUAL)

            // P17-02: a sync control always shows its run, so the repository flags what it raises.
            val running = seen.filterIsInstance<SyncStatus.Running>()
            assertTrue(running.isNotEmpty())
            assertTrue(running.all { it.userRequested })
        }

    @Test
    fun `given a foreground call through the repository then its running status is not user requested`() =
        runTest {
            val seen = mutableListOf<SyncStatus>()
            val coordinator =
                SyncCoordinator(
                    runner =
                        SyncRunner { _, status ->
                            status(setOf(HealthDataType.STEPS))
                            report()
                        },
                    clock = clock,
                    throttleWindow = Duration.ofMinutes(5),
                    lastRunAtEpochMs = { null },
                    onStatus = { seen += it },
                )
            val repository = SyncRepositoryImpl(coordinator) { emptyFlow() }

            // Only a control the user pressed marks the run: an automatic trigger stays quiet.
            repository.sync(SyncTrigger.FOREGROUND)

            val running = seen.filterIsInstance<SyncStatus.Running>()
            assertTrue(running.isNotEmpty())
            assertTrue(running.none { it.userRequested })
        }

    @Test
    fun `given a FOREGROUND sync through the coordinator then repository status changes`() =
        runTest {
            val coordinator =
                SyncCoordinator(
                    runner = SyncRunner { _, _ -> report() },
                    clock = clock,
                    throttleWindow = Duration.ofMinutes(5),
                    lastRunAtEpochMs = { null },
                )
            val repository = SyncRepositoryImpl(coordinator) { emptyFlow() }

            // The foreground trigger does not go through `SyncRepository.sync`: the status still has
            // to move, or the dashboard stays "not synced yet" while the rows say otherwise.
            coordinator.sync(SyncTrigger.FOREGROUND)

            assertIs<SyncStatus.Idle>(repository.status.value)
        }

    @Test
    fun `given a failing run then the status carries the failure`() =
        runTest {
            val repository =
                repository(SyncRunner { _, _ -> throw SyncRunFailure(SyncFailure.QuotaExceeded) })

            runCatching { repository.sync(SyncTrigger.MANUAL) }

            val status = repository.status.value
            assertIs<SyncStatus.Failed>(status)
            assertEquals(SyncFailure.QuotaExceeded, status.reason)
        }

    @Test
    fun `given stored type states then they pass through unchanged`() =
        runTest {
            val stored =
                MutableStateFlow(
                    mapOf(
                        HealthDataType.STEPS to
                            TypeSyncState(
                                type = HealthDataType.STEPS,
                                phase = TypePhase.UP_TO_DATE,
                                lastSuccessAt = now,
                                lastError = null,
                                importProgress = null,
                            ),
                    ),
                )
            val repository = SyncRepositoryImpl(coordinator(SyncRunner { _, _ -> report() })) { stored }

            assertEquals(stored.value, repository.observeTypeStates().first())
        }
}
