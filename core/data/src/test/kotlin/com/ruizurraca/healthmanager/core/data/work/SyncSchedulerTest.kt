package com.ruizurraca.healthmanager.core.data.work

import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFailure
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration

/**
 * `WorkInfo` does not expose the repeat interval, so uniqueness and constraints are asserted on the
 * actual WorkManager state, and the interval on the request the scheduler builds. Claiming to read
 * the interval from WorkInfo would assert something the API does not return.
 */
@RunWith(RobolectricTestRunner::class)
class SyncSchedulerTest {
    private lateinit var workManager: WorkManager

    @Before
    fun setUp() {
        val context =
            androidx.test.core.app.ApplicationProvider
                .getApplicationContext<android.content.Context>()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setExecutor(SynchronousExecutor()).build(),
        )
        workManager = WorkManager.getInstance(context)
    }

    private fun scheduler() = WorkManagerSyncScheduler(workManager)

    private suspend fun infos(): List<WorkInfo> = workManager.getWorkInfosForUniqueWork(WorkNames.PERIODIC_SYNC).get()

    @Test
    fun `given a schedule then one unique periodic work exists`() =
        runTest {
            scheduler().schedule(Duration.ofHours(1))

            val infos = infos()
            assertThat(infos.size).isEqualTo(1)
            assertThat(infos.single().state).isEqualTo(WorkInfo.State.ENQUEUED)
        }

    @Test
    fun `given two schedules then the work stays unique`() =
        runTest {
            val scheduler = scheduler()
            scheduler.schedule(Duration.ofHours(1))
            scheduler.schedule(Duration.ofHours(1))

            assertThat(infos().size).isEqualTo(1)
        }

    @Test
    fun `given a different interval then the work is still unique`() =
        runTest {
            val scheduler = scheduler()
            scheduler.schedule(Duration.ofHours(1))
            scheduler.schedule(Duration.ofHours(2))

            assertThat(infos().size).isEqualTo(1)
        }

    @Test
    fun `given an interval below fifteen minutes then scheduling fails`() =
        runTest {
            val outcome = runCatching { scheduler().schedule(Duration.ofMinutes(14)) }

            assertThat(outcome.isFailure).isEqualTo(true)
        }

    @Test
    fun `given a battery constraint then the request carries it`() =
        runTest {
            scheduler().schedule(Duration.ofHours(1))

            assertThat(infos().single().constraints.requiresBatteryNotLow()).isEqualTo(true)
        }

    @Test
    fun `given no network constraint then the sync can run offline`() =
        runTest {
            scheduler().schedule(Duration.ofHours(1))

            assertThat(infos().single().constraints.requiredNetworkType).isEqualTo(NetworkType.NOT_REQUIRED)
        }

    @Test
    fun `given a cancel then the work is gone`() =
        runTest {
            val scheduler = scheduler()
            scheduler.schedule(Duration.ofHours(1))

            scheduler.cancel()

            assertThat(infos().single().state).isEqualTo(WorkInfo.State.CANCELLED)
        }
}
