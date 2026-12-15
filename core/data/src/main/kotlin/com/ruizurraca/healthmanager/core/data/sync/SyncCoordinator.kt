package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.domain.sync.SyncThrottle
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectUnavailableException
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
) {
    private val mutex = Mutex()
    private val throttle = SyncThrottle(throttleWindow)

    private var inFlight: Deferred<SyncReport>? = null

    suspend fun sync(
        trigger: SyncTrigger,
        onStatus: (SyncStatus) -> Unit = this.onStatus,
    ): SyncReport {
        val claim = CompletableDeferred<SyncReport>()
        val joined =
            mutex.withLock {
                inFlight?.takeIf { it.isActive } ?: run {
                    inFlight = claim
                    null
                }
            }
        if (joined != null) return joined.await()

        try {
            val report = execute(trigger, onStatus)
            claim.complete(report)
            return report
        } catch (error: SyncRunFailure) {
            claim.completeExceptionally(error)
            throw error
        } finally {
            mutex.withLock { if (inFlight === claim) inFlight = null }
        }
    }

    private suspend fun execute(
        trigger: SyncTrigger,
        onStatus: (SyncStatus) -> Unit,
    ): SyncReport {
        val lastRun = lastRunAtEpochMs()?.let(Instant::ofEpochMilli)
        val now = clock.instant()
        if (trigger != SyncTrigger.MANUAL && !throttle.allows(lastRun, now)) {
            onStatus(SyncStatus.Idle(lastRun))
            return SyncReport(emptyList(), emptyList(), skippedUnavailable = false)
        }

        onStatus(SyncStatus.Running(lastSuccessAt = lastRun, pending = emptySet()))
        val report =
            try {
                runner.run(trigger) { pending ->
                    onStatus(SyncStatus.Running(lastSuccessAt = lastRun, pending = pending))
                }
            } catch (failure: SyncRunFailure) {
                onStatus(SyncStatus.Failed(lastRun, failure.failure))
                throw failure
            }
        onStatus(SyncStatus.Idle(clock.instant()))
        return report
    }

    /** The failure classes the engine surfaces, mapped to the reason the UI shows. */
    fun classify(error: Throwable): SyncFailure =
        when (error) {
            is SecurityException -> SyncFailure.PermissionMissing
            is HealthConnectUnavailableException -> SyncFailure.Unavailable
            is SyncRunFailure -> error.failure
            is java.io.IOException -> SyncFailure.Transient
            else -> SyncFailure.Unexpected(error::class.java.simpleName)
        }
}
