package com.ruizurraca.healthmanager.core.data.work

import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.data.sync.SyncLogger
import com.ruizurraca.healthmanager.core.data.sync.SyncReport
import com.ruizurraca.healthmanager.core.data.sync.SyncRunFailure
import com.ruizurraca.healthmanager.core.data.sync.SyncRunner
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Duration
import java.time.ZoneOffset

/**
 * Which WorkManager result each failure class produces. Retrying a permission problem burns quota
 * and cannot succeed; retrying a transient failure is exactly what retry is for.
 */
@RunWith(RobolectricTestRunner::class)
class SyncWorkerResultTest {
    private class Recorder : SyncLogger {
        val lines = mutableListOf<String>()

        override fun logFailure(line: String) {
            lines += line
        }
    }

    private fun worker(
        throwing: Throwable,
        logger: Recorder,
    ): ListenableWorker {
        val coordinator =
            SyncCoordinator(
                runner =
                    SyncRunner { _, _ -> throw throwing },
                clock = Clock.fixed(java.time.Instant.EPOCH, ZoneOffset.UTC),
                throttleWindow = Duration.ofMinutes(5),
                lastRunAtEpochMs = { null },
            )
        val factory =
            object : WorkerFactory() {
                override fun createWorker(
                    appContext: android.content.Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters,
                ): ListenableWorker = SyncWorker(appContext, workerParameters, coordinator, logger)
            }
        return TestListenableWorkerBuilder
            .from(ApplicationProvider.getApplicationContext(), SyncWorker::class.java)
            .setWorkerFactory(factory)
            .build()
    }

    private suspend fun resultOf(failure: SyncFailure): ListenableWorker.Result {
        val logger = Recorder()
        return (worker(SyncRunFailure(failure), logger) as SyncWorker).doWork()
    }

    @Test
    fun `given a transient failure then the worker retries`() =
        runTest {
            assertThat(resultOf(SyncFailure.Transient)).isEqualTo(ListenableWorker.Result.retry())
        }

    @Test
    fun `given a quota failure then the worker does not retry`() =
        runTest {
            // Retrying into a quota error only spends the next quota.
            assertThat(resultOf(SyncFailure.QuotaExceeded)).isEqualTo(ListenableWorker.Result.success())
        }

    @Test
    fun `given a permission failure then the worker does not retry`() =
        runTest {
            assertThat(resultOf(SyncFailure.PermissionMissing)).isEqualTo(ListenableWorker.Result.success())
        }

    @Test
    fun `given an unavailable failure then the worker does not retry`() =
        runTest {
            assertThat(resultOf(SyncFailure.Unavailable)).isEqualTo(ListenableWorker.Result.success())
        }

    @Test
    fun `given a storage failure then the worker does not retry`() =
        runTest {
            assertThat(resultOf(SyncFailure.StorageError)).isEqualTo(ListenableWorker.Result.success())
        }

    @Test
    fun `given an unexpected failure then the worker does not retry`() =
        runTest {
            assertThat(resultOf(SyncFailure.Unexpected("boom"))).isEqualTo(ListenableWorker.Result.success())
        }

    @Test
    fun `given a failure then only the class name is logged`() =
        runTest {
            val logger = Recorder()
            (worker(SyncRunFailure(SyncFailure.Transient), logger) as SyncWorker).doWork()

            assertThat(logger.lines.size).isEqualTo(1)
            assertThat(logger.lines.single().any { it.isDigit() }).isEqualTo(false)
        }
}
