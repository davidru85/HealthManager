package com.ruizurraca.healthmanager.core.data.legacy

/**
 * Cancels the two unique works the v1 app left behind. It must **awaited**, not merely requested:
 * the v2 schedule is only safe once the old chain can no longer fire.
 */
fun interface LegacyWorkCanceller {
    suspend fun cancelLegacyWork()
}
