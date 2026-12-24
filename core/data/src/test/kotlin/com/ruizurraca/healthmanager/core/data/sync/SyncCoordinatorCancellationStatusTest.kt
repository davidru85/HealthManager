package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isInstanceOf
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SyncCoordinatorCancellationStatusTest {
    @Test
    fun `given a run whose caller is cancelled then the status leaves Running`() =
        runTest {
            val coordinator =
                SyncCoordinator(
                    runner = { _, _ -> awaitCancellation() },
                    clock = Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), ZoneOffset.UTC),
                    throttleWindow = Duration.ofMinutes(5),
                    lastRunAtEpochMs = { null },
                )
            val caller = launch { coordinator.sync(SyncTrigger.MANUAL) }
            advanceUntilIdle()

            caller.cancel()
            advanceUntilIdle()

            assertThat(coordinator.status.value).isInstanceOf(SyncStatus.Idle::class)
        }
}
