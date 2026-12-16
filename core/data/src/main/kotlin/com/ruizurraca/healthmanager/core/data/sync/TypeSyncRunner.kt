package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import java.io.IOException

/**
 * One type's sync sequence in the exact order the design requires: token before any read, cursor
 * stored only after the drain succeeded, nothing advanced on failure.
 *
 * The steps are injected so the order is testable without a device. Exception classes that reach
 * this runner are the SDK's own, caught by type; anything else propagates untouched.
 */
class TypeSyncRunner(
    val type: HealthDataType,
    private val tokenStep: suspend () -> String,
    private val readStep: suspend () -> Int,
    private val applyStep: suspend () -> Unit,
    private val drainStep: suspend () -> Unit,
    private val markSuccess: suspend () -> Unit,
    private val markFailure: suspend (SyncFailure) -> Unit,
    private val storeToken: suspend (String) -> Unit,
    private val mapper: SyncExceptionMapper = SyncExceptionMapper { },
    /**
     * Runs the bounded re-read after a token expired. Null means the caller has no recovery and the
     * failure propagates, which is better than pretending a resync happened.
     */
    private val resyncStep: (suspend () -> Unit)? = null,
) {
    /** Returns the number of pages read. The trigger label is logged by the caller, not here. */
    suspend fun run(): Int =
        try {
            val token = tokenStep()
            val pages = readStep()
            applyStep()
            drainStep()
            // The cursor moves only once every page and the drain are done: a half-applied page
            // must be re-read from the old token, never skipped.
            storeToken(token)
            markSuccess()
            pages
        } catch (error: TokenExpiredException) {
            // A token older than the server keeps is not a failure to retry: the type re-reads a
            // window and reconciles orphans, or it would fail on every run from now on.
            val recover = resyncStep
            if (recover == null) {
                markFailure(mapper.map(error))
                throw error
            }
            recover()
            markSuccess()
            0
        } catch (error: SecurityException) {
            throw error // a permission failure is UI state, not a sync failure
        } catch (error: IOException) {
            markFailure(mapper.map(error))
            throw error
        }
}
