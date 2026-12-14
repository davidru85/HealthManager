package com.ruizurraca.healthmanager.core.database.converter

import androidx.room3.ColumnTypeConverter
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate

/** The only two column converters in the schema: ISO local dates and the data-type enum. */
class Converters {
    @ColumnTypeConverter
    fun toLocalDate(value: String): LocalDate = LocalDate.parse(value)

    @ColumnTypeConverter
    fun fromLocalDate(date: LocalDate): String = date.toString()

    @ColumnTypeConverter
    fun toHealthDataType(value: String): HealthDataType = HealthDataType.valueOf(value)

    @ColumnTypeConverter
    fun fromHealthDataType(type: HealthDataType): String = type.name
}
