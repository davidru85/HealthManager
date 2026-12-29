package com.ruizurraca.healthmanager.core.data.legacy

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFailure
import com.ruizurraca.healthmanager.core.data.settings.LegacyCleanupFlag
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * The order is the contract: cancel the v1 work first, then delete, then set the flag. The flag last
 * means a failure anywhere before it leaves the work undone and the next launch retries.
 *
 * `runOnce` answers whether the periodic sync may start: a failed delete with the v1 database already
 * gone no longer blocks it, because there is nothing left for v1 work to corrupt.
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
    fun `given nothing done before when runOnce then cancel, delete, flag and start`() =
        runTest {
            val calls = mutableListOf<String>()
            val flag = FakeFlag()
            val cleanup =
                LegacyCleanup(
                    deleteLegacyData = { calls += "delete" },
                    canceller = { calls += "cancel" },
                    flag = flag,
                    legacyDatabaseExists = { error("must not be asked when nothing failed") },
                )

            val mayStart = cleanup.runOnce()

            assertThat(calls).isEqualTo(listOf("cancel", "delete"))
            assertThat(flag.done).isEqualTo(true)
            assertThat(mayStart).isEqualTo(true)
        }

    @Test
    fun `given the flag already set when runOnce then nothing happens and the sync may start`() =
        runTest {
            var deleted = false
            var cancelled = false
            val flag = FakeFlag(done = true)
            val cleanup =
                LegacyCleanup(
                    deleteLegacyData = { deleted = true },
                    canceller = { cancelled = true },
                    flag = flag,
                    legacyDatabaseExists = { error("must not be asked when the flag is set") },
                )

            val mayStart = cleanup.runOnce()

            assertThat(deleted).isEqualTo(false)
            assertThat(cancelled).isEqualTo(false)
            assertThat(flag.setCalls).isEqualTo(0)
            assertThat(mayStart).isEqualTo(true)
        }

    @Test
    fun `given the delete throws and the database is gone then the sync starts and the flag stays unset`() =
        runTest {
            var cancelled = false
            val flag = FakeFlag()
            val cleanup =
                LegacyCleanup(
                    deleteLegacyData = { throw java.io.IOException("db locked") },
                    canceller = { cancelled = true },
                    flag = flag,
                    legacyDatabaseExists = { false },
                )

            val mayStart = cleanup.runOnce()

            assertThat(cancelled).isEqualTo(true)
            assertThat(flag.done).isEqualTo(false)
            assertThat(mayStart).isEqualTo(true)
        }

    @Test
    fun `given the delete throws and the database still exists when runOnce then the sync may not start`() =
        runTest {
            val flag = FakeFlag()
            val cleanup =
                LegacyCleanup(
                    deleteLegacyData = { throw java.io.IOException("db locked") },
                    canceller = { },
                    flag = flag,
                    legacyDatabaseExists = { true },
                )

            val mayStart = cleanup.runOnce()

            assertThat(flag.done).isEqualTo(false)
            assertThat(mayStart).isEqualTo(false)
        }

    @Test
    fun `given the cancellation throws when runOnce then it rethrows and nothing else runs`() =
        runTest {
            var deleted = false
            val flag = FakeFlag()
            val cleanup =
                LegacyCleanup(
                    deleteLegacyData = { deleted = true },
                    canceller = { throw IllegalStateException("cancel failed") },
                    flag = flag,
                    legacyDatabaseExists = { error("must not be asked when the cancellation failed") },
                )

            val outcome = runCatching { cleanup.runOnce() }

            assertThat(outcome.isFailure).isEqualTo(true)
            assertThat(deleted).isEqualTo(false)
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
                    legacyDatabaseExists = { error("must not be asked when nothing failed") },
                )

            cleanup.runOnce()
            cleanup.runOnce()

            assertThat(cancels).isEqualTo(1)
        }
}
