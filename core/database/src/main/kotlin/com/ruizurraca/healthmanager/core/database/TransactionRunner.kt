package com.ruizurraca.healthmanager.core.database

/** Runs a block in one database transaction; any exception rolls the whole block back. */
interface TransactionRunner {
    suspend fun <T> run(block: suspend () -> T): T
}
