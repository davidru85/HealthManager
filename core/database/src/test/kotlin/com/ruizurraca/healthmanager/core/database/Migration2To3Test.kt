package com.ruizurraca.healthmanager.core.database

import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The upgrade from version 2 to 3: a bucket is keyed by its start instant (P11-08, ADR-024 amended).
 *
 * Seeding is part of the test: a migration that rebuilds the tables but loses a bucket would pass a
 * schema-only check and destroy the user's hourly history. The old rows had no offset, so the
 * migration carries them with offset 0 and their local date as the instant; the next sync rewrites
 * them. That limit is asserted here rather than hidden.
 */
class Migration2To3Test : MigrationTestBase() {
    @Test
    fun `given version two hourly rows when migrating then every row survives with the new key`() =
        runTest {
            helper.createDatabase(version = 2).apply {
                insert(
                    "INSERT INTO hourly_steps (local_date, hour, total, computed_at_epoch_ms) VALUES (?, ?, ?, ?)",
                    "2026-12-15",
                    9L,
                    420L,
                    7L,
                )
                prepared(
                    "INSERT INTO hourly_calories (local_date, hour, total_kcal, active_kcal, computed_at_epoch_ms) " +
                        "VALUES (?, ?, ?, ?, ?)",
                ) {
                    bindText(1, "2026-12-15")
                    bindLong(2, 9)
                    bindDouble(3, 300.0)
                    bindDouble(4, 120.0)
                    bindLong(5, 7L)
                }
                close()
            }

            val migrated =
                helper.runMigrationsAndValidate(
                    version = 3,
                    migrations = listOf(Migrations.MIGRATION_1_2, Migrations.MIGRATION_2_3),
                )

            migrated.prepare("SELECT local_date, hour, total, utc_offset_seconds FROM hourly_steps").use { statement ->
                assertTrue(statement.step(), "the hourly steps row was lost by the migration")
                assertEquals("2026-12-15", statement.getText(0))
                assertEquals(9L, statement.getLong(1))
                assertEquals(420L, statement.getLong(2))
                // Old rows had no offset: they are carried as offset 0 until a sync rewrites them.
                assertEquals(0L, statement.getLong(3))
            }
            migrated.prepare("SELECT total_kcal, active_kcal FROM hourly_calories").use { statement ->
                assertTrue(statement.step(), "the hourly calories row was lost by the migration")
                assertEquals(300.0, statement.getDouble(0))
                assertEquals(120.0, statement.getDouble(1))
            }
            migrated.close()
        }

    @Test
    fun `given version two rows on adjacent days when migrating then no bucket key collides`() =
        runTest {
            // The old key was day * 1_000_000 + hour * 100_000, so 21st 10h and 22nd 00h were the same
            // integer and the upgrade died on the primary key. Two days is the whole fixture needed.
            helper.createDatabase(version = 2).apply {
                insert(
                    "INSERT INTO hourly_steps (local_date, hour, total, computed_at_epoch_ms) VALUES (?, ?, ?, ?)",
                    "2026-12-21",
                    10L,
                    1L,
                    7L,
                )
                insert(
                    "INSERT INTO hourly_steps (local_date, hour, total, computed_at_epoch_ms) VALUES (?, ?, ?, ?)",
                    "2026-12-22",
                    0L,
                    2L,
                    7L,
                )
                close()
            }

            val migrated =
                helper.runMigrationsAndValidate(
                    version = 3,
                    migrations = listOf(Migrations.MIGRATION_1_2, Migrations.MIGRATION_2_3),
                )

            migrated
                .prepare("SELECT COUNT(*), COUNT(DISTINCT bucket_start_epoch_ms) FROM hourly_steps")
                .use { statement ->
                    assertTrue(statement.step(), "hourly_steps is unreadable after the migration")
                    assertEquals(2L, statement.getLong(0), "a row was lost by the migration")
                    assertEquals(2L, statement.getLong(1), "two rows share one bucket key")
                }
            migrated.close()
        }

    @Test
    fun `given version three then two buckets sharing a local hour are both storable`() =
        runTest {
            // The whole point of the change: the key no longer collapses a repeated wall-clock hour.
            helper.createDatabase(version = 2).close()
            val migrated =
                helper.runMigrationsAndValidate(
                    version = 3,
                    migrations = listOf(Migrations.MIGRATION_1_2, Migrations.MIGRATION_2_3),
                )
            migrated
                .prepare(
                    "INSERT INTO hourly_steps (bucket_start_epoch_ms, local_date, hour, utc_offset_seconds, total, " +
                        "computed_at_epoch_ms) VALUES (?, ?, ?, ?, ?, ?)",
                ).use { statement ->
                    // 2026-10-25 02:00 CEST and 02:00 CET: one real hour apart, same local hour.
                    listOf(1_793_005_200_000L, 1_793_008_800_000L).forEach { instant ->
                        statement.reset()
                        statement.bindLong(1, instant)
                        statement.bindText(2, "2026-10-25")
                        statement.bindLong(3, 2)
                        statement.bindLong(4, 7_200)
                        statement.bindLong(5, 10)
                        statement.bindLong(6, 0)
                        statement.step()
                    }
                }
            migrated.prepare("SELECT COUNT(*) FROM hourly_steps WHERE hour = 2").use { statement ->
                statement.step()
                assertEquals(2L, statement.getLong(0))
            }
            migrated.close()
        }

    private fun androidx.sqlite.SQLiteConnection.insert(
        sql: String,
        vararg values: Any,
    ) {
        prepared(sql) {
            values.forEachIndexed { index, value ->
                when (value) {
                    is String -> bindText(index + 1, value)
                    is Long -> bindLong(index + 1, value)
                    is Double -> bindDouble(index + 1, value)
                    else -> error("unsupported bind type: ${value::class}")
                }
            }
        }
    }

    private fun androidx.sqlite.SQLiteConnection.prepared(
        sql: String,
        bind: androidx.sqlite.SQLiteStatement.() -> Unit,
    ) {
        prepare(sql).use { statement ->
            statement.bind()
            statement.step()
        }
    }
}
