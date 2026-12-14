package com.ruizurraca.healthmanager.core.database.entity

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import androidx.room3.Relation
import java.time.LocalDate

@Entity(tableName = "sleep_session", indices = [Index("wake_date")])
data class SleepSessionEntity(
    @PrimaryKey @ColumnInfo(name = "hc_id") val hcId: String,
    @ColumnInfo(name = "start_epoch_ms") val startEpochMs: Long,
    @ColumnInfo(name = "start_offset_s") val startOffsetSeconds: Int?,
    @ColumnInfo(name = "end_epoch_ms") val endEpochMs: Long,
    @ColumnInfo(name = "end_offset_s") val endOffsetSeconds: Int?,
    @ColumnInfo(name = "title") val title: String?,
    @ColumnInfo(name = "origin_package") val originPackage: String,
    @ColumnInfo(name = "last_modified_epoch_ms") val lastModifiedEpochMs: Long,
    @ColumnInfo(name = "wake_date") val wakeDate: LocalDate,
    @ColumnInfo(name = "duplicate_of") val duplicateOf: String?,
)

@Entity(
    tableName = "sleep_stage",
    primaryKeys = ["session_hc_id", "start_epoch_ms"],
    indices = [Index("session_hc_id")],
    foreignKeys = [
        ForeignKey(
            entity = SleepSessionEntity::class,
            parentColumns = ["hc_id"],
            childColumns = ["session_hc_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class SleepStageEntity(
    @ColumnInfo(name = "session_hc_id") val sessionHcId: String,
    @ColumnInfo(name = "start_epoch_ms") val startEpochMs: Long,
    @ColumnInfo(name = "end_epoch_ms") val endEpochMs: Long,
    @ColumnInfo(name = "stage_type") val stageType: String,
)

data class SleepSessionWithStages(
    @Embedded val session: SleepSessionEntity,
    @Relation(parentColumns = ["hc_id"], entityColumns = ["session_hc_id"])
    val stages: List<SleepStageEntity>,
)
