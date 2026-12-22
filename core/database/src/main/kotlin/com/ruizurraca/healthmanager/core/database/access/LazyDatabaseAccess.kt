package com.ruizurraca.healthmanager.core.database.access

import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.key.DatabaseKeyLostException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Opens the database once, under a mutex, and propagates any failure to the caller.
 *
 * Room builds eagerly and opens lazily: `databaseBuilder(...).build()` creates no file and the first query
 * is what opens it (measured on the device during P9-06). Key-loss recovery therefore happens where the key
 * is read, before this class is handed a database; here only the outcome is classified, so a failure keeps
 * every database byte on disk (SC-56).
 */
class LazyDatabaseAccess(
    private val opener: DatabaseOpener,
    transactionRunner: ((HealthDatabase) -> TransactionRunner)? = null,
    private val openStates: DatabaseOpenStateStore? = null,
) : DatabaseAccess {
    private val transactionRunner: (HealthDatabase) -> TransactionRunner =
        transactionRunner ?: { RoomTransactionRunner(it) }

    private val mutex = Mutex()

    @Volatile
    private var database: HealthDatabase? = null

    private suspend fun healthDatabase(): HealthDatabase {
        database?.let { return it }
        return mutex.withLock {
            database ?: openOnce().also { database = it }
        }
    }

    private suspend fun openOnce(): HealthDatabase =
        try {
            val opened = opener.open()
            openStates?.record(DatabaseOpenState.OPEN)
            opened
        } catch (cancelled: CancellationException) {
            // Cancellation is control flow: neither an open failure nor something to classify.
            throw cancelled
        } catch (keyLost: DatabaseKeyLostException) {
            openStates?.record(DatabaseOpenState.KEY_LOST)
            throw keyLost
        } catch (expected: androidx.sqlite.SQLiteException) {
            openStates?.record(DatabaseOpenState.OPEN_FAILED)
            throw expected
        } catch (expected: java.io.IOException) {
            openStates?.record(DatabaseOpenState.OPEN_FAILED)
            throw expected
        }

    override suspend fun <T> read(block: suspend (HealthDatabase) -> T): T = block(healthDatabase())

    override suspend fun <T> write(block: suspend (HealthDatabase) -> T): T {
        val db = healthDatabase()
        return transactionRunner(db).run { block(db) }
    }

    override fun <T> observe(query: (HealthDatabase) -> Flow<T>): Flow<T> =
        flow {
            emitAll(read { query(it) })
        }
}
