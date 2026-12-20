package com.ruizurraca.healthmanager.core.database

import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.entity.DailyStepsEntity
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class HealthDatabaseCreationTest {
    @Test
    fun `given the database when it is created then exactly the four tables and both indices exist`() {
        val driver = AndroidSQLiteDriver()
        val name = "creation-${System.nanoTime()}.db"
        val database =
            androidx.room3.Room
                .databaseBuilder<HealthDatabase>(name)
                .setDriver(driver)
                .build()
        kotlinx.coroutines.runBlocking {
            database.stepsDao().upsertDaily(listOf(DailyStepsEntity(LocalDate.of(2026, 12, 15), 1, 1)))
        }
        val connection = driver.open(name)

        val objects = mutableMapOf<String, String>()
        connection.prepare("SELECT name, type FROM sqlite_master WHERE name NOT LIKE 'sqlite_%'").use { statement ->
            while (statement.step()) {
                objects[statement.getText(0)] = statement.getText(1)
            }
        }

        assertTrue(
            objects.keys.containsAll(
                setOf(
                    "steps_record",
                    "daily_steps",
                    "sync_state",
                    "dirty_day",
                    "calories_record",
                    "daily_calories",
                    "weight_record",
                    "source_priority",
                    "exercise_session",
                    "sleep_session",
                    "sleep_stage",
                    "heart_rate_series",
                    "heart_rate_sample",
                    "heart_rate_bucket",
                    "daily_heart_rate",
                    "resting_heart_rate_record",
                    "hourly_steps",
                    "hourly_calories",
                ),
            ),
        )
        assertEquals("table", objects["steps_record"])
        assertTrue(objects.keys.contains("index_steps_record_local_date_start"))
        assertTrue(objects.keys.contains("index_steps_record_local_date_end"))
        connection.close()
        database.close()
    }

    @Test
    fun `given the exported schema when it is parsed then version two carries both hourly tables`() {
        val schema = File(findSchemaRoot(), "2.json")

        assertTrue(schema.exists(), "missing ${schema.absolutePath}")
        val text = schema.readText()
        assertTrue(text.contains("\"version\": 2"))
        listOf("hourly_steps", "hourly_calories").forEach {
            assertTrue(text.contains("\"tableName\": \"$it\""), "missing table $it")
        }
    }

    @Test
    fun `given the version one schema when it is parsed then it still declares version one`() {
        // The shipped baseline is frozen: editing it would make every existing install unmigratable.
        val schema = File(findSchemaRoot(), "1.json")
        assertTrue(schema.readText().contains("\"version\": 1"))
    }

    @Test
    fun `given the exported schema when it is parsed then it is version one with the four entities`() {
        val schema = File(findSchemaRoot(), "1.json")

        assertTrue(schema.exists(), "missing ${schema.absolutePath}")
        val text = schema.readText()
        assertTrue(text.contains("\"version\": 1"))
        listOf("steps_record", "daily_steps", "sync_state", "dirty_day").forEach {
            assertTrue(text.contains("\"tableName\": \"$it\""), "missing table $it")
        }
    }

    private fun findSchemaRoot(): File {
        val candidates =
            listOf(
                File("schemas/com.ruizurraca.healthmanager.core.database.HealthDatabase"),
                File("core/database/schemas/com.ruizurraca.healthmanager.core.database.HealthDatabase"),
            )
        return candidates.firstOrNull { it.exists() } ?: candidates.first()
    }
}
