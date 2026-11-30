package org.lenny.project.auth.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json


fun createAuthHttpClient(baseUrl: String): HttpClient = HttpClient {
    expectSuccess = false
    followRedirects = false

    defaultRequest {
        url(baseUrl)
    }

    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true
        })
    }

    install(HttpTimeout) {
        requestTimeoutMillis = 15_000
    }

    install(WebSockets) {
        pingIntervalMillis = 20_000
    }
}
