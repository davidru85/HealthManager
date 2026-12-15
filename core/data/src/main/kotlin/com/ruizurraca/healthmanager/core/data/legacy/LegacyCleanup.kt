package com.ruizurraca.healthmanager.core.data.legacy

import com.ruizurraca.healthmanager.core.data.settings.LegacyCleanupFlag

/**
 * The one-time cleanup, in a fixed order: delete the v1 database rows, await the legacy work
 * cancellation, then set the flag. The flag is last on purpose — if anything before it throws, the
 * flag stays unset and the next launch retries instead of leaving v1 work alive forever.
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
