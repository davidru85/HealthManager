package com.ruizurraca.healthmanager.core.healthconnect

import android.content.Context
import androidx.health.connect.client.HealthConnectClient

/**
 * Production construction of the provider. It lives in this module because no `androidx.health.connect`
 * type may appear outside `:core:healthconnect`; `:app` only calls this function.
 */
fun healthConnectClientProvider(context: Context): HealthConnectClientProvider =
    HealthConnectClientProvider(
        sdkStatus = {
            HealthConnectClient.getSdkStatus(context, HealthConnectClientProvider.PROVIDER_PACKAGE)
        },
        clientFactory = {
            HealthConnectClient.getOrCreate(context, HealthConnectClientProvider.PROVIDER_PACKAGE)
        },
    )
