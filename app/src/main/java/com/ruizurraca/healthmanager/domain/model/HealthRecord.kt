package com.ruizurraca.healthmanager.domain.model

import java.time.Instant
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object InstantSerializer : KSerializer<Instant> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("Instant", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: Instant) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): Instant = Instant.parse(decoder.decodeString())
}

sealed interface HealthRecord {
    val id: String
    val lastModifiedTime: Instant
    val packageName: String

    data class Steps(
        override val id: String,
        override val lastModifiedTime: Instant,
        override val packageName: String,
        val startTime: Instant,
        val endTime: Instant,
        val count: Long
    ) : HealthRecord

    data class Weight(
        override val id: String,
        override val lastModifiedTime: Instant,
        override val packageName: String,
        val time: Instant,
        val weightKg: Double
    ) : HealthRecord

    data class BodyFat(
        override val id: String,
        override val lastModifiedTime: Instant,
        override val packageName: String,
        val time: Instant,
        val percentage: Double
    ) : HealthRecord

    data class Sleep(
        override val id: String,
        override val lastModifiedTime: Instant,
        override val packageName: String,
        val startTime: Instant,
        val endTime: Instant,
        val durationMinutes: Long,
        val stages: List<SleepStage> = emptyList()
    ) : HealthRecord

    /**
     * A single contiguous sleep phase within a [Sleep] session, mirroring
     * Health Connect's SleepSessionRecord.Stage.
     */
    @kotlinx.serialization.Serializable
    data class SleepStage(
        val type: SleepStageType,
        val startTime: @kotlinx.serialization.Serializable(with = InstantSerializer::class) Instant,
        val endTime: @kotlinx.serialization.Serializable(with = InstantSerializer::class) Instant,
        val durationMinutes: Long
    )

    enum class SleepStageType {
        AWAKE,
        SLEEPING,
        OUT_OF_BED,
        LIGHT,
        DEEP,
        REM,
        UNKNOWN
    }

    @kotlinx.serialization.Serializable
    data class HeartRate(
        override val id: String,
        override val lastModifiedTime: @kotlinx.serialization.Serializable(with = InstantSerializer::class) Instant,
        override val packageName: String,
        val startTime: @kotlinx.serialization.Serializable(with = InstantSerializer::class) Instant,
        val endTime: @kotlinx.serialization.Serializable(with = InstantSerializer::class) Instant,
        val minBpm: Int,
        val maxBpm: Int,
        val avgBpm: Int,
        val samples: List<HeartRateSample>
    ) : HealthRecord

    @kotlinx.serialization.Serializable
    data class HeartRateSample(
        val time: @kotlinx.serialization.Serializable(with = InstantSerializer::class) Instant,
        val bpm: Int
    )


    data class Calories(
        override val id: String,
        override val lastModifiedTime: Instant,
        override val packageName: String,
        val startTime: Instant,
        val endTime: Instant,
        val calories: Double,
        val type: CalorieType
    ) : HealthRecord {
        enum class CalorieType {
            ACTIVE, BASAL
        }
    }

    data class ExerciseActivity(
        override val id: String,
        override val lastModifiedTime: Instant,
        override val packageName: String,
        val startTime: Instant,
        val endTime: Instant,
        val exerciseType: String,
        val title: String?,
        val notes: String?
    ) : HealthRecord
}
