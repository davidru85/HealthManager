package com.ruizurraca.healthmanager.core.database.probe

import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteDriver

@Entity(tableName = "probe_entity")
data class ProbeEntity(
    @PrimaryKey val id: Long,
    val name: String,
)

@Dao
interface ProbeDao {
    @Insert
    suspend fun insert(entity: ProbeEntity)

    @Query("SELECT * FROM probe_entity WHERE id = :id")
    suspend fun findById(id: Long): ProbeEntity?
}

@Database(entities = [ProbeEntity::class], version = 1)
abstract class ProbeDatabase : RoomDatabase() {
    abstract fun probeDao(): ProbeDao
}

/**
 * Opens the in-memory probe database through an injected driver: the same shape P3-05 uses, with no
 * hidden default, so the driver choice stays an explicit dependency in the caller.
 */
fun openProbeDatabase(driver: SQLiteDriver): ProbeDatabase =
    Room
        .inMemoryDatabaseBuilder<ProbeDatabase>()
        .setDriver(driver)
        .build()
