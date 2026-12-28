package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.domain.DayAssigner
import com.ruizurraca.healthmanager.core.domain.SleepAssembler
import com.ruizurraca.healthmanager.core.model.SleepDay
import com.ruizurraca.healthmanager.core.model.SleepSession
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The sleep list: one card per recorded session (ADR-026), one bar per merged night (ADR-013). */
class ObserveSleepListUseCaseTest {
    private val clock = FakeClock(Instant.parse("2026-12-15T12:00:00Z"))
    private val zone = ZoneId.of("UTC")
    private val dayAssigner = DayAssigner { zone }
    private val assembler = SleepAssembler(dayAssigner)
    private val sync = FakeSyncRepository()
    private val depths =
        com.ruizurraca.healthmanager.core.testing.fakes
            .FakeHistoryDepthStore()

    private class Repo(
        val data: Flow<List<SleepDay>>,
    ) : com.ruizurraca.healthmanager.core.domain.repository.SleepRepository {
        override fun observeDays(days: ClosedRange<LocalDate>): Flow<List<SleepDay>> = data

        override fun observeDetail(sessionId: String): Flow<com.ruizurraca.healthmanager.core.model.SleepDetail?> =
            kotlinx.coroutines.flow.flowOf(null)
    }

    private fun useCase(days: List<SleepDay>) =
        ObserveSleepListUseCase(
            observeToday = ObserveTodayUseCase(clock) { zone },
            syncRepository = sync,
            sleepRepository = Repo(kotlinx.coroutines.flow.flowOf(days)),
            isNap = assembler::isNap,
            depths = depths,
        )

    private fun session(
        id: String,
        start: Instant,
        end: Instant,
        offset: Int = 0,
    ) = SleepSession(
        id = id,
        title = null,
        start = start,
        startOffsetSeconds = offset,
        end = end,
        endOffsetSeconds = offset,
        originPackage = "com.test",
        wakeDate = dayAssigner.wakeDate(end, offset),
        stages = emptyList(),
    )

    private fun nightSession() =
        session(
            "night",
            Instant.parse("2026-12-14T23:00:00Z"),
            Instant.parse("2026-12-15T07:15:00Z"),
        )

    private fun day(
        date: LocalDate,
        vararg sessions: SleepSession,
    ): SleepDay {
        val assembled = assembler.assemble(sessions.toList()).firstOrNull { it.date == date }
        return assembled ?: SleepDay(date, null, emptyList(), sessions.toList())
    }

    @Test
    fun `given a split night of two sessions when listing then two cards and one chart bar`() =
        runTest {
            val first =
                session("a", Instant.parse("2026-12-14T23:00:00Z"), Instant.parse("2026-12-15T03:00:00Z"))
            val second =
                session("b", Instant.parse("2026-12-15T03:30:00Z"), Instant.parse("2026-12-15T07:00:00Z"))
            val days = assembler.assemble(listOf(first, second))

            useCase(days)().test {
                val content = awaitItem().content!!

                assertEquals(2, content.entries.size)
                assertEquals(1, content.nights.size)
                assertEquals(setOf("a", "b"), content.entries.map { it.sessionId }.toSet())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given sessions ending 07 15 and 09 00 when listing then the newest end is first`() =
        runTest {
            val early =
                session("early", Instant.parse("2026-12-14T23:00:00Z"), Instant.parse("2026-12-15T07:15:00Z"))
            val late =
                session("late", Instant.parse("2026-12-15T01:00:00Z"), Instant.parse("2026-12-15T09:00:00Z"))
            val days = assembler.assemble(listOf(early, late))

            useCase(days)().test {
                assertEquals(listOf("late", "early"), awaitItem().content!!.entries.map { it.sessionId })
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a nap at 14 00 when listing then the card is labelled sleep_nap`() =
        runTest {
            val nap =
                session("nap", Instant.parse("2026-12-15T14:00:00Z"), Instant.parse("2026-12-15T14:40:00Z"))

            useCase(assembler.assemble(listOf(nap)))().test {
                assertEquals(
                    true,
                    awaitItem()
                        .content!!
                        .entries
                        .single()
                        .isNap,
                )
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a night and a nap when listing then only the night is not a nap`() =
        runTest {
            val nap =
                session("nap", Instant.parse("2026-12-15T14:00:00Z"), Instant.parse("2026-12-15T14:40:00Z"))
            val days = assembler.assemble(listOf(nightSession(), nap))

            useCase(days)().test {
                val byId = awaitItem().content!!.entries.associateBy { it.sessionId }
                assertEquals(false, byId.getValue("night").isNap)
                assertEquals(true, byId.getValue("nap").isNap)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a session of 8 h 15 min when listing then the entry duration is the session's own`() =
        runTest {
            useCase(assembler.assemble(listOf(nightSession())))().test {
                assertEquals(
                    Duration.ofMinutes(495),
                    awaitItem()
                        .content!!
                        .entries
                        .single()
                        .duration,
                )
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given nights outside the seven day window when listing then the chart ignores them`() =
        runTest {
            val old =
                session("old", Instant.parse("2026-11-01T23:00:00Z"), Instant.parse("2026-11-02T06:00:00Z"))
            val today = day(TestDates.day(15), nightSession())

            useCase(listOf(today) + assembler.assemble(listOf(old)))().test {
                val content = awaitItem().content!!
                // The out-of-window night is absent from the chart; the in-window one is its only bar.
                assertEquals(setOf(TestDates.day(15)), content.nights.keys)
                assertEquals(2, content.entries.size)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a week with nights when listing then the average ignores dates without a night`() =
        runTest {
            val sevenH =
                session("a", Instant.parse("2026-12-13T23:00:00Z"), Instant.parse("2026-12-14T06:00:00Z"))
            val nineH =
                session("b", Instant.parse("2026-12-14T23:00:00Z"), Instant.parse("2026-12-15T08:00:00Z"))
            val days =
                assembler.assemble(listOf(sevenH, nineH)).filter {
                    it.date in
                        setOf(TestDates.day(14), TestDates.day(15))
                }

            useCase(days)().test {
                assertEquals(Duration.ofHours(8), awaitItem().content!!.average)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given no session in the window then content is null`() =
        runTest {
            useCase(emptyList())().test {
                assertNull(awaitItem().content)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given many sessions then only the window is read`() =
        runTest {
            val repo = RecordingSleepRepository()
            val useCase =
                ObserveSleepListUseCase(
                    observeToday = ObserveTodayUseCase(clock) { zone },
                    syncRepository = sync,
                    sleepRepository = repo,
                    isNap = assembler::isNap,
                    depths = depths,
                )

            useCase().test {
                assertEquals(TestDates.day(15).minusDays(30), repo.observed?.start)
                assertEquals(TestDates.day(15), repo.observed?.endInclusive)
                cancelAndIgnoreRemainingEvents()
            }
        }
}

private class RecordingSleepRepository : com.ruizurraca.healthmanager.core.domain.repository.SleepRepository {
    var observed: ClosedRange<LocalDate>? = null

    override fun observeDays(days: ClosedRange<LocalDate>): Flow<List<SleepDay>> {
        observed = days
        return kotlinx.coroutines.flow.flowOf(emptyList())
    }

    override fun observeDetail(sessionId: String): Flow<com.ruizurraca.healthmanager.core.model.SleepDetail?> =
        kotlinx.coroutines.flow.flowOf(null)
}
