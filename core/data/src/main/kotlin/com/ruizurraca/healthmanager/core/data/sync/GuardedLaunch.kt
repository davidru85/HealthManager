package com.ruizurraca.healthmanager.core.data.sync

import kotlinx.coroutines.CancellationException

/**
 * Runs a sync body and never lets a failure escape into the process's uncaught handler.
 *
 * The coordinator has already classified and published the failure by the time it reaches here, so
 * rethrowing would only kill the app: an exception escaping `launch` on the application scope goes to
 * the thread's handler and terminates the process. `CancellationException` is structural, not a
 * failure, and is rethrown.
 *
 * The class name is logged, never the message: a message can carry a health value or a date.
 */
inline fun guardedRun(
    logger: SyncLogger,
    label: String,
    block: () -> Unit,
) {
    try {
        block()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (failure: SyncRunFailure) {
        logger.logFailure("$label: ${failure.failure::class.simpleName}")
    } catch (failure: SecurityException) {
        logger.logFailure("$label: ${failure.javaClass.simpleName}")
    } catch (failure: java.io.IOException) {
        logger.logFailure("$label: ${failure.javaClass.simpleName}")
    }
}

/**
 * The suspending variant, for callers inside a coroutine. Separate from [guardedRun] so neither has to
 * bridge to the other by blocking a dispatcher thread while it waits.
 */
suspend inline fun guardedSuspend(
    logger: SyncLogger,
    label: String,
    block: suspend () -> Unit,
): Boolean =
    try {
        block()
        true
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (failure: SyncRunFailure) {
        logger.logFailure("$label: ${failure.failure::class.simpleName}")
        false
    } catch (failure: SecurityException) {
        logger.logFailure("$label: ${failure.javaClass.simpleName}")
        false
    } catch (failure: java.io.IOException) {
        logger.logFailure("$label: ${failure.javaClass.simpleName}")
        false
    }
