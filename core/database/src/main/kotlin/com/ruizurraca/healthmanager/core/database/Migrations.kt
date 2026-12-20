package com.ruizurraca.healthmanager.core.database

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement

/**
 * Every schema migration, named for its endpoints and applied in order by [buildHealthDatabase].
 *
 * A migration creates exactly what the entities declare, because the Room plugin validates the result
 * against the exported schema: a column that differs by an affinity or a missing index fails the test
 * suite, not the user's device. No data is copied here — the hourly tables start empty and P11-07
 * backfills them from Health Connect.
 */
object Migrations {
    /**
     * Version 1 → 2: the two hourly tables (ADR-024).
     *
     * `CREATE TABLE IF NOT EXISTS` plus the index Room generates for each table. The SQL is not written by
     * hand from memory: it mirrors `1.json`'s formatting for `daily_steps`, and
     * `Migration1To2Test` validates the result against the exported `2.json`, which is the real check.
     */
    val MIGRATION_1_2: Migration =
        object : Migration(1, 2) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.statement(
                    "CREATE TABLE IF NOT EXISTS `hourly_steps` (" +
                        "`local_date` TEXT NOT NULL, " +
                        "`hour` INTEGER NOT NULL, " +
                        "`total` INTEGER NOT NULL, " +
                        "`computed_at_epoch_ms` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`local_date`, `hour`))",
                )
                connection.statement(
                    "CREATE INDEX IF NOT EXISTS `index_hourly_steps_local_date` ON `hourly_steps` (`local_date`)",
                )
                connection.statement(
                    "CREATE TABLE IF NOT EXISTS `hourly_calories` (" +
                        "`local_date` TEXT NOT NULL, " +
                        "`hour` INTEGER NOT NULL, " +
                        "`total_kcal` REAL, " +
                        "`active_kcal` REAL, " +
                        "`computed_at_epoch_ms` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`local_date`, `hour`))",
                )
                connection.statement(
                    "CREATE INDEX IF NOT EXISTS `index_hourly_calories_local_date` ON `hourly_calories` (`local_date`)",
                )
            }
        }

    private fun SQLiteConnection.statement(sql: String) {
        prepare(sql).use(SQLiteStatement::step)
    }
}
