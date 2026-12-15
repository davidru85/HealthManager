package com.ruizurraca.healthmanager.core.data.work

import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** One daily local pass with a battery constraint and no network; KEEP keeps it unique. */
@RunWith(RobolectricTestRunner::class)
class WorkManagerRetentionSchedulerTest {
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

    private suspend fun infos(): List<WorkInfo> =
        workManager.getWorkInfosForUniqueWork(WorkManagerRetentionScheduler.NAME).get()

    @Test
    fun `given a schedule then one daily work exists`() =
        runTest {
            WorkManagerRetentionScheduler(workManager).scheduleDaily()

            assertThat(infos().size).isEqualTo(1)
            assertThat(infos().single().state).isEqualTo(WorkInfo.State.ENQUEUED)
        }

    @Test
    fun `given two schedules then the work stays unique`() =
        runTest {
            val scheduler = WorkManagerRetentionScheduler(workManager)
            scheduler.scheduleDaily()
            scheduler.scheduleDaily()

            assertThat(infos().size).isEqualTo(1)
        }

    @Test
    fun `given the request then it requires battery not low and no network`() =
        runTest {
            WorkManagerRetentionScheduler(workManager).scheduleDaily()

            val constraints = infos().single().constraints
            assertThat(constraints.requiresBatteryNotLow()).isEqualTo(true)
            assertThat(constraints.requiredNetworkType).isEqualTo(NetworkType.NOT_REQUIRED)
        }

    @Test
    fun `given a cancel then the work is gone`() =
        runTest {
            val scheduler = WorkManagerRetentionScheduler(workManager)
            scheduler.scheduleDaily()

            scheduler.cancel()

            assertThat(infos().single().state).isEqualTo(WorkInfo.State.CANCELLED)
        }
}
