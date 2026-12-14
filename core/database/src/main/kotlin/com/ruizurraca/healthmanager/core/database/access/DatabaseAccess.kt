package com.ruizurraca.healthmanager.core.database.access

import com.ruizurraca.healthmanager.core.database.HealthDatabase
import kotlinx.coroutines.flow.Flow

/**
 * The only boundary through which repositories reach Room: reads, writes and observation. No
 * transaction is held while a flow is collected.
 */
interface DatabaseAccess {
    suspend fun <T> read(block: suspend (HealthDatabase) -> T): T

    suspend fun <T> write(block: suspend (HealthDatabase) -> T): T

    fun <T> observe(query: (HealthDatabase) -> Flow<T>): Flow<T>
}
