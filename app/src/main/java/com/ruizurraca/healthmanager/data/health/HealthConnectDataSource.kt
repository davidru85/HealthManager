package com.ruizurraca.healthmanager.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HealthConnectDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun getSdkStatus(): Int {
        return HealthConnectClient.getSdkStatus(context)
    }

    fun isSdkAvailable(): Boolean {
        return getSdkStatus() == HealthConnectClient.SDK_AVAILABLE
    }

    fun getClient(): HealthConnectClient? {
        return if (isSdkAvailable()) {
            HealthConnectClient.getOrCreate(context)
        } else {
            null
        }
    }

    val requiredPermissions = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getReadPermission(BodyFatRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(BasalMetabolicRateRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        "android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND",
        "android.permission.health.READ_HEALTH_DATA_HISTORY"
    )

    suspend fun hasAllPermissions(client: HealthConnectClient): Boolean {
        val granted = client.permissionController.getGrantedPermissions()
        // Background and history permissions can sometimes be denied while typical reads are accepted,
        // so we check if the core read permissions are all granted.
        val corePermissions = requiredPermissions.filter {
            !it.contains("BACKGROUND") && !it.contains("HISTORY")
        }.toSet()
        return granted.containsAll(corePermissions)
    }

    /**
     * True only when `READ_HEALTH_DATA_HISTORY` is actually granted. Used to decide whether an
     * initial sync may request the 2-year range or must fall back to the 30-day HC limit.
     * Returns `false` when the SDK is unavailable or the permission is missing.
     */
    suspend fun hasHistoryPermission(): Boolean =
        getClient()?.permissionController?.getGrantedPermissions()
            ?.contains(HISTORY_PERMISSION) == true

    /**
     * True only when `READ_HEALTH_DATA_IN_BACKGROUND` is actually granted. Without it the periodic
     * [SyncWorker] cannot read unattended; callers should fall back to a foreground refresh.
     */
    suspend fun hasBackgroundReadPermission(): Boolean =
        getClient()?.permissionController?.getGrantedPermissions()
            ?.contains(BACKGROUND_PERMISSION) == true

    private companion object {
        private const val HISTORY_PERMISSION = "android.permission.health.READ_HEALTH_DATA_HISTORY"
        private const val BACKGROUND_PERMISSION = "android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND"
    }
}
