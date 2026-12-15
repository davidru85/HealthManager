package com.ruizurraca.healthmanager.core.data.work

import androidx.work.Configuration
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

/** The reminder is one unique daily work, cancelled by name; asserted against real WorkManager state. */
@RunWith(RobolectricTestRunner::class)
class WorkManagerReminderSchedulerTest {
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
        workManager.getWorkInfosForUniqueWork(WorkManagerReminderScheduler.NAME).get()

    @Test
    fun `given a schedule then one daily work exists`() =
        runTest {
            WorkManagerReminderScheduler(workManager).scheduleDaily()

            assertThat(infos().size).isEqualTo(1)
            assertThat(infos().single().state).isEqualTo(WorkInfo.State.ENQUEUED)
        }

    @Test
    fun `given two schedules then the work stays unique`() =
        runTest {
            val scheduler = WorkManagerReminderScheduler(workManager)
            scheduler.scheduleDaily()
            scheduler.scheduleDaily()

            assertThat(infos().size).isEqualTo(1)
        }

    @Test
    fun `given no network constraint then the reminder can fire offline`() =
        runTest {
            WorkManagerReminderScheduler(workManager).scheduleDaily()

            assertThat(infos().single().constraints.requiredNetworkType)
                .isEqualTo(androidx.work.NetworkType.NOT_REQUIRED)
        }

    @Test
    fun `given a cancel then the work is gone`() =
        runTest {
            val scheduler = WorkManagerReminderScheduler(workManager)
            scheduler.scheduleDaily()

            scheduler.cancel()

            assertThat(infos().single().state).isEqualTo(WorkInfo.State.CANCELLED)
        }
}
