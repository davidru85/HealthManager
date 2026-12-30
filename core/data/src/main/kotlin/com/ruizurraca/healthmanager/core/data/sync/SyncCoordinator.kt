package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.domain.sync.SyncThrottle
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectUnavailableException
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.model.TypeSyncResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.Duration
import java.time.Instant

/**
 * A run that failed with a failure the engine has already classified. The coordinator publishes it
 * and rethrows it untouched; wrapping it in a generic exception would lose the reason.
 */
class SyncRunFailure(
    val failure: SyncFailure,
    cause: Throwable? = null,
) : Exception(cause?.message, cause)

/** What one run does, with the coordinator owning the locking: the engine stays a plain list walk. */
fun interface SyncRunner {
    suspend fun run(
        trigger: SyncTrigger,
        status: (Set<HealthDataType>) -> Unit,
    ): SyncReport
}

/**
 * The single entry point for every trigger.
 *
 * A trigger that arrives while a run is in progress **joins** that run instead of starting another:
 * two `ON_START` events in the same second must not become two full Health Connect passes. The
 * claim is taken under a short lock; the run itself happens outside it, so a joining caller waits on
 * the run's own result rather than on a mutex the run is holding.
 *
 * The throttle applies to automatic triggers only. A user tapping "sync now" gets a sync: that is
 * the one place user intent outranks the guard.
 */
class SyncCoordinator(
    private val runner: SyncRunner,
    private val clock: Clock,
    throttleWindow: Duration,
    private val lastRunAtEpochMs: suspend () -> Long?,
    private val onStatus: (SyncStatus) -> Unit = {},
    private val mayRun: suspend () -> Boolean = { true },
) {
    /** Guards the claim only: held for microseconds, never while a run happens. */
    private val mutex = Mutex()

    /**
     * Held for the **whole** run, so a wipe waits for the current one instead of rewriting the
     * database under it. Without this, `runExclusive` ran during a sync and the run wrote its rows,
     * dirty days and token back into the cleared database.
     */
    private val runMutex = Mutex()

    /**
     * Runs [block] with no sync in flight. It takes the mutex a sync holds for its whole duration, so
     * a wipe waits for the current run and no new one interleaves. The block must not call `sync`.
     */
    suspend fun <T> runExclusive(block: suspend () -> T): T = runMutex.withLock { block() }

    private val throttle = SyncThrottle(throttleWindow)

    private var inFlight: Deferred<SyncReport>? = null

    /**
     * P17-02: true while the run in flight was started, or joined, by a sync control. It is read by
     * the publisher so every later progress update of that run keeps the flag, and it is cleared
     * when no run is left (or the run is cancelled or fails).
     */
    @Volatile
    private var userRequestedRun = false

    /**
     * The process-wide status, updated by **every** trigger: a periodic or foreground run published
     * only through the caller's callback left the dashboard showing "not synced yet" after each
     * process start. The repository reads this flow directly.
     */
    private val _status = MutableStateFlow<SyncStatus>(SyncStatus.Idle(lastSuccessAt = null))
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    /**
     * [userRequested] marks a run the user started from a sync control (P17-02). It is never derived
     * from the trigger inside the coordinator: history's "Load more" raises a `MANUAL` run that must
     * stay quiet, so the caller that represents user intent states it.
     */
    suspend fun sync(
        trigger: SyncTrigger,
        userRequested: Boolean = false,
        onStatus: (SyncStatus) -> Unit = this.onStatus,
    ): SyncReport {
        val publish: (SyncStatus) -> Unit = { status ->
            // Every running update of a user-requested run carries the flag, including the progress
            // reports the engine sends after the first one.
            val effective =
                if (status is SyncStatus.Running && userRequestedRun) {
                    status.copy(userRequested = true)
                } else {
                    status
                }
            _status.value = effective
            onStatus(effective)
        }
        val claim = CompletableDeferred<SyncReport>()
        val joined =
            mutex.withLock {
                // A new grant must be read: joining a run that already read the grants would miss it.
                inFlight?.takeIf { it.isActive && trigger != SyncTrigger.PERMISSIONS_GRANTED } ?: run {
                    inFlight = claim
                    // A new run starts with the caller's intent, never the previous run's.
                    userRequestedRun = userRequested
                    null
                }
            }
        if (joined != null) {
            if (userRequested) upgradeInFlightRun(publish)
            return joined.await()
        }

        try {
            // The run holds `runMutex`; the claim above was taken under the short `mutex`.
            val report = runMutex.withLock { if (mayRun()) execute(trigger, publish) else notRun(trigger, publish) }
            claim.complete(report)
            return report
        } catch (cancellation: kotlinx.coroutines.CancellationException) {
            // Joiners must be cancelled, not left suspended forever. A worker stopped by WorkManager
            // would otherwise leak every coroutine that joined it.
            claim.cancel(cancellation)
            // Nobody else will close a run whose owner went away.
            (_status.value as? SyncStatus.Running)?.let { publish(SyncStatus.Idle(it.lastSuccessAt)) }
            throw cancellation
        } catch (error: SyncRunFailure) {
            claim.completeExceptionally(error)
            throw error
        } finally {
            withContext(NonCancellable) {
                mutex.withLock {
                    if (inFlight === claim) {
                        inFlight = null
                        // No run is left: the next automatic trigger must not inherit the user's flag.
                        userRequestedRun = false
                    }
                }
            }
            // Never leave a joiner suspended: a RuntimeException used to skip completion entirely and
            // every caller that joined the run waited forever.
            if (!claim.isCompleted) {
                claim.completeExceptionally(IllegalStateException("sync run ended without a result"))
            }
        }
    }

    /**
     * P17-02: a joiner that asked for the sync upgrades the run in flight. The current `Running` is
     * republished with the flag, so every surface already showing the quiet run starts showing the
     * one the user asked for, and later progress updates keep it until the run ends.
     */
    private fun upgradeInFlightRun(publish: (SyncStatus) -> Unit) {
        userRequestedRun = true
        val running = _status.value as? SyncStatus.Running
        if (running != null) publish(running.copy(userRequested = true))
    }

    /** A run that may not start (no completed onboarding, or unlinked): nothing is read or written. */
    private fun notRun(
        trigger: SyncTrigger,
        onStatus: (SyncStatus) -> Unit,
    ): SyncReport {
        val now = clock.instant()
        onStatus(SyncStatus.Idle(lastSuccessAt = null))
        return SyncReport(trigger, now, now, emptyMap())
    }

    private suspend fun execute(
        trigger: SyncTrigger,
        onStatus: (SyncStatus) -> Unit,
    ): SyncReport {
        // The whole body runs under `classifying`: a failure here need not come from a syncer.
        // The throttle reads Room, and between the syncers the engine reads permissions; an
        // `SQLiteException` from either escaped `sync` raw and left the status `Running` forever.
        val lastRun = classifying(onStatus) { lastRunAtEpochMs() }?.let(Instant::ofEpochMilli)
        val now = clock.instant()
        val userDriven = trigger == SyncTrigger.MANUAL || trigger == SyncTrigger.PERMISSIONS_GRANTED
        if (!userDriven && !throttle.allows(lastRun, now)) {
            onStatus(SyncStatus.Idle(lastRun))
            // Throttled: no type ran, and an empty result map is the honest report of that.
            return SyncReport(trigger, now, now, emptyMap())
        }

        onStatus(SyncStatus.Running(lastSuccessAt = lastRun, pending = emptySet()))
        val report = classifying(onStatus) { runOrPublish(lastRun, trigger, onStatus) }
        // A type that failed inside the report is still a failed run for the user: the engine returns
        // one result per type instead of throwing, so the status has to read the report.
        val failed =
            report.results.values
                .filterIsInstance<TypeSyncResult.Failed>()
                .firstOrNull()
        val latest = classifying(onStatus) { lastRunAtEpochMs() }?.let(Instant::ofEpochMilli)
        onStatus(
            if (failed != null) SyncStatus.Failed(latest, failed.failure) else SyncStatus.Idle(latest),
        )
        return report
    }

    /**
     * Runs the engine and publishes the failure. Kept separate so the throw count of `execute` stays
     * readable: this function does nothing but run, classify and rethrow.
     */
    private suspend fun runOrPublish(
        lastRun: Instant?,
        trigger: SyncTrigger,
        onStatus: (SyncStatus) -> Unit,
    ): SyncReport =
        try {
            runner.run(trigger) { pending ->
                onStatus(SyncStatus.Running(lastSuccessAt = lastRun, pending = pending))
            }
        } catch (cancellation: kotlinx.coroutines.CancellationException) {
            throw cancellation
        } catch (failure: SyncRunFailure) {
            // The classified failure the engine raises; publish it and pass it through untouched.
            onStatus(SyncStatus.Failed(lastRun, failure.failure))
            throw failure
        } catch (failure: java.io.IOException) {
            // Nothing in production throws SyncRunFailure from the runner, so classify here.
            throw publish(lastRun, failure, onStatus)
        } catch (failure: SecurityException) {
            throw publish(lastRun, failure, onStatus)
        } catch (failure: android.os.RemoteException) {
            // Health Connect's binder can fail without a sync type seeing it; it is transient.
            throw publish(lastRun, failure, onStatus)
        } catch (failure: IllegalStateException) {
            throw publish(lastRun, failure, onStatus)
        } catch (failure: android.database.sqlite.SQLiteException) {
            // A DAO read outside any syncer: `dirty_day`, `sync_state`, the permission probe. The
            // definition lists a Room error as a reported failure, not a crash.
            throw publish(lastRun, failure, onStatus)
        } catch (failure: IllegalArgumentException) {
            // Bad arguments from Room or pagination are a defect worth reporting, not a crash that
            // kills the process behind a `launch`.
            throw publish(lastRun, failure, onStatus)
        }

    /**
     * Runs [block] and turns anything it throws outside the syncers into the same `SyncRunFailure`
     * the syncers raise, so `sync` has exactly one failure type to handle and the status can never
     * be left `Running`. Cancellation and an already-classified failure pass through untouched.
     *
     * [sink] is the run's own publisher, not the constructor default: publishing through the latter
     * updated a callback nobody observes while `status` stayed `Running` for the whole session.
     */
    private suspend fun <T> classifying(
        sink: (SyncStatus) -> Unit,
        block: suspend () -> T,
    ): T =
        try {
            block()
        } catch (cancellation: kotlinx.coroutines.CancellationException) {
            throw cancellation
        } catch (failure: SyncRunFailure) {
            throw failure
        } catch (failure: SecurityException) {
            throw publish(null, failure, sink)
        } catch (failure: IllegalStateException) {
            throw publish(null, failure, sink)
        } catch (failure: android.database.sqlite.SQLiteException) {
            throw publish(null, failure, sink)
        } catch (failure: IllegalArgumentException) {
            throw publish(null, failure, sink)
        } catch (failure: java.io.IOException) {
            throw publish(null, failure, sink)
        } catch (failure: android.os.RemoteException) {
            throw publish(null, failure, sink)
        }

    /** Publishes the classified failure and returns the exception the caller should see. */
    private fun publish(
        lastRun: Instant?,
        error: Throwable,
        sink: (SyncStatus) -> Unit,
    ): SyncRunFailure {
        val failure = classify(error)
        sink(SyncStatus.Failed(lastRun, failure))
        return SyncRunFailure(failure, error)
    }

    /** The failure classes the engine surfaces, mapped to the reason the UI shows. */
    fun classify(error: Throwable): SyncFailure =
        when (error) {
            is SecurityException -> SyncFailure.PermissionMissing
            is android.os.RemoteException -> SyncFailure.Transient
            is HealthConnectUnavailableException -> SyncFailure.Unavailable
            is SyncRunFailure -> error.failure
            is java.io.IOException -> SyncFailure.Transient
            else -> SyncFailure.Unexpected(error::class.java.simpleName)
        }
}
