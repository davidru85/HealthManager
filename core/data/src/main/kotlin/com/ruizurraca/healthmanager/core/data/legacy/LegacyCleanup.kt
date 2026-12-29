package com.ruizurraca.healthmanager.core.data.legacy

import com.ruizurraca.healthmanager.core.data.settings.LegacyCleanupFlag

/**
 * The one-time cleanup, in a fixed order: await the legacy work cancellation, delete the v1
 * database, then set the flag. Cancellation comes first because it is the step that makes the v2
 * schedule safe: until the v1 chain can no longer fire, a periodic run could interleave with it. The
 * flag is last on purpose — if anything before it throws, the flag stays unset and the next launch
 * retries instead of leaving v1 work alive forever.
 *
 * It used to delete the **v2** `sync_state` rows instead of the v1 file, concurrently with the first
 * sync, which could wipe a token mid-import while the v1 database stayed on disk.
 *
 * [runOnce] answers whether the periodic sync may start. A failed delete is not enough to block it
 * when the v1 database is already gone: there is nothing left for v1 work to corrupt, and the retry
 * on the next launch can finish the flag at its leisure. A failed cancellation always blocks it.
 */
class LegacyCleanup(
    private val deleteLegacyData: suspend () -> Unit,
    private val canceller: LegacyWorkCanceller,
    private val flag: LegacyCleanupFlag,
    private val legacyDatabaseExists: () -> Boolean,
) {
    suspend fun runOnce(): Boolean = flag.isDone() || cancelThenDelete()

    /**
     * Cancellation failures propagate: the v1 chain may still fire, and scheduling v2 work now is
     * exactly the duplicate sync this class exists to prevent. Everything before the flag is left
     * undone so the next launch retries.
     */
    private suspend fun cancelThenDelete(): Boolean {
        canceller.cancelLegacyWork()
        val deleted =
            try {
                deleteLegacyData()
                true
            } catch (expectedDeleteFailure: Exception) {
                // Nothing was replaced: the flag stays unset and the next launch retries.
                false
            }
        if (deleted) flag.setDone()
        return deleted || !legacyDatabaseExists()
    }
}
