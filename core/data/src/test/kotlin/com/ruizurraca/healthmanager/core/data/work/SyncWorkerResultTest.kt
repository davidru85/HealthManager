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
import com.ruizurraca.healthmanager.core.data.sync.SyncRunFailure
import com.ruizurraca.healthmanager.core.data.sync.SyncRunner
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.PermissionState
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.model.TypeSyncResult
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHealthAccessRepository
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
        access: FakeHealthAccessRepository = grantedAccess(),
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
                ): ListenableWorker = SyncWorker(appContext, workerParameters, coordinator, access, logger)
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

    private fun workerReturning(
        report: SyncReport,
        attempt: Int,
        access: FakeHealthAccessRepository = grantedAccess(),
    ): ListenableWorker {
        val coordinator =
            SyncCoordinator(
                runner = SyncRunner { _, _ -> report },
                clock = Clock.fixed(java.time.Instant.EPOCH, ZoneOffset.UTC),
                throttleWindow = Duration.ofMinutes(5),
                lastRunAtEpochMs = { null },
            )
        val logger = Recorder()
        val factory =
            object : WorkerFactory() {
                override fun createWorker(
                    appContext: android.content.Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters,
                ): ListenableWorker = SyncWorker(appContext, workerParameters, coordinator, access, logger)
            }
        return TestListenableWorkerBuilder
            .from(ApplicationProvider.getApplicationContext(), SyncWorker::class.java)
            .setWorkerFactory(factory)
            .setRunAttemptCount(attempt)
            .build()
    }

    private fun grantedAccess(): FakeHealthAccessRepository =
        FakeHealthAccessRepository().apply {
            setPermissionState(
                PermissionState(
                    grantedTypes = setOf(HealthDataType.STEPS),
                    backgroundGranted = true,
                    historyGranted = false,
                    backgroundFeatureAvailable = true,
                    historyFeatureAvailable = true,
                ),
            )
        }

    private fun reportWith(failure: SyncFailure?): SyncReport =
        SyncReport(
            SyncTrigger.PERIODIC,
            java.time.Instant.EPOCH,
            java.time.Instant.EPOCH,
            failure?.let { mapOf(HealthDataType.STEPS to TypeSyncResult.Failed(it)) } ?: emptyMap(),
        )

    @Test
    fun `given a report with a Transient type failure then doWork returns retry`() =
        runTest {
            // The old code always saw a normal return and answered success, so the retry was dead.
            assertThat((workerReturning(reportWith(SyncFailure.Transient), attempt = 0) as SyncWorker).doWork())
                .isEqualTo(ListenableWorker.Result.retry())
        }

    @Test
    fun `given a transient report on the third attempt then doWork returns success`() =
        runTest {
            assertThat((workerReturning(reportWith(SyncFailure.Transient), attempt = 3) as SyncWorker).doWork())
                .isEqualTo(ListenableWorker.Result.success())
        }

    @Test
    fun `given a report with a terminal type failure then doWork returns success`() =
        runTest {
            assertThat((workerReturning(reportWith(SyncFailure.PermissionMissing), attempt = 0) as SyncWorker).doWork())
                .isEqualTo(ListenableWorker.Result.success())
        }

    @Test
    fun `given a failure then only the class name is logged`() =
        runTest {
            val logger = Recorder()
            (worker(SyncRunFailure(SyncFailure.Transient), logger) as SyncWorker).doWork()

            assertThat(logger.lines.size).isEqualTo(1)
            assertThat(logger.lines.single().any { it.isDigit() }).isEqualTo(false)
        }

    @Test
    fun `given no background grant then the worker succeeds without running a sync`() =
        runTest {
            val runner = RecordingRunner()
            val access =
                grantedAccess().apply {
                    setPermissionState(
                        com.ruizurraca.healthmanager.core.model.PermissionState(
                            grantedTypes = setOf(HealthDataType.STEPS),
                            backgroundGranted = false,
                            historyGranted = false,
                            backgroundFeatureAvailable = true,
                            historyFeatureAvailable = true,
                        ),
                    )
                }

            val result = (workerOver(runner, access) as SyncWorker).doWork()

            assertThat(result).isEqualTo(ListenableWorker.Result.success())
            assertThat(runner.runs).isEqualTo(0)
        }

    @Test
    fun `given the background feature is unavailable then the worker succeeds without running a sync`() =
        runTest {
            val runner = RecordingRunner()
            val access =
                grantedAccess().apply {
                    setPermissionState(
                        com.ruizurraca.healthmanager.core.model.PermissionState(
                            grantedTypes = setOf(HealthDataType.STEPS),
                            backgroundGranted = true,
                            historyGranted = false,
                            backgroundFeatureAvailable = false,
                            historyFeatureAvailable = true,
                        ),
                    )
                }

            val result = (workerOver(runner, access) as SyncWorker).doWork()

            assertThat(result).isEqualTo(ListenableWorker.Result.success())
            assertThat(runner.runs).isEqualTo(0)
        }

    @Test
    fun `given grant and feature then the worker runs the sync`() =
        runTest {
            val runner = RecordingRunner()

            val result = (workerOver(runner, grantedAccess()) as SyncWorker).doWork()

            assertThat(result).isEqualTo(ListenableWorker.Result.success())
            assertThat(runner.runs).isEqualTo(1)
        }

    @Test
    fun `given the permission read throws then the worker succeeds without running a sync`() =
        runTest {
            val runner = RecordingRunner()
            val access =
                FakeHealthAccessRepository().apply {
                    failRefresh = java.io.IOException("read failed")
                    setPermissionState(
                        com.ruizurraca.healthmanager.core.model.PermissionState(
                            grantedTypes = setOf(HealthDataType.STEPS),
                            backgroundGranted = true,
                            historyGranted = false,
                            backgroundFeatureAvailable = true,
                            historyFeatureAvailable = true,
                        ),
                    )
                }

            val result = (workerOver(runner, access) as SyncWorker).doWork()

            assertThat(result).isEqualTo(ListenableWorker.Result.success())
            assertThat(runner.runs).isEqualTo(0)
        }

    private class RecordingRunner : SyncRunner {
        var runs = 0

        override suspend fun run(
            trigger: SyncTrigger,
            status: (Set<HealthDataType>) -> Unit,
        ): SyncReport {
            runs += 1
            return SyncReport(trigger, java.time.Instant.EPOCH, java.time.Instant.EPOCH, emptyMap())
        }
    }

    private fun workerOver(
        runner: SyncRunner,
        access: FakeHealthAccessRepository,
    ): ListenableWorker {
        val coordinator =
            SyncCoordinator(
                runner = runner,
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
                ): ListenableWorker = SyncWorker(appContext, workerParameters, coordinator, access, SyncLogger { })
            }
        return TestListenableWorkerBuilder
            .from(ApplicationProvider.getApplicationContext(), SyncWorker::class.java)
            .setWorkerFactory(factory)
            .build()
    }
}
