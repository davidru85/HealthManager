package com.ruizurraca.healthmanager.core.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.ruizurraca.healthmanager.core.database.entity.SourcePriorityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SourcePriorityDao {
    // The origin name breaks equal ranks: without it SQLite returns insertion order, and two runs
    // with the same data could pick different winners for the same bucket.
    @Query("SELECT origin_package FROM source_priority WHERE data_type = :type ORDER BY rank, origin_package")
    fun observe(type: String): Flow<List<String>>

    @Query("SELECT MAX(rank) FROM source_priority WHERE data_type = :type")
    suspend fun maxRank(type: String): Int?

    @Upsert
    suspend fun upsert(rows: List<SourcePriorityEntity>)

    // The origin name breaks equal ranks: without it SQLite returns insertion order, and two runs
    // with the same data could pick different winners for the same bucket.
    @Query("SELECT origin_package FROM source_priority WHERE data_type = :type ORDER BY rank, origin_package")
    suspend fun ordered(type: String): List<String>

    @Query("DELETE FROM source_priority WHERE data_type = :type")
    suspend fun clear(type: String)
}
