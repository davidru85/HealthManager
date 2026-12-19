package com.ruizurraca.healthmanager.core.data.legacy

import com.ruizurraca.healthmanager.core.data.settings.LegacyCleanupFlag

/**
 * The one-time cleanup, in a fixed order: delete the v1 database, await the legacy work
 * cancellation, then set the flag. The flag is last on purpose — if anything before it throws, the
 * flag stays unset and the next launch retries instead of leaving v1 work alive forever.
 *
 * It used to delete the **v2** `sync_state` rows instead of the v1 file, concurrently with the first
 * sync, which could wipe a token mid-import while the v1 database stayed on disk.
 */
class LegacyCleanup(
    private val deleteLegacyData: suspend () -> Unit,
    private val canceller: LegacyWorkCanceller,
    private val flag: LegacyCleanupFlag,
) {
    suspend fun runOnce() {
        if (flag.isDone()) return
        deleteLegacyData()
        canceller.cancelLegacyWork()
        flag.setDone()
    }
}
