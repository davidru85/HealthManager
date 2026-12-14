package com.ruizurraca.healthmanager.core.data.settings

/** The legacy-cleanup completion flag, read and written separately from the user settings. */
interface LegacyCleanupFlag {
    suspend fun isDone(): Boolean

    suspend fun setDone()
}
