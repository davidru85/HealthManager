package com.ruizurraca.healthmanager.core.data.sync

/**
 * Failure logging sink. Lines carry metadata only: never a record value, never `Throwable.message`,
 * because Health Connect messages can echo record content (SC-13).
 */
fun interface SyncLogger {
    fun logFailure(line: String)
}
