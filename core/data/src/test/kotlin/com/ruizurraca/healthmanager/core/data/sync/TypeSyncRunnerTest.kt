package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The runner order is the contract that makes sync safe: token before read, cursor only after a
 * successful drain, and a failure never advances it.
 */
class TypeSyncRunnerTest {
    private class Trace {
        val steps = mutableListOf<String>()

        fun record(s: String) {
            steps += s
        }
    }

    private fun runner(
        trace: Trace,
        failAt: String? = null,
    ) = TypeSyncRunner(
        type = HealthDataType.STEPS,
        tokenStep = {
            trace.record("token")
            if (failAt == "token") throw java.io.IOException("t")
            "tok-1"
        },
        readStep = {
            trace.record("read")
            if (failAt == "read") throw java.io.IOException("r")
            2
        },
        applyStep = {
            trace.record("apply")
            if (failAt == "apply") throw java.io.IOException("a")
        },
        drainStep = {
            trace.record("drain")
            if (failAt == "drain") throw java.io.IOException("d")
        },
        markSuccess = { trace.record("success") },
        markFailure = { trace.record("failure:$it") },
        storeToken = { trace.record("store-token:$it") },
    )

    @Test
    fun `given a first run when syncing then the token is taken before any read`() =
        runTest {
            val trace = Trace()

            runner(trace).run()

            assertTrue(trace.steps.indexOf("token") < trace.steps.indexOf("read"), trace.steps.toString())
        }

    @Test
    fun `given a first run when syncing then the token is stored and success is marked`() =
        runTest {
            val trace = Trace()

            runner(trace).run()

            assertTrue(trace.steps.contains("store-token:tok-1"), trace.steps.toString())
            assertTrue(trace.steps.last() == "success", trace.steps.toString())
        }

    @Test
    fun `given a read failure then the cursor is never stored and success is not marked`() =
        runTest {
            val trace = Trace()

            runCatching { runner(trace, failAt = "read").run() }

            assertTrue(trace.steps.none { it.startsWith("store-token") }, trace.steps.toString())
            assertTrue(trace.steps.none { it == "success" }, trace.steps.toString())
        }

    @Test
    fun `given a drain failure then the cursor is not stored`() =
        runTest {
            val trace = Trace()

            runCatching { runner(trace, failAt = "drain").run() }

            assertTrue(trace.steps.none { it.startsWith("store-token") }, trace.steps.toString())
        }

    @Test
    fun `given a transient failure then the failure is recorded and the error propagates`() =
        runTest {
            val trace = Trace()

            val outcome = runCatching { runner(trace, failAt = "apply").run() }

            assertTrue(outcome.isFailure)
            assertTrue(trace.steps.contains("failure:${SyncFailure.Transient}"), trace.steps.toString())
        }

    @Test
    fun `given a successful run then the drain happens before the token is stored`() =
        runTest {
            val trace = Trace()

            runner(trace).run()

            assertTrue(
                trace.steps.indexOf("drain") < trace.steps.indexOf("store-token:tok-1"),
                trace.steps.toString(),
            )
        }

    @Test
    fun `given a permission failure then the error is rethrown and no cursor is written`() =
        runTest {
            val trace = Trace()
            val r =
                TypeSyncRunner(
                    type = HealthDataType.STEPS,
                    tokenStep = { throw SecurityException("denied") },
                    readStep = { 0 },
                    applyStep = { },
                    drainStep = { },
                    markSuccess = { trace.record("success") },
                    markFailure = { trace.record("failure:$it") },
                    storeToken = { trace.record("store-token:$it") },
                )

            val outcome = runCatching { r.run() }

            assertTrue(outcome.exceptionOrNull() is SecurityException)
            assertEquals(emptyList(), trace.steps)
        }
}
