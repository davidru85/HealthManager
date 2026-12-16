package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.SyncFailure
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * What an expired token does to a run. Before this, the exception escaped: nothing caught it, the
 * type failed on every run from then on, and the only way out was reinstalling the app.
 */
class TokenExpiredRecoveryWiringTest {
    private class Recorder {
        val log = mutableListOf<String>()
        var failures = mutableListOf<SyncFailure>()
        var successes = 0
    }

    private fun runner(
        recorder: Recorder,
        resync: (suspend () -> Unit)?,
    ) = TypeSyncRunner(
        type = com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS,
        tokenStep = {
            recorder.log += "token"
            "t"
        },
        readStep = { throw TokenExpiredException("steps changes token expired") },
        applyStep = { recorder.log += "apply" },
        drainStep = { recorder.log += "drain" },
        markSuccess = {
            recorder.successes++
            recorder.log += "success"
        },
        markFailure = { recorder.failures += it },
        storeToken = { recorder.log += "store" },
        resyncStep = resync,
    )

    @Test
    fun `given an expired token and a resync then the run recovers instead of failing`() =
        runTest {
            val recorder = Recorder()
            var resyncs = 0

            val pages =
                runner(recorder) {
                    resyncs++
                    recorder.log += "resync"
                }.run()

            assertEquals(1, resyncs)
            assertEquals(0, pages)
            assertEquals(1, recorder.successes)
            // The failed read never applied or drained anything, and no token was stored from it.
            assertTrue("apply" !in recorder.log && "drain" !in recorder.log && "store" !in recorder.log)
            assertEquals(emptyList(), recorder.failures)
        }

    @Test
    fun `given an expired token without a resync then it fails and propagates`() =
        runTest {
            val recorder = Recorder()

            assertFailsWith<TokenExpiredException> { runner(recorder, resync = null).run() }

            // Honest failure: the run is marked, and the caller is not told it succeeded.
            assertEquals(0, recorder.successes)
            assertEquals(1, recorder.failures.size)
        }

    @Test
    fun `given a resync that throws then the failure is marked and propagates`() =
        runTest {
            val recorder = Recorder()

            assertFailsWith<IllegalStateException> {
                runner(recorder) { error("re-read failed") }.run()
            }

            assertEquals(0, recorder.successes)
        }
}
