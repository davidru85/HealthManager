package com.ruizurraca.healthmanager.data.database

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.repository.CrashReporter
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class ConvertersTest {

    private val crashReporter: CrashReporter = mockk(relaxed = true)
    private val converters = Converters(crashReporter)

    @Test
    fun timestampRoundTrip() {
        val instant = Instant.ofEpochMilli(1_700_000_000_000)
        val millis = converters.dateToTimestamp(instant)
        assertEquals(instant, converters.fromTimestamp(millis))
    }

    @Test
    fun timestampHandlesNull() {
        assertNull(converters.dateToTimestamp(null))
        assertNull(converters.fromTimestamp(null))
    }

    @Test
    fun heartRateSampleListRoundTrip() {
        val samples = listOf(
            HealthRecord.HeartRateSample(Instant.parse("2026-05-15T10:00:00Z"), 72),
            HealthRecord.HeartRateSample(Instant.parse("2026-05-15T10:01:00Z"), 80)
        )
        val json = converters.fromHeartRateSampleList(samples)
        assertEquals(samples, converters.toHeartRateSampleList(json))
    }

    @Test
    fun heartRateSampleListHandlesNull() {
        assertNull(converters.fromHeartRateSampleList(null))
        assertEquals(emptyList<HealthRecord.HeartRateSample>(), converters.toHeartRateSampleList(null))
    }
}
