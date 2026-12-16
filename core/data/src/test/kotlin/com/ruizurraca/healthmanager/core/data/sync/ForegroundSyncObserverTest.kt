package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

/**
 * The observer must fire on every foreground entry, and must go through the coordinator so the
 * throttle and the join apply. A callback that called the engine directly would bypass both.
 */
class ForegroundSyncObserverTest {
    private val now = Instant.parse("2026-12-15T10:00:00Z")

    private class CountingRunner : SyncRunner {
        val triggers = mutableListOf<SyncTrigger>()

        override suspend fun run(
            trigger: SyncTrigger,
            status: (Set<HealthDataType>) -> Unit,
        ): SyncReport {
            triggers += trigger
            return SyncReport(SyncTrigger.MANUAL, Instant.EPOCH, Instant.EPOCH, emptyMap())
        }
    }

    @Test
    fun `given a foreground entry then the coordinator runs with the foreground trigger`() =
        runTest {
            val runner = CountingRunner()
            val coordinator =
                SyncCoordinator(runner, Clock.fixed(now, ZoneOffset.UTC), Duration.ofMinutes(5), { null })

            ForegroundSyncObserver(coordinator).onForeground()

            assertThat(runner.triggers).isEqualTo(listOf(SyncTrigger.FOREGROUND))
        }

    @Test
    fun `given two foreground entries inside the throttle then only one run happens`() =
        runTest {
            val runner = CountingRunner()
            val coordinator =
                SyncCoordinator(runner, Clock.fixed(now, ZoneOffset.UTC), Duration.ofMinutes(5), {
                    now.minusSeconds(10).toEpochMilli()
                })
            val observer = ForegroundSyncObserver(coordinator)

            observer.onForeground()
            observer.onForeground()

            assertThat(runner.triggers).isEqualTo(emptyList<SyncTrigger>())
        }
}
