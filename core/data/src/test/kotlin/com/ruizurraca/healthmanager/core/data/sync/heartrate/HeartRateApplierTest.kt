package com.ruizurraca.healthmanager.core.data.sync.heartrate

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateSample
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The heart-rate block: a series and its samples land together, every sample keeps its own day, and
 * a deletion reports the days it used to occupy so the summary can clear them.
 */
@RunWith(RobolectricTestRunner::class)
class HeartRateApplierTest {
    private fun database(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun access(db: HealthDatabase): DatabaseAccess = LazyDatabaseAccess(DatabaseOpener { db })

    private val utc = ZoneId.of("UTC")

    private fun series(
        id: String = "s1",
        start: Instant = Instant.parse("2026-12-16T22:00:00Z"),
        offset: Int? = 0,
        samples: List<Instant> = listOf(Instant.parse("2026-12-16T22:30:00Z")),
    ) = HcHeartRateRecord(
        id = id,
        lastModified = Instant.parse("2026-12-16T23:00:00Z"),
        originPackage = "com.test",
        start = start,
        startOffsetSeconds = offset,
        end = start.plusSeconds(3_600),
        endOffsetSeconds = offset,
        samples = samples.map { HcHeartRateSample(time = it, bpm = 60) },
    )

    private fun page(vararg records: HcRecord) = HcRecordsPage(records = records.toList(), nextPageToken = null)

    @Test
    fun `given one series then its header and samples are stored together`() =
        runTest {
            val db = database()
            val applier = HeartRateApplier(access(db)) { utc }

            val result = applier.apply(page(series()))

            assertEquals(1, result.written)
            assertEquals(1, db.heartRateDao().samplesForDates(listOf(LocalDate.of(2026, 12, 16))).size)
        }

    @Test
    fun `given a sample in another offset then it belongs to the day the writer saw`() =
        runTest {
            val db = database()
            val applier = HeartRateApplier(access(db)) { utc }
            // 23:30Z with a +2h offset is 01:30 on the 17th for the writer.
            val record =
                series(
                    start = Instant.parse("2026-12-16T22:30:00Z"),
                    offset = 7_200,
                    samples = listOf(Instant.parse("2026-12-16T23:30:00Z")),
                )

            applier.apply(page(record))

            assertEquals(1, db.heartRateDao().samplesForDates(listOf(LocalDate.of(2026, 12, 17))).size)
        }

    @Test
    fun `given a null offset then the device zone decides the day`() =
        runTest {
            val db = database()
            val tokyo = ZoneId.of("Asia/Tokyo")
            val applier = HeartRateApplier(access(db)) { tokyo }
            val record =
                series(
                    start = Instant.parse("2026-12-16T22:00:00Z"),
                    offset = null,
                    samples = listOf(Instant.parse("2026-12-16T23:30:00Z")),
                )

            applier.apply(page(record))

            assertEquals(1, db.heartRateDao().samplesForDates(listOf(LocalDate.of(2026, 12, 17))).size)
        }

    @Test
    fun `given a re-upsert then the old samples are replaced, not merged`() =
        runTest {
            val db = database()
            val applier = HeartRateApplier(access(db)) { utc }
            applier.apply(page(series(samples = listOf(Instant.parse("2026-12-16T22:30:00Z")))))

            applier.apply(
                page(
                    series(
                        samples =
                            listOf(
                                Instant.parse("2026-12-16T22:40:00Z"),
                                Instant.parse("2026-12-16T22:50:00Z"),
                            ),
                    ),
                ),
            )

            assertEquals(2, db.heartRateDao().samplesForDates(listOf(LocalDate.of(2026, 12, 16))).size)
        }

    @Test
    fun `given a deletion then the days it occupied are reported dirty`() =
        runTest {
            val db = database()
            val applier = HeartRateApplier(access(db)) { utc }
            applier.apply(page(series()))

            // A changes page carries ids only: the record type is absent, so the id is a deletion.
            val result =
                applier.apply(
                    com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage(
                        upserts = emptyList(),
                        deletedIds = listOf("s1"),
                        nextToken = "t",
                        hasMore = false,
                        tokenExpired = false,
                    ),
                )

            assertEquals(1, result.deleted)
            assertEquals(setOf(LocalDate.of(2026, 12, 16)), result.dirtyDays)
            assertEquals(emptyList(), db.heartRateDao().samplesForDates(listOf(LocalDate.of(2026, 12, 16))))
            assertEquals(emptyList(), db.heartRateDao().seriesDates("s1"))
        }
}
