package com.ruizurraca.healthmanager.core.ai.cloud

import com.ruizurraca.healthmanager.core.model.ai.AiFailure
import io.ktor.http.HttpStatusCode

private val CONTEXT_TOO_LONG = listOf("context_length", "maximum context", "maximum number of tokens")

/** A status that is not a success, as a failure. The body is only searched, never kept. */
internal fun failureOf(
    status: HttpStatusCode,
    body: String,
): AiFailure =
    when (status) {
        HttpStatusCode.Unauthorized, HttpStatusCode.Forbidden -> AiFailure.KeyRejected
        // 402: the account has no credit left.
        HttpStatusCode.TooManyRequests, HttpStatusCode.PaymentRequired -> AiFailure.QuotaExceeded
        HttpStatusCode.PayloadTooLarge -> AiFailure.TooLarge
        HttpStatusCode.BadRequest ->
            if (CONTEXT_TOO_LONG.any { it in body }) AiFailure.TooLarge else unknown(status)
        else -> unknown(status)
    }

private fun unknown(status: HttpStatusCode) = AiFailure.Unknown("HTTP ${status.value}")
