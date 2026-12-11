package org.lenny.project.auth

import io.ktor.websocket.Frame
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.websocket.readText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.data.remote.createAuthHttpClient
import org.lenny.project.setup.TestSession
import java.net.ServerSocket
import java.security.MessageDigest
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ChatHandshakeTest {
    @Test
    fun httpsBackendUsesTlsForChat() = runBlocking {
        assertChatUrl("https://lenny.tera.et/", "wss://lenny.tera.et/api/v1/me/chat-stream")
    }

    @Test
    fun customBackendPortAndPathArePreservedForChat() = runBlocking {
        assertChatUrl("https://example.test:8443/backend/", "wss://example.test:8443/backend/api/v1/me/chat-stream")
        assertChatUrl("http://localhost:10000/", "ws://localhost:10000/api/v1/me/chat-stream")
    }

    private suspend fun assertChatUrl(baseUrl: String, expected: String) {
        var actual: String? = null
        val client = createAuthHttpClient(baseUrl).config {
            install(createClientPlugin("CaptureChatUrl") {
                onRequest { request, _ ->
                    actual = request.url.buildString()
                    throw RequestCaptured()
                }
            })
        }
        try {
            assertFailsWith<RequestCaptured> {
                Service(client, TestSession()).connectChatStream("test-token") { error("Request should be captured") }
            }
            assertEquals(expected, actual)
        } finally {
            client.close()
        }
    }

    private class RequestCaptured : RuntimeException()

    @Test
    fun authenticatedChatSendsAValidWebSocketHandshake() = runBlocking {
        ServerSocket(0).use { server ->
            server.soTimeout = 10_000
            val request = async(Dispatchers.IO) {
                server.accept().use { socket ->
                    socket.soTimeout = 10_000
                    val reader = socket.getInputStream().bufferedReader()
                    val requestLine = reader.readLine()
                    val headers = generateSequence { reader.readLine().takeIf(String::isNotEmpty) }
                        .map { it.substringBefore(':').lowercase() to it.substringAfter(':').trim() }
                        .toList()
                    assertEquals("GET /api/v1/me/chat-stream HTTP/1.1", requestLine)
                    assertEquals(listOf("Bearer test-token"), headers.filter { it.first == "authorization" }.map { it.second })
                    assertEquals("websocket", headers.single { it.first == "upgrade" }.second.lowercase())
                    assertEquals("upgrade", headers.single { it.first == "connection" }.second.lowercase())
                    val key = headers.single { it.first == "sec-websocket-key" }.second
                    val accept = Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-1")
                        .digest((key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").toByteArray()))
                    val output = socket.getOutputStream()
                    output.write(("HTTP/1.1 101 Switching Protocols\r\n" +
                        "Connection: Upgrade\r\nUpgrade: websocket\r\nSec-WebSocket-Accept: $accept\r\n\r\n").toByteArray())
                    val ready = "{\"type\":\"CHAT_READY\"}".toByteArray()
                    output.write(byteArrayOf(0x81.toByte(), ready.size.toByte()))
                    output.write(ready)
                    output.flush()
                }
            }
            val client = createAuthHttpClient("http://127.0.0.1:${server.localPort}/")
            try {
                withTimeout(10_000) {
                    Service(client, TestSession()).connectChatStream("test-token") {
                        assertEquals("{\"type\":\"CHAT_READY\"}", (incoming.receive() as Frame.Text).readText())
                    }
                }
                request.await()
            } finally {
                client.close()
            }
        }
    }
}
