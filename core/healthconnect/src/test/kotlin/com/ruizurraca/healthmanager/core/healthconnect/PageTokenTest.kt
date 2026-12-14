package com.ruizurraca.healthmanager.core.healthconnect

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class PageTokenTest {
    @Test
    fun `given a token when encoding and decoding then it round-trips`() {
        val token = PageToken(1, "abc+/=")

        assertEquals(token, PageToken.decode(token.encode(), classCount = 3))
    }

    @Test
    fun `given a null token then the first class is used`() {
        assertEquals(PageToken(0, null), PageToken.decode(null, classCount = 2))
    }

    @Test
    fun `given the last class with no sdk token then it round-trips`() {
        val token = PageToken(2, null)

        assertEquals(token, PageToken.decode(token.encode(), classCount = 3))
    }

    @Test
    fun `given an index out of range then it is rejected`() {
        assertFailsWith<IllegalArgumentException> { PageToken.decode("5|", classCount = 3) }
    }

    @Test
    fun `given a malformed token then it is rejected instead of restarting`() {
        assertFailsWith<IllegalArgumentException> { PageToken.decode("not-a-token", classCount = 3) }
        assertFailsWith<IllegalArgumentException> { PageToken.decode("x|", classCount = 3) }
    }

    @Test
    fun `given an empty sdk token then it decodes to null`() {
        assertNull(PageToken.decode("0|", classCount = 1).sdkPageToken)
    }
}
