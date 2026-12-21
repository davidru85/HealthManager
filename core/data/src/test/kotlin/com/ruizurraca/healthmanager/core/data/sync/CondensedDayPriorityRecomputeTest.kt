package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.LocalDate
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class CondensedDayPriorityRecomputeTest {
    @Test
    fun `given a fully condensed day then it is listed for recomputation`() =
        runTest {
            val database =
                Room
                    .inMemoryDatabaseBuilder<HealthDatabase>()
                    .setDriver(AndroidSQLiteDriver())
                    .build()
            val day = LocalDate.of(2026, 10, 1)
            database.heartRateRetentionDao().insertBuckets(
                listOf(
                    HeartRateBucketEntity(
                        originPackage = "com.watch",
                        bucketStartEpochMs = Instant.parse("2026-10-01T10:00:00Z").toEpochMilli(),
                        localDate = day,
                        minBpm = 60,
                        bpmSum = 700,
                        avgBpm = 70,
                        maxBpm = 80,
                        samplesCount = 10,
                    ),
                ),
            )

            assertEquals(listOf(day), database.heartRateDao().distinctDates())
            database.close()
        }
}
