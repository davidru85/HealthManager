package com.ruizurraca.healthmanager.core.healthconnect

import androidx.health.connect.client.HealthConnectClient

/**
 * Lazily creates the client, only while the SDK is available; an unknown status is unavailable and a
 * failing factory yields null for that call instead of caching a false availability.
 */
class HealthConnectClientProvider(
    private val sdkStatus: () -> Int,
    private val clientFactory: () -> HealthConnectClient,
) {
    @Volatile
    private var cached: HealthConnectClient? = null

    fun availability(): HcAvailability =
        when (sdkStatus()) {
            HealthConnectClient.SDK_AVAILABLE -> HcAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HcAvailability.UPDATE_REQUIRED
            else -> HcAvailability.UNAVAILABLE
        }

    fun clientOrNull(): HealthConnectClient? =
        if (availability() != HcAvailability.AVAILABLE) null else cached ?: createClient()

    private fun createClient(): HealthConnectClient? =
        runCatching { clientFactory() }
            .onSuccess { cached = it }
            .getOrNull()

    companion object {
        const val PROVIDER_PACKAGE: String = "com.google.android.apps.healthdata"
    }
}
