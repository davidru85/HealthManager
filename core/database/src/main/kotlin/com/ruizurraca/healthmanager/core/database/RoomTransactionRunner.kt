package com.ruizurraca.healthmanager.core.database

import androidx.room3.RoomDatabase
import androidx.room3.withWriteTransaction

/** Runs the block in Room 3's write transaction. */
class RoomTransactionRunner(
    private val database: RoomDatabase,
) : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> T): T = database.withWriteTransaction { block() }
}
