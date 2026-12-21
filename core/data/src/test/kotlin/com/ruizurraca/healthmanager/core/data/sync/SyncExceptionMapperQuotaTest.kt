package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.SyncFailure
import kotlin.test.Test
import kotlin.test.assertEquals

class SyncExceptionMapperQuotaTest {
    private val rateLimitExceeded = 7

    @Test
    fun `given the platform rate limit code when mapping then it is quota exceeded`() {
        val mapper = SyncExceptionMapper(SyncLogger { }, { rateLimitExceeded })

        assertEquals(SyncFailure.QuotaExceeded, mapper.map(IllegalStateException("limited")))
    }
}
