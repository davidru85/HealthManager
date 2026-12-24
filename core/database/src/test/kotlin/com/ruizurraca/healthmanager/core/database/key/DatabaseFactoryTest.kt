package com.ruizurraca.healthmanager.core.database.key

import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.buildHealthDatabase
import com.ruizurraca.healthmanager.core.database.entity.DailyStepsEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class DatabaseFactoryTest {
    @Test
    fun `given an injected driver when building then a row round-trips`() =
        runBlocking {
            val database: HealthDatabase =
                buildHealthDatabase(
                    context = RuntimeEnvironment.getApplication(),
                    name = "factory-test.db",
                    driver = AndroidSQLiteDriver(),
                    queryContext = UnconfinedTestDispatcher(),
                )
            val day = LocalDate.of(2026, 12, 15)

            database.stepsDao().upsertDaily(listOf(DailyStepsEntity(day, 10, 1)))

            val rows = database.stepsDao().observeDaily(day, day).first()

            assertEquals(1, rows.size)
            database.close()
        }
}
