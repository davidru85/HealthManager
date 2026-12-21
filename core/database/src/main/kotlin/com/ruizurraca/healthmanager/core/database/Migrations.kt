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

    /**
     * Version 2 → 3: a bucket is keyed by its real start instant (P11-08, ADR-024 amended).
     *
     * SQLite cannot change a primary key in place, so each table is rebuilt. Old rows knew only the
     * local hour and no offset, so they are carried over with `utc_offset_seconds = 0` and the stored
     * local date as the instant: non-destructive, but not faithful. The next sync of a day rewrites
     * them with their true instant; until then a DST day may be shifted. That limit is documented in
     * the ADR, not hidden.
     *
     * The instant is `strftime` of the stored date and hour, not a hand-rolled `day * k + hour * j`
     * packing: that packing used `hour * 100_000` under `day * 1_000_000`, so 21st 10h and 22nd 00h
     * were the same integer and the upgrade aborted on the new primary key.
     */
    val MIGRATION_2_3: Migration =
        object : Migration(2, 3) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.statement(
                    "CREATE TABLE `hourly_steps_new` (" +
                        "`bucket_start_epoch_ms` INTEGER NOT NULL, " +
                        "`local_date` TEXT NOT NULL, `hour` INTEGER NOT NULL, " +
                        "`utc_offset_seconds` INTEGER NOT NULL, `total` INTEGER NOT NULL, " +
                        "`computed_at_epoch_ms` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`bucket_start_epoch_ms`))",
                )
                connection.statement(
                    "INSERT INTO `hourly_steps_new` " +
                        "SELECT CAST(strftime('%s', `local_date` || ' ' || " +
                        "printf('%02d:00:00', `hour`)) AS INTEGER) * 1000, " +
                        "`local_date`, `hour`, 0, `total`, `computed_at_epoch_ms` FROM `hourly_steps`",
                )
                connection.statement("DROP TABLE `hourly_steps`")
                connection.statement("ALTER TABLE `hourly_steps_new` RENAME TO `hourly_steps`")
                connection.statement(
                    "CREATE INDEX IF NOT EXISTS `index_hourly_steps_local_date` ON `hourly_steps` (`local_date`)",
                )
                connection.statement(
                    "CREATE TABLE `hourly_calories_new` (" +
                        "`bucket_start_epoch_ms` INTEGER NOT NULL, " +
                        "`local_date` TEXT NOT NULL, `hour` INTEGER NOT NULL, " +
                        "`utc_offset_seconds` INTEGER NOT NULL, `total_kcal` REAL, " +
                        "`active_kcal` REAL, `computed_at_epoch_ms` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`bucket_start_epoch_ms`))",
                )
                connection.statement(
                    "INSERT INTO `hourly_calories_new` " +
                        "SELECT CAST(strftime('%s', `local_date` || ' ' || " +
                        "printf('%02d:00:00', `hour`)) AS INTEGER) * 1000, " +
                        "`local_date`, `hour`, 0, `total_kcal`, `active_kcal`, `computed_at_epoch_ms` " +
                        "FROM `hourly_calories`",
                )
                connection.statement("DROP TABLE `hourly_calories`")
                connection.statement("ALTER TABLE `hourly_calories_new` RENAME TO `hourly_calories`")
                connection.statement(
                    "CREATE INDEX IF NOT EXISTS `index_hourly_calories_local_date` ON `hourly_calories` (`local_date`)",
                )
            }
        }

    private fun SQLiteConnection.statement(sql: String) {
        prepare(sql).use(SQLiteStatement::step)
    }
}
