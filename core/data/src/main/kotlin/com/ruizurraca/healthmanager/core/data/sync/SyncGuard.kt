package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.SyncFailure
import kotlinx.coroutines.CancellationException

/**
 * The one place a syncer body's failures are classified and recorded.
 *
 * The six syncers each had their own ladder of four `catch` clauses. Anything outside them — an
 * `IllegalStateException` from Health Connect being unavailable, an unrecognised `SQLiteException`,
 * an `IllegalArgumentException` — escaped without touching `sync_state`, so the row kept showing the
 * previous success and the card claimed health while every run failed. They also disagreed: calories
 * caught a class steps did not.
 *
 * Rules, in order:
 * - cancellation is control flow and propagates untouched;
 * - an expired token is recoverable elsewhere, but if it reaches here it is still classified, because
 *   a caller that cannot recover must show a reason rather than a stale success;
 * - a permission failure marks the type as missing and is **not** also counted as a generic failure,
 *   so the banner and the row cannot disagree;
 * - an expired token is **recoverable**, so it propagates untouched for the resync step to handle;
 *   classifying it here would turn a recoverable condition into a permanent failure;
 * - every other enumerated class goes through [SyncExceptionMapper] and is re-raised as
 *   [SyncRunFailure], the single type callers must handle.
 *
 * The enumeration is deliberate rather than `catch (Exception)`: detekt forbids the generic catch,
 * and a catch-all would also swallow a genuine defect as if it were a known failure. The classes
 * listed are the ones Health Connect, Room and this codebase actually raise; anything else is a bug
 * and must be loud.
 */
suspend fun <T> guardSync(
    mapper: SyncExceptionMapper,
    onFailure: suspend (SyncFailure) -> Unit,
    onPermissionMissing: suspend (Boolean) -> Unit,
    block: suspend () -> T,
): T =
    try {
        block()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (expired: TokenExpiredException) {
        // Recoverable: the runner re-reads a window and reconciles. Not a failure to record.
        throw expired
    } catch (error: SecurityException) {
        onPermissionMissing(true)
        throw SyncRunFailure(SyncFailure.PermissionMissing, error)
    } catch (error: android.os.RemoteException) {
        throw classify(mapper, error, onFailure)
    } catch (error: android.database.sqlite.SQLiteException) {
        throw classify(mapper, error, onFailure)
    } catch (error: java.io.IOException) {
        throw classify(mapper, error, onFailure)
    } catch (error: IllegalStateException) {
        throw classify(mapper, error, onFailure)
    } catch (error: IllegalArgumentException) {
        throw classify(mapper, error, onFailure)
    }

/** Maps, records and wraps in one place, so every branch reports identically. */
private suspend fun classify(
    mapper: SyncExceptionMapper,
    error: Exception,
    onFailure: suspend (SyncFailure) -> Unit,
): SyncRunFailure {
    val failure = mapper.map(error)
    onFailure(failure)
    return SyncRunFailure(failure, error)
}
