package com.ruizurraca.healthmanager.core.database.access

import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Opens the database once, under a mutex, and propagates any failure to the caller. */
class LazyDatabaseAccess(
    private val opener: DatabaseOpener,
    transactionRunner: ((HealthDatabase) -> TransactionRunner)? = null,
) : DatabaseAccess {
    private val transactionRunner: (HealthDatabase) -> TransactionRunner =
        transactionRunner ?: { RoomTransactionRunner(it) }

    private val mutex = Mutex()

    @Volatile
    private var database: HealthDatabase? = null

    private suspend fun healthDatabase(): HealthDatabase {
        database?.let { return it }
        return mutex.withLock {
            database ?: opener.open().also { database = it }
        }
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
