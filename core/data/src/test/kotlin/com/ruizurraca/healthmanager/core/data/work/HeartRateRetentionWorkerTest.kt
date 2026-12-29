package com.ruizurraca.healthmanager.core.data.work

import android.database.sqlite.SQLiteException
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.data.sync.SyncLogger
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateRetention
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.assertIs

/**
 * The worker's contract is about failure, not about condensing: `HeartRateRetention` already commits
 * one date at a time, so a retry resumes rather than repeating finished work.
 *
 * The distinction that matters for the user: a storage failure is retried a bounded number of times
 * and then reported as failed, while anything else is not this worker's to swallow.
 */
@RunWith(RobolectricTestRunner::class)
class HeartRateRetentionWorkerTest {
    /** A DAO whose reads fail or return nothing: the worker's behaviour is what is under test. */
    private class StubDao(
        private val failure: Throwable? = null,
    ) : com.ruizurraca.healthmanager.core.database.dao.HeartRateRetentionDao {
        override suspend fun eligibleSamples(
            cutoffEpochMs: Long,
        ): List<com.ruizurraca.healthmanager.core.database.dao.RetentionSample> {
            failure?.let { throw it }
            return emptyList()
        }

        override suspend fun eligibleDates(cutoffEpochMs: Long): List<java.time.LocalDate> {
            failure?.let { throw it }
            return emptyList()
        }

        override suspend fun eligibleSamplesOn(
            date: java.time.LocalDate,
            cutoffEpochMs: Long,
        ): List<com.ruizurraca.healthmanager.core.database.dao.RetentionSample> = emptyList()

        override suspend fun countBucketsOn(date: java.time.LocalDate): Int = 0

        override suspend fun countBuckets(): Int = 0

        override suspend fun countSeries(): Int = 0

        override suspend fun bucket(
            origin: String,
            start: Long,
        ): com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity? = null

        override suspend fun deleteSamplesOn(
            date: java.time.LocalDate,
            cutoffEpochMs: Long,
        ) = Unit

        override suspend fun deleteSamplesOlderThan(epochMs: Long) = Unit

        override suspend fun insertBuckets(
            buckets: List<com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity>,
        ) = Unit

        override suspend fun bucketsOn(
            date: java.time.LocalDate,
        ): List<com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity> = emptyList()

        override suspend fun bucketsOlderThan(
            fromDate: java.time.LocalDate,
        ): List<com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity> = emptyList()
    }

    private fun retention(failure: Throwable? = null) =
        HeartRateRetention(
            heartRateDao = StubDao(failure),
            transactionRunner =
                object : com.ruizurraca.healthmanager.core.database.TransactionRunner {
                    override suspend fun <T> run(block: suspend () -> T): T = block()
                },
            clock = java.time.Clock.fixed(java.time.Instant.parse("2026-12-16T12:00:00Z"), java.time.ZoneOffset.UTC),
            zone = { java.time.ZoneOffset.UTC },
        )

    private fun worker(
        retention: HeartRateRetention,
        attempt: Int = 0,
    ): HeartRateRetentionWorker {
        val context = RuntimeEnvironment.getApplication()
        val factory =
            object : WorkerFactory() {
                override fun createWorker(
                    appContext: android.content.Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters,
                ): ListenableWorker =
                    HeartRateRetentionWorker(
                        context = appContext,
                        params = workerParameters,
                        retention = retention,
                        logger = SyncLogger { },
                    )
            }
        return TestListenableWorkerBuilder
            .from(context, HeartRateRetentionWorker::class.java)
            .setWorkerFactory(factory)
            .setRunAttemptCount(attempt)
            .build()
    }

    @Test
    fun `given a clean run then the worker reports success`() =
        runTest {
            val result = worker(retention()).doWork()

            assertThat(result).isEqualTo(ListenableWorker.Result.success())
        }

    @Test
    fun `given a storage failure then it retries while attempts remain`() =
        runTest {
            val result = worker(retention(SQLiteException("disk")), attempt = 0).doWork()

            assertThat(result).isEqualTo(ListenableWorker.Result.retry())
        }

    @Test
    fun `given a storage failure on the last allowed attempt then it fails instead of looping`() =
        runTest {
            // Retrying forever would keep the app in a wakelock loop over a disk it cannot use.
            val result = worker(retention(SQLiteException("disk")), attempt = 3).doWork()

            assertIs<ListenableWorker.Result.Failure>(result)
        }

    @Test
    fun `given an unexpected failure then it is not swallowed as a retry`() =
        runTest {
            // A NullPointerException is a defect, not a transient disk condition; retrying hides it.
            val result =
                runCatching { worker(retention(IllegalStateException("bug")), attempt = 0).doWork() }

            assertIs<IllegalStateException>(result.exceptionOrNull())
        }
}
