package com.ruizurraca.healthmanager.data.database

import androidx.room.ProvidedTypeConverter
import androidx.room.TypeConverter
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.repository.CrashReporter
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import javax.inject.Inject

@ProvidedTypeConverter
class Converters @Inject constructor(
    private val crashReporter: CrashReporter
) {
    @TypeConverter
    fun fromTimestamp(value: Long?): Instant? {
        return value?.let { Instant.ofEpochMilli(it) }
    }

    @TypeConverter
    fun dateToTimestamp(date: Instant?): Long? {
        return date?.toEpochMilli()
    }

    @TypeConverter
    fun fromHeartRateSampleList(value: List<HealthRecord.HeartRateSample>?): String? {
        return value?.let { Json.encodeToString(it) }
    }

    @TypeConverter
    fun toHeartRateSampleList(value: String?): List<HealthRecord.HeartRateSample>? {
        if (value.isNullOrEmpty()) return emptyList()
        return try {
            Json.decodeFromString(value)
        } catch (e: Exception) {
            crashReporter.logNonFatal(e, "Failed to deserialize HeartRateSample list")
            emptyList()
        }
    }

    @TypeConverter
    fun fromSleepStageList(value: List<HealthRecord.SleepStage>?): String? {
        return value?.let { Json.encodeToString(it) }
    }

    @TypeConverter
    fun toSleepStageList(value: String?): List<HealthRecord.SleepStage>? {
        if (value.isNullOrEmpty()) return emptyList()
        return try {
            Json.decodeFromString(value)
        } catch (e: Exception) {
            crashReporter.logNonFatal(e, "Failed to deserialize SleepStage list")
            emptyList()
        }
    }
}
