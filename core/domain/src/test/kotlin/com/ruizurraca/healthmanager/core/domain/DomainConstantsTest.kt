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
        assertEquals(Duration.ofDays(365), DomainConstants.DEFAULT_HISTORY_RANGE)
        assertEquals(3, DomainConstants.SYNC_MAX_RETRIES)
        assertEquals(Duration.ofHours(1), DomainConstants.DEFAULT_SYNC_INTERVAL)
        assertEquals(Duration.ofMinutes(15), DomainConstants.MIN_SYNC_INTERVAL)
    }

    @Test
    fun `given the model defaults when comparing with the constants then they agree`() {
        assertEquals(DomainConstants.DEFAULT_SYNC_INTERVAL, AppSettings.DEFAULT_SYNC_INTERVAL)
        assertEquals(DomainConstants.DEFAULT_HISTORY_RANGE, AppSettings.DEFAULT_HISTORY_RANGE)
        assertEquals(DomainConstants.MIN_SYNC_INTERVAL, AppSettings.MIN_SYNC_INTERVAL)
    }
}
