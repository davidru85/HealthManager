package com.ruizurraca.healthmanager.core.database.converter

import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class ConvertersTest {
    private val converters = Converters()

    @Test
    fun `given a local date when converting to text and back then it is equal`() {
        val date = LocalDate.of(2026, 12, 15)

        assertEquals(date, converters.toLocalDate(converters.fromLocalDate(date)))
    }

    @Test
    fun `given a leap day when round-tripping then it is equal`() {
        val leapDay = LocalDate.of(2028, 2, 29)

        assertEquals(leapDay, converters.toLocalDate(converters.fromLocalDate(leapDay)))
    }

    @Test
    fun `given each health data type when round-tripping then equal`() {
        HealthDataType.entries.forEach { type ->
            assertEquals(type, converters.toHealthDataType(converters.fromHealthDataType(type)))
        }
    }
}
