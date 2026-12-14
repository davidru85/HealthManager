package com.ruizurraca.healthmanager.core.data.legacy

/** Cancels the v1 WorkManager jobs; the real implementation arrives with P6-08. */
interface LegacyWorkCanceller {
    suspend fun cancelLegacyWork()
}
