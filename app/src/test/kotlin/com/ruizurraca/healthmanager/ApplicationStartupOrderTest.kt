package com.ruizurraca.healthmanager

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.data.legacy.LegacyCleanup
import com.ruizurraca.healthmanager.core.data.settings.LegacyCleanupFlag
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * The startup contract, asserted without an Application: cleanup(cancel, delete, flag) runs to
 * completion before anything that schedules work, and the controller starts only when the cleanup
 * says it may. The deferred cancellation proves the wait is real — a controller start that ran
 * concurrently would be recorded before the cancel completes.
 */
class ApplicationStartupOrderTest {
    private class RecordingFlag : LegacyCleanupFlag {
        var done = false

        override suspend fun isDone(): Boolean = done

        override suspend fun setDone() {
            done = true
        }
    }

    @Test
    fun `given a slow legacy cancellation then the controller waits for it`() =
        runTest {
            val order = mutableListOf<String>()
            val cancellationReached = CompletableDeferred<Unit>()
            val releaseCancellation = CompletableDeferred<Unit>()
            val cleanup =
                LegacyCleanup(
                    deleteLegacyData = { order += "delete" },
                    canceller = {
                        order += "cancel-start"
                        cancellationReached.complete(Unit)
                        releaseCancellation.await()
                        order += "cancel-done"
                    },
                    flag = RecordingFlag(),
                    legacyDatabaseExists = { error("must not be asked when nothing failed") },
                )

            val startup =
                async {
                    val mayStart = cleanup.runOnce()
                    if (mayStart) order += "controller-start"
                }
            cancellationReached.await()
            // The cleanup is parked inside the awaited cancellation; the controller must not be there yet.
            assertThat(order.contains("controller-start")).isEqualTo(false)
            releaseCancellation.complete(Unit)
            startup.await()

            assertThat(order).isEqualTo(listOf("cancel-start", "cancel-done", "delete", "controller-start"))
        }

    @Test
    fun `given a completed cleanup then the flag is set before the controller starts`() =
        runTest {
            val order = mutableListOf<String>()
            val flag = RecordingFlag()
            val cleanup =
                LegacyCleanup(
                    deleteLegacyData = { order += "delete" },
                    canceller = { order += "cancel" },
                    flag = flag,
                    legacyDatabaseExists = { false },
                )

            val mayStart = cleanup.runOnce()
            if (mayStart) order += "controller-start"

            assertThat(flag.done).isEqualTo(true)
            assertThat(order).isEqualTo(listOf("cancel", "delete", "controller-start"))
        }
}
