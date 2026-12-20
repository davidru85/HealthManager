package com.ruizurraca.healthmanager.core.database

import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The upgrade from the shipped version 1 to version 2: two new tables, and every existing row still there.
 *
 * Seeding is part of the test on purpose: a migration that creates the tables but loses a daily row would
 * pass a schema-validation-only test and destroy the user's history.
 */
class Migration1To2Test : MigrationTestBase() {
    @Test
    fun `given a version one database when migrating to two then both hourly tables exist and no row is lost`() =
        runTest {
            helper.createDatabase(version = 1).apply {
                insert(
                    "INSERT INTO daily_steps (local_date, total, computed_at_epoch_ms) VALUES (?, ?, ?)",
                    "2026-12-15",
                    4210L,
                    1L,
                )
                prepared(
                    "INSERT INTO daily_calories (local_date, total_kcal, active_kcal, computed_at_epoch_ms) " +
                        "VALUES (?, ?, ?, ?)",
                ) {
                    bindText(1, "2026-12-15")
                    bindDouble(2, 2100.5)
                    bindDouble(3, 480.25)
                    bindLong(4, 1L)
                }
                close()
            }

            val migrated =
                helper.runMigrationsAndValidate(version = 2, migrations = listOf(Migrations.MIGRATION_1_2))

            val tables = mutableSetOf<String>()
            migrated.prepare("SELECT name FROM sqlite_master WHERE type = 'table'").use { statement ->
                while (statement.step()) tables += statement.getText(0)
            }
            assertTrue(tables.contains("hourly_steps"), "hourly_steps missing: $tables")
            assertTrue(tables.contains("hourly_calories"), "hourly_calories missing: $tables")

            migrated.prepare(SELECT_TOTAL).use { statement ->
                assertTrue(statement.step(), "the daily steps row was lost by the migration")
                assertEquals(4210L, statement.getLong(0))
            }
            migrated.prepare(SELECT_ACTIVE).use { statement ->
                assertTrue(statement.step(), "the daily calories row was lost by the migration")
                assertEquals(480.25, statement.getDouble(0))
            }
            migrated.close()
        }

    private companion object {
        const val SELECT_TOTAL = "SELECT total FROM daily_steps WHERE local_date = '2026-12-15'"
        const val SELECT_ACTIVE = "SELECT active_kcal FROM daily_calories WHERE local_date = '2026-12-15'"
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

    @Test
    fun `given the migrated database when reading sqlite_master then both hourly indices exist`() =
        runTest {
            helper.createDatabase(version = 1).close()

            val migrated =
                helper.runMigrationsAndValidate(version = 2, migrations = listOf(Migrations.MIGRATION_1_2))

            val indices = mutableSetOf<String>()
            migrated.prepare("SELECT name FROM sqlite_master WHERE type = 'index'").use { statement ->
                while (statement.step()) indices += statement.getText(0)
            }
            assertTrue(
                indices.containsAll(setOf("index_hourly_steps_local_date", "index_hourly_calories_local_date")),
                "missing hourly indices: $indices",
            )
            migrated.close()
        }
}
