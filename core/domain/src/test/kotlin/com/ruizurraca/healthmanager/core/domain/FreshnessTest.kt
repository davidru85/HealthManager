package com.ruizurraca.healthmanager.core.domain

import com.ruizurraca.healthmanager.core.testing.FakeClock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

class FreshnessTest {
    private val clock = FakeClock(Instant.parse("2026-12-15T12:00:00Z"))
    private val evaluator = FreshnessEvaluator(clock)

    private fun at(age: Duration): Instant = clock.instant().minus(age)

    @Test
    fun `given null last success then Never`() {
        assertEquals(Freshness.Never, evaluator.evaluate(null))
    }

    @Test
    fun `given 23h59m59s then Fresh`() {
        assertEquals(
            Freshness.Fresh(Duration.ofHours(23).plusSeconds(3599)),
            evaluator.evaluate(at(Duration.ofHours(23).plusSeconds(3599))),
        )
    }

    @Test
    fun `given exactly 24 hours then Fresh`() {
        assertEquals(Freshness.Fresh(Duration.ofHours(24)), evaluator.evaluate(at(Duration.ofHours(24))))
    }

    @Test
    fun `given 24 hours and 1 second then Stale`() {
        assertEquals(
            Freshness.Stale(Duration.ofHours(24).plusSeconds(1)),
            evaluator.evaluate(at(Duration.ofHours(24).plusSeconds(1))),
        )
    }

    @Test
    fun `given future last success then age zero`() {
        assertEquals(Freshness.Fresh(Duration.ZERO), evaluator.evaluate(clock.instant().plusSeconds(60)))
    }

    @Test
    fun `given ages when bucketing then each boundary maps to its bucket`() {
        assertEquals(AgeBucket.JustNow, Duration.ofSeconds(59).toAgeBucket())
        assertEquals(AgeBucket.Minutes(1), Duration.ofSeconds(60).toAgeBucket())
        assertEquals(AgeBucket.Minutes(59), Duration.ofSeconds(3599).toAgeBucket())
        assertEquals(AgeBucket.Hours(1), Duration.ofHours(1).toAgeBucket())
        assertEquals(AgeBucket.Hours(23), Duration.ofHours(23).plusMinutes(59).toAgeBucket())
        assertEquals(AgeBucket.Days(1), Duration.ofHours(24).toAgeBucket())
        assertEquals(AgeBucket.Days(2), Duration.ofHours(49).toAgeBucket())
    }

    @Test
    fun `given a time before local midnight when asking for millis then it is strictly positive`() {
        val millis = millisUntilNextLocalMidnight(Instant.parse("2026-12-15T23:59:59Z"), ZoneId.of("UTC"))

        assertEquals(1000L, millis)
    }

    @Test
    fun `given exactly local midnight when asking for millis then it returns a full day`() {
        val millis = millisUntilNextLocalMidnight(Instant.parse("2026-12-15T00:00:00Z"), ZoneId.of("UTC"))

        assertEquals(Duration.ofDays(1).toMillis(), millis)
    }

    @Test
    fun `given the DST start day in Madrid when asking for millis then the day is 23 hours long`() {
        val millis = millisUntilNextLocalMidnight(Instant.parse("2026-03-28T23:00:00Z"), ZoneId.of("Europe/Madrid"))

        assertEquals(Duration.ofHours(23).toMillis(), millis)
    }

    @Test
    fun `given the DST end day in Madrid when asking for millis then it is 25 hours long`() {
        val millis = millisUntilNextLocalMidnight(Instant.parse("2026-10-24T22:00:00Z"), ZoneId.of("Europe/Madrid"))

        assertEquals(Duration.ofHours(25).toMillis(), millis)
    }
}
