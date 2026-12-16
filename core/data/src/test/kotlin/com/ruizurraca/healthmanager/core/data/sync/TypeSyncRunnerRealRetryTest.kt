package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.SyncFailure
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * The retry policy was unit-tested in isolation while the runner never retried: a transient failure
 * aborted the type on its first attempt. These tests drive the real runner.
 */
class TypeSyncRunnerRealRetryTest {
    private class Recorder {
        var failures = 0
        var successes = 0
        var reads = 0
    }

    private fun runner(
        recorder: Recorder,
        read: suspend () -> Int,
    ) = TypeSyncRunner(
        type = com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS,
        tokenStep = { "t" },
        readStep = {
            recorder.reads++
            read()
        },
        applyStep = { },
        drainStep = { },
        markSuccess = { recorder.successes++ },
        markFailure = { recorder.failures++ },
        storeToken = { },
        mapper = SyncExceptionMapper { },
    )

    @Test
    fun `given a transient failure then the runner retries and eventually succeeds`() =
        runTest {
            val recorder = Recorder()
            val result =
                runner(recorder) {
                    if (recorder.reads < 3) throw IOException("transient")
                    7
                }.run()

            assertEquals(7, result)
            // Two failures, then the successful third attempt.
            assertEquals(3, recorder.reads)
            assertEquals(1, recorder.successes)
        }

    @Test
    fun `given a permanent failure then it is not retried`() =
        runTest {
            val recorder = Recorder()

            assertFailsWith<IllegalStateException> {
                runner(recorder) { error("boom") }.run()
            }

            assertEquals(1, recorder.reads)
        }

    @Test
    fun `given four consecutive transient failures then the budget stops at four attempts`() =
        runTest {
            val recorder = Recorder()

            assertFailsWith<IOException> {
                runner(recorder) { throw IOException("still transient") }.run()
            }

            // Initial attempt plus three retries: the budget is the number of retries.
            assertEquals(4, recorder.reads)
            assertEquals(0, recorder.successes)
        }

    @Test
    fun `given a security failure then it is not retried and no failure is counted`() =
        runTest {
            val recorder = Recorder()

            assertFailsWith<SecurityException> {
                runner(recorder) { throw SecurityException("no permission") }.run()
            }

            assertEquals(1, recorder.reads)
            // A permission failure is UI state, not a sync failure.
            assertEquals(0, recorder.failures)
        }

    @Test
    fun `given four transient failures then the failure is counted once, not four times`() =
        runTest {
            val recorder = Recorder()

            assertFailsWith<IOException> {
                runner(recorder) { throw IOException("still transient") }.run()
            }

            // Four attempts, one bad run: counting per attempt would report four consecutive
            // failures and make the type look broken four times over.
            assertEquals(4, recorder.reads)
            assertEquals(1, recorder.failures)
        }

    @Test
    fun `given a recovery on the third attempt then no failure is counted`() =
        runTest {
            val recorder = Recorder()

            runner(recorder) {
                if (recorder.reads < 3) throw IOException("transient")
                1
            }.run()

            assertEquals(0, recorder.failures)
            assertEquals(1, recorder.successes)
        }
}
