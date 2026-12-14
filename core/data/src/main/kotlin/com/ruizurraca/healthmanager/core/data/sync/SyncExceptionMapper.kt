package com.ruizurraca.healthmanager.core.data.sync

import android.database.sqlite.SQLiteFullException
import android.os.RemoteException
import com.ruizurraca.healthmanager.core.model.SyncFailure
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Maps a thrown value to a [SyncFailure] by type. Class names are never matched: V-04b observed no
 * quota exception at all, so a substring heuristic would be an invented rule (P5-11).
 */
class SyncExceptionMapper(
    private val logger: SyncLogger,
) {
    fun map(error: Throwable): SyncFailure {
        // Cancellation is control flow, not a failure: it must propagate untouched.
        if (error is CancellationException) throw error

        val failure =
            when (error) {
                is SecurityException -> SyncFailure.PermissionMissing
                is SQLiteFullException -> SyncFailure.StorageError
                is RemoteException, is IOException -> SyncFailure.Transient
                is Exception -> SyncFailure.Unexpected(error::class.java.name)
                else -> throw error
            }
        logger.logFailure("sync failure class=${error::class.java.name} failure=$failure")
        return failure
    }
}
