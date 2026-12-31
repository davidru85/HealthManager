package com.ruizurraca.healthmanager.core.ai.cloud

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout

private const val CONNECT_TIMEOUT_MS = 15_000L
private const val ANSWER_TIMEOUT_MS = 60_000L

/** The client of every cloud provider: timeouts only, with no retry and no logging of requests. */
fun aiHttpClient(engine: HttpClientEngine): HttpClient =
    HttpClient(engine) {
        install(HttpTimeout) {
            connectTimeoutMillis = CONNECT_TIMEOUT_MS
            requestTimeoutMillis = ANSWER_TIMEOUT_MS
            socketTimeoutMillis = ANSWER_TIMEOUT_MS
        }
    }
