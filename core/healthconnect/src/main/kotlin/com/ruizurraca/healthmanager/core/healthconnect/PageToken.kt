package com.ruizurraca.healthmanager.core.healthconnect

import java.util.Base64

/**
 * Composite read token: the record class index plus the SDK's own page token, base64-url encoded so
 * the SDK token characters never need escaping. A malformed token is rejected, never restarted.
 */
data class PageToken(
    val index: Int,
    val sdkPageToken: String?,
) {
    fun encode(): String {
        val inner = sdkPageToken.orEmpty()
        return "$index|" + Base64.getUrlEncoder().withoutPadding().encodeToString(inner.toByteArray())
    }

    companion object {
        private val TOKEN = Regex("^(\\d{1,2})\\|([A-Za-z0-9_-]*)$")

        fun decode(
            value: String?,
            classCount: Int,
        ): PageToken {
            if (value == null) return PageToken(0, null)
            val match =
                TOKEN.matchEntire(value)
                    ?: throw IllegalArgumentException("malformed page token")
            val index =
                match.groupValues[1].toIntOrNull()
                    ?: throw IllegalArgumentException("malformed page token")
            require(index in 0 until classCount) { "page token index out of range" }
            val decoded =
                Base64
                    .getUrlDecoder()
                    .decode(match.groupValues[2])
                    .toString(Charsets.UTF_8)
                    .ifEmpty { null }
            return PageToken(index, decoded)
        }
    }
}
