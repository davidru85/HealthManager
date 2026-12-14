package com.ruizurraca.healthmanager.core.healthconnect

import androidx.health.connect.client.HealthConnectClient
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
class HealthConnectClientProviderTest {
    private var status = HealthConnectClient.SDK_AVAILABLE
    private var factoryCalls = 0
    private val client =
        androidx.health.connect.client.testing
            .FakeHealthConnectClient()

    private fun provider(
        factory: () -> HealthConnectClient = {
            factoryCalls += 1
            client
        },
    ) = HealthConnectClientProvider({ status }, factory)

    @Test
    fun `given SDK available then available and the client is created once`() {
        val provider = provider()

        assertNotNull(provider.clientOrNull())
        assertNotNull(provider.clientOrNull())

        assertEquals(1, factoryCalls)
    }

    @Test
    fun `given SDK unavailable then unavailable and the factory is never called`() {
        status = HealthConnectClient.SDK_UNAVAILABLE

        assertEquals(HcAvailability.UNAVAILABLE, provider().availability())
        assertEquals(0, factoryCalls)
    }

    @Test
    fun `given provider update required then update required`() {
        status = HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED

        assertEquals(HcAvailability.UPDATE_REQUIRED, provider().availability())
    }

    @Test
    fun `given an unknown status then unavailable`() {
        status = 99

        assertEquals(HcAvailability.UNAVAILABLE, provider().availability())
    }

    @Test
    fun `given the factory throws then the client is null`() {
        assertNull(provider({ error("no client") }).clientOrNull())
    }

    @Test
    fun `given availability becomes available later then the client is created on that call`() {
        status = HealthConnectClient.SDK_UNAVAILABLE
        val provider = provider()
        assertNull(provider.clientOrNull())

        status = HealthConnectClient.SDK_AVAILABLE

        assertNotNull(provider.clientOrNull())
        assertEquals(1, factoryCalls)
    }
}
