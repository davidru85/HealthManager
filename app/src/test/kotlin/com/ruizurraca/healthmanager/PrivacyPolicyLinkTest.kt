package com.ruizurraca.healthmanager

import java.net.URI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The link is real configuration, so these are behaviour tests against the actual value: a policy
 * link that is `http`, blank, or a placeholder host is worse than no link, because it looks finished.
 */
class PrivacyPolicyLinkTest {
    private val link = PrivacyPolicyLinkImpl()

    @Test
    fun `given the configured policy then it parses as a URI`() {
        assertEquals(link.url, URI(link.url).toString())
    }

    @Test
    fun `given the configured policy then the scheme is exactly https`() {
        assertEquals("https", URI(link.url).scheme)
    }

    @Test
    fun `given the configured policy then the host is non-blank and not a placeholder`() {
        val host = URI(link.url).host

        assertTrue(!host.isNullOrBlank())
        listOf("example.invalid", "example.com", "localhost", "127.0.0.1").forEach { placeholder ->
            assertTrue(!host.contains(placeholder), "placeholder host in the policy URL: $host")
        }
    }

    @Test
    fun `given the configured policy then it names the published path`() {
        // Pinned on purpose: the document is hosted at this address, so a change here means the
        // published policy moved and the Play listing must be updated with it.
        assertEquals("https://davidru85.github.io/privacy/healthmanager/", link.url)
    }
}
