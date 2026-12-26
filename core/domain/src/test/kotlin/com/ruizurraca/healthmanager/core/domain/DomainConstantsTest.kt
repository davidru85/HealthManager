package com.ruizurraca.healthmanager.core.domain

import com.ruizurraca.healthmanager.core.model.AppSettings
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

class DomainConstantsTest {
    @Test
    fun `given the pass one constants then each equals its documented value`() {
        assertEquals(Duration.ofMinutes(5), DomainConstants.INCREMENTAL_THROTTLE)
        assertEquals(Duration.ofHours(24), DomainConstants.STALE_AFTER)
        assertEquals(Duration.ofDays(25), DomainConstants.EXPIRY_REMINDER_AFTER)
        assertEquals(Duration.ofDays(7), DomainConstants.IMPORT_BLOCK)
        assertEquals(Duration.ofDays(31), DomainConstants.AGGREGATE_MAX_RANGE)
        assertEquals(Duration.ofDays(30), DomainConstants.NO_HISTORY_WINDOW)
        assertEquals(Duration.ofDays(30), DomainConstants.INITIAL_IMPORT_RANGE)
        assertEquals(Duration.ofDays(365), DomainConstants.DEFAULT_HISTORY_RANGE)
        assertEquals(3, DomainConstants.SYNC_MAX_RETRIES)
        assertEquals(Duration.ofHours(1), DomainConstants.DEFAULT_SYNC_INTERVAL)
        assertEquals(Duration.ofMinutes(15), DomainConstants.MIN_SYNC_INTERVAL)
        assertEquals(500, DomainConstants.IN_CLAUSE_CHUNK)
        assertEquals(Duration.ofDays(30), DomainConstants.HR_DETAIL_RETENTION)
        assertEquals(Duration.ofMinutes(5), DomainConstants.HR_BUCKET)
        assertEquals(0.5, DomainConstants.SLEEP_OVERLAP_THRESHOLD)
        assertEquals(Duration.ofMinutes(10), DomainConstants.WEIGHT_DUPLICATE_WINDOW)
        assertEquals(Duration.ofMinutes(1), DomainConstants.HR_MINUTE_WINDOW)
        assertEquals(java.time.LocalTime.of(9, 0), DomainConstants.NAP_START_FROM)
        assertEquals(java.time.LocalTime.of(20, 0), DomainConstants.NAP_START_TO)
        assertEquals(Duration.ofHours(3), DomainConstants.NAP_MAX_DURATION)
        assertEquals(Duration.ofHours(2), DomainConstants.SPLIT_NIGHT_MAX_GAP)
        assertEquals(Duration.ofDays(7), DomainConstants.REMINDER_MIN_INTERVAL)
        assertEquals(Duration.ofSeconds(60), DomainConstants.SLEEP_CROSSCHECK_TOLERANCE)
        assertEquals(1000, DomainConstants.READ_PAGE_SIZE)
        assertEquals(0, DomainConstants.GENERIC_EXERCISE_TYPE_CODE)
        assertEquals(Duration.ofMillis(500), DomainConstants.STARTUP_BUDGET)
    }

    @Test
    fun `given the model defaults when comparing with the constants then they agree`() {
        assertEquals(DomainConstants.DEFAULT_SYNC_INTERVAL, AppSettings.DEFAULT_SYNC_INTERVAL)
        assertEquals(DomainConstants.DEFAULT_HISTORY_RANGE, AppSettings.DEFAULT_HISTORY_RANGE)
        assertEquals(DomainConstants.MIN_SYNC_INTERVAL, AppSettings.MIN_SYNC_INTERVAL)
    }
}
