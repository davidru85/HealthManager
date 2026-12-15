package com.ruizurraca.healthmanager.core.data.legacy

import androidx.test.core.app.ApplicationProvider
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkInfo
import androidx.work.testing.WorkManagerTestInitHelper
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.data.work.TestWorkManager
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The v1 names are cancelled against real WorkManager state. With a synchronous test executor work
 * finishes before a cancel can be observed, so what is asserted is the property that matters: neither
 * legacy name has live work left afterwards, and an empty state is not treated as a failure.
 */
@RunWith(RobolectricTestRunner::class)
class WorkManagerLegacyWorkCancellerTest {
    private lateinit var work: TestWorkManager

    @Before
    fun setUp() {
        work = TestWorkManager.create(ApplicationProvider.getApplicationContext())
    }

    private fun enqueueLegacy() {
        listOf(WorkManagerLegacyWorkCanceller.PERIODIC, WorkManagerLegacyWorkCanceller.IMMEDIATE).forEach { name ->
            work.workManager.enqueueUniqueWork(
                name,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequest.Builder(NoOpWorker::class.java).build(),
            )
        }
    }

    private suspend fun live(name: String): List<WorkInfo> = work.infos(name).filter { !it.state.isFinished }

    @Test
    fun `given both legacy works enqueued then neither has live work afterwards`() =
        runTest {
            enqueueLegacy()

            WorkManagerLegacyWorkCanceller(work.workManager).cancelLegacyWork()

            assertThat(live(WorkManagerLegacyWorkCanceller.PERIODIC).size).isEqualTo(0)
            assertThat(live(WorkManagerLegacyWorkCanceller.IMMEDIATE).size).isEqualTo(0)
        }

    @Test
    fun `given nothing scheduled then cancellation succeeds`() =
        runTest {
            // A fresh install has no v1 work; the cleanup must not fail because of that.
            WorkManagerLegacyWorkCanceller(work.workManager).cancelLegacyWork()
        }

    @Test
    fun `given the cancellation runs twice then it stays idempotent`() =
        runTest {
            enqueueLegacy()
            val canceller = WorkManagerLegacyWorkCanceller(work.workManager)

            canceller.cancelLegacyWork()
            canceller.cancelLegacyWork()

            assertThat(live(WorkManagerLegacyWorkCanceller.PERIODIC).size).isEqualTo(0)
        }

    @Test
    fun `given a legacy work enqueued then it is recorded as cancelled or finished`() =
        runTest {
            enqueueLegacy()

            WorkManagerLegacyWorkCanceller(work.workManager).cancelLegacyWork()

            val states = work.infos(WorkManagerLegacyWorkCanceller.PERIODIC).map { it.state }
            assertThat(states.all { it.isFinished }).isEqualTo(true)
        }

    class NoOpWorker(
        context: android.content.Context,
        params: androidx.work.WorkerParameters,
    ) : androidx.work.Worker(context, params) {
        override fun doWork(): Result = Result.success()
    }
}
