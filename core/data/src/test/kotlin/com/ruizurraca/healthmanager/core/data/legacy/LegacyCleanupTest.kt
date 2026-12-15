package com.ruizurraca.healthmanager.core.data.legacy

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFailure
import com.ruizurraca.healthmanager.core.data.settings.LegacyCleanupFlag
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * The order is the contract: delete, await the cancellation, set the flag. The flag last means a
 * failure anywhere before it leaves the work undone and the next launch retries, instead of leaving
 * v1 work alive forever.
 */
class LegacyCleanupTest {
    private class FakeFlag(
        var done: Boolean = false,
    ) : LegacyCleanupFlag {
        var setCalls = 0

        override suspend fun isDone(): Boolean = done

        override suspend fun setDone() {
            setCalls += 1
            done = true
        }
    }

    @Test
    fun `given nothing done before then the order is delete, cancel, flag`() =
        runTest {
            val calls = mutableListOf<String>()
            val cleanup =
                LegacyCleanup(
                    deleteLegacyData = { calls += "delete" },
                    canceller = { calls += "cancel" },
                    flag = FakeFlag().also { flag -> flag.done = false },
                )

            cleanup.runOnce()

            assertThat(calls).isEqualTo(listOf("delete", "cancel"))
        }

    @Test
    fun `given the flag already set then nothing happens`() =
        runTest {
            var deleted = false
            var cancelled = false
            val flag = FakeFlag(done = true)
            val cleanup =
                LegacyCleanup(
                    deleteLegacyData = { deleted = true },
                    canceller = { cancelled = true },
                    flag = flag,
                )

            cleanup.runOnce()

            assertThat(deleted).isEqualTo(false)
            assertThat(cancelled).isEqualTo(false)
            assertThat(flag.setCalls).isEqualTo(0)
        }

    @Test
    fun `given a delete failure then the cancellation and the flag do not run`() =
        runTest {
            var cancelled = false
            val flag = FakeFlag()
            val cleanup =
                LegacyCleanup(
                    deleteLegacyData = { throw IllegalStateException("db locked") },
                    canceller = { cancelled = true },
                    flag = flag,
                )

            val outcome = runCatching { cleanup.runOnce() }

            assertThat(outcome.isFailure).isEqualTo(true)
            assertThat(cancelled).isEqualTo(false)
            assertThat(flag.done).isEqualTo(false)
        }

    @Test
    fun `given a cancellation failure then the flag stays unset so the next launch retries`() =
        runTest {
            val flag = FakeFlag()
            val cleanup =
                LegacyCleanup(
                    deleteLegacyData = { },
                    canceller = { throw IllegalStateException("cancel failed") },
                    flag = flag,
                )

            runCatching { cleanup.runOnce() }

            assertThat(flag.done).isEqualTo(false)
        }

    @Test
    fun `given a second run after success then nothing repeats`() =
        runTest {
            var cancels = 0
            val flag = FakeFlag()
            val cleanup =
                LegacyCleanup(
                    deleteLegacyData = { },
                    canceller = { cancels += 1 },
                    flag = flag,
                )

            cleanup.runOnce()
            cleanup.runOnce()

            assertThat(cancels).isEqualTo(1)
        }
}
