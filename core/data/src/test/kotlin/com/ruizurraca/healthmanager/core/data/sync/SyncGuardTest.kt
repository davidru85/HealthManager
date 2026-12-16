package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.SyncFailure
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Every failure a syncer body can produce must end up classified in `sync_state`, not just the four
 * the old per-syncer ladders happened to list. An `IllegalStateException` or an unrecognised
 * `SQLiteException` used to leave `last_error` stale while the card claimed to be healthy.
 */
class SyncGuardTest {
    /**
     * `assertFailsWith` cannot infer through an inline suspend lambda, so this returns the throwable
     * itself and each test narrows it with the normal `kotlin.test` cast.
     */
    private suspend fun failureOf(block: suspend () -> Unit): Throwable {
        try {
            block()
        } catch (error: Throwable) {
            return error
        }
        throw AssertionError("expected a throwable, none was raised")
    }

    private val logged = mutableListOf<String>()
    private val mapper = SyncExceptionMapper { line -> logged += line }
    private val failures = mutableListOf<SyncFailure>()
    private var permissionMissing = false

    private suspend fun <T> guard(block: suspend () -> T): T =
        guardSync(
            mapper = mapper,
            onFailure = { failures += it },
            onPermissionMissing = { permissionMissing = it },
            block = block,
        )

    @Test
    fun `given success then nothing is marked and the result is returned`() =
        runTest {
            assertEquals(7, guard { 7 })

            assertEquals(emptyList<SyncFailure>(), failures)
            assertTrue(!permissionMissing)
        }

    @Test
    fun `given an IO failure then it is Transient and raised as SyncRunFailure`() =
        runTest {
            val thrown = failureOf { guard<Unit> { throw java.io.IOException("transient") } } as SyncRunFailure

            assertEquals(SyncFailure.Transient, thrown.failure)
            assertEquals(listOf<SyncFailure>(SyncFailure.Transient), failures)
        }

    @Test
    fun `given a full disk then it is StorageError`() =
        runTest {
            val thrown =
                failureOf {
                    guard<Unit> {
                        throw android.database.sqlite.SQLiteFullException(
                            "full",
                        )
                    }
                } as SyncRunFailure

            assertEquals(SyncFailure.StorageError, thrown.failure)
        }

    @Test
    fun `given an IllegalStateException then it is Unexpected, not a stale error`() =
        runTest {
            // The old ladders caught four classes and let this one escape: sync_state kept showing
            // the previous success, so the card looked healthy while every run failed.
            val thrown = failureOf { guard<Unit> { throw IllegalStateException("unavailable") } } as SyncRunFailure

            assertEquals(SyncFailure.Unexpected("java.lang.IllegalStateException"), thrown.failure)
            assertEquals(1, failures.size)
        }

    @Test
    fun `given a SecurityException then permission is marked missing and the failure is PermissionMissing`() =
        runTest {
            val thrown = failureOf { guard<Unit> { throw SecurityException("revoked") } } as SyncRunFailure

            assertEquals(SyncFailure.PermissionMissing, thrown.failure)
            assertTrue(permissionMissing)
            // The permission path is not also counted as a generic failure: two signals for one event
            // would make the banner and the row disagree.
            assertEquals(emptyList<SyncFailure>(), failures)
        }

    @Test
    fun `given cancellation then it propagates and nothing is marked`() =
        runTest {
            val cancelled = failureOf { guard<Unit> { throw kotlinx.coroutines.CancellationException("stopped") } }

            assertTrue(cancelled is kotlinx.coroutines.CancellationException)

            assertEquals(emptyList<SyncFailure>(), failures)
            assertTrue(!permissionMissing)
        }

    @Test
    fun `given a failure then only the class name is logged`() =
        runTest {
            runCatching { guard<Unit> { throw IllegalStateException("patient weight 92 kg") } }

            assertTrue(logged.isNotEmpty())
            // A message can carry a health value; the log may only carry the class.
            assertTrue(logged.none { it.contains("92") })
        }

    @Test
    fun `given an expired token then it propagates untouched for the resync to handle`() =
        runTest {
            val thrown = failureOf { guard<Unit> { throw TokenExpiredException("steps") } }

            // Recoverable is not failed: classifying it here would make a condition the resync can
            // repair look like a permanent error and skip the recovery.
            assertTrue(thrown is TokenExpiredException)
            assertEquals(emptyList<SyncFailure>(), failures)
        }

    @Test
    fun `given a remote exception then it is Transient`() =
        runTest {
            val thrown = failureOf { guard<Unit> { throw android.os.RemoteException("binder") } } as SyncRunFailure

            assertEquals(SyncFailure.Transient, thrown.failure)
        }
}
