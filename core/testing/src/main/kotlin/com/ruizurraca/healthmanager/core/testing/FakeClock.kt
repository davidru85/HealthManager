package com.ruizurraca.healthmanager.core.testing

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Mutable [Clock] for tests: time only moves when a test calls [advanceBy], and the zone is fixed.
 */
class FakeClock(
    private var current: Instant = Instant.parse("2026-12-15T12:00:00Z"),
    private var zone: ZoneId = ZoneOffset.UTC,
) : Clock() {
    override fun instant(): Instant = current

    override fun getZone(): ZoneId = zone

    override fun withZone(zone: ZoneId): Clock = FakeClock(current, zone)

    fun advanceBy(duration: Duration) {
        current = current.plus(duration)
    }

    fun setTo(instant: Instant) {
        current = instant
    }
}
