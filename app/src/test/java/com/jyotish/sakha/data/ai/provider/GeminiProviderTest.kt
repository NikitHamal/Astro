package com.jyotish.sakha.data.ai.provider

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList

class GeminiProviderTest {

    private data class RecordedRequest(
        val method: String,
        val rawUri: String,
        val headers: Map<String, List<String>>
    ) {
        fun header(name: String): String? =
            headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.firstOrNull()
    }

    private fun withLoopbackServer(
        handler: (method: String, rawUri: String) -> Pair<Int, Pair<String, String>>,
        block: (port: Int, requests: List<RecordedRequest>) -> Unit
    ) {
        val requests = CopyOnWriteArrayList<RecordedRequest>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            val recorded = RecordedRequest(
                method = exchange.requestMethod,
                rawUri = exchange.requestURI.toString(),
                headers = exchange.requestHeaders.entries.associate { it.key to it.value.toList() }
            )
            requests.add(recorded)
            exchange.requestBody.use { it.readBytes() }
            val (status, contentTypeAndBody) = handler(recorded.method, recorded.rawUri)
            val (contentType, responseBody) = contentTypeAndBody
            val bytes = responseBody.toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", contentType)
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            block(server.address.port, requests)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun fetchModelsAndChatStreamSendApiKeyInHeaderAndNotInUrl() {
        val markerKey = "INERT_MARKER_KEY_12345"
        val provider = GeminiProvider()

        withLoopbackServer(
            handler = { method, _ ->
                if (method == "GET") {
                    200 to (
                        "application/json" to """
                        {
                          "models": [
                            {
                              "name": "models/gemini-2.5-flash",
                              "displayName": "Gemini 2.5 Flash",
                              "inputTokenLimit": 1000000,
                              "supportedGenerationMethods": ["generateContent"]
                            }
                          ]
                        }
                        """.trimIndent()
                    )
                } else {
                    200 to (
                        "text/event-stream" to
                            "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Namaste\"}]}}]}\n\n"
                    )
                }
            }
        ) { port, requests ->
            val validConfig = ProviderConfig(
                id = "gemini",
                name = "Google Gemini",
                description = "Test",
                protocol = ProviderProtocol.GEMINI,
                baseUrl = "http://127.0.0.1:$port/v1beta",
                apiKey = markerKey
            )

            val modelsResult = runBlocking { provider.fetchModels(validConfig) }
            assertTrue("Expected fetchModels success, got: $modelsResult", modelsResult.isSuccess)
            val models = modelsResult.getOrThrow()
            assertEquals(1, models.size)
            assertEquals("gemini-2.5-flash", models[0].id)

            val events = runBlocking {
                provider.chatStream(
                    messages = listOf(AiMessage("user", "hello")),
                    model = "gemini-2.5-flash",
                    config = validConfig,
                    settings = AiGenerationSettings(enableTools = false),
                    tools = null
                ).toList()
            }
            assertTrue("Expected content event, got: $events", events.any { it.type == "content" && it.text == "Namaste" })
            assertTrue("Expected finish event, got: $events", events.any { it.type == "finish" })

            assertEquals(2, requests.size)
            val getReq = requests[0]
            val postReq = requests[1]

            assertEquals("GET", getReq.method)
            assertEquals("/v1beta/models", getReq.rawUri)
            assertFalse("GET URI leaked API key: ${getReq.rawUri}", getReq.rawUri.contains(markerKey))
            assertFalse("GET URI contained key= query param: ${getReq.rawUri}", getReq.rawUri.contains("key="))
            assertEquals(markerKey, getReq.header("x-goog-api-key"))

            assertEquals("POST", postReq.method)
            assertEquals("/v1beta/models/gemini-2.5-flash:streamGenerateContent?alt=sse", postReq.rawUri)
            assertFalse("POST URI leaked API key: ${postReq.rawUri}", postReq.rawUri.contains(markerKey))
            assertFalse("POST URI contained key= query param: ${postReq.rawUri}", postReq.rawUri.contains("key="))
            assertEquals(markerKey, postReq.header("x-goog-api-key"))
        }
    }

    @Test
    fun chatStreamHonorsCustomProxyAuthHeadersAndNonStreamingQueryParam() {
        val markerKey = "INERT_MARKER_KEY_12345"
        val provider = GeminiProvider()

        withLoopbackServer(
            handler = { _, _ ->
                200 to (
                    "text/event-stream" to
                        "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"OK\"}]}}]}\n\n"
                )
            }
        ) { port, requests ->
            val proxyConfig = ProviderConfig(
                id = "gemini-proxy",
                name = "Gemini Proxy",
                description = "Custom proxy",
                protocol = ProviderProtocol.GEMINI,
                baseUrl = "http://127.0.0.1:$port/v1beta",
                apiKey = markerKey,
                authHeaderName = "Authorization",
                authHeaderPrefix = "Bearer",
                customHeaders = mapOf("X-Custom-Tenant" to "astro"),
                useStreaming = false
            )

            val events = runBlocking {
                provider.chatStream(
                    messages = listOf(AiMessage("user", "hello")),
                    model = "gemini-2.5-flash",
                    config = proxyConfig,
                    settings = AiGenerationSettings(enableTools = false),
                    tools = null
                ).toList()
            }
            assertTrue(events.any { it.type == "content" && it.text == "OK" })
            assertEquals(1, requests.size)
            val req = requests[0]
            assertEquals("/v1beta/models/gemini-2.5-flash:streamGenerateContent", req.rawUri)
            assertFalse(req.rawUri.contains(markerKey))
            assertEquals("Bearer $markerKey", req.header("Authorization"))
            assertEquals("astro", req.header("X-Custom-Tenant"))
        }
    }

    @Test
    fun malformedUrlErrorsDoNotLeakApiKeyOrQueryParamSecrets() {
        val markerKey = "INERT_MARKER_KEY_12345"
        val manualQuerySecret = "MANUAL_QUERY_SECRET_98765"
        val provider = GeminiProvider()

        val malformedConfig = ProviderConfig(
            id = "gemini",
            name = "Google Gemini",
            description = "Test",
            protocol = ProviderProtocol.GEMINI,
            baseUrl = "generativelanguage.googleapis.com/v1beta",
            apiKey = markerKey,
            queryParams = mapOf("key" to manualQuerySecret)
        )

        val fetchError = runBlocking { provider.fetchModels(malformedConfig) }.exceptionOrNull()
        assertNotNull("Expected fetchModels failure for malformed URL", fetchError)
        val fetchMsg = fetchError!!.message.orEmpty()
        assertFalse("fetchModels error leaked apiKey: $fetchMsg", fetchMsg.contains(markerKey))
        assertFalse("fetchModels error leaked query secret: $fetchMsg", fetchMsg.contains(manualQuerySecret))
        assertTrue("Expected redacted placeholder in fetchModels error: $fetchMsg", fetchMsg.contains("key=[REDACTED]"))

        val streamEvents = runBlocking {
            provider.chatStream(
                messages = listOf(AiMessage("user", "hello")),
                model = "gemini-2.5-flash",
                config = malformedConfig,
                settings = AiGenerationSettings(enableTools = false),
                tools = null
            ).toList()
        }
        val streamError = streamEvents.firstOrNull { it.type == "error" }?.error
        assertNotNull("Expected error event for malformed URL", streamError)
        assertFalse("chatStream error leaked apiKey: $streamError", streamError!!.contains(markerKey))
        assertFalse("chatStream error leaked query secret: $streamError", streamError.contains(manualQuerySecret))
        assertTrue("Expected redacted placeholder in chatStream error: $streamError", streamError.contains("key=[REDACTED]"))
    }

    @Test
    fun sanitizeErrorMessageAndExtractHttpErrorRedactSensitiveQueryParams() {
        val raw = "Failed calling https://api.example.com/v1?alt=sse&key=s1&API_KEY=s2&apikey=s3&token=s4&access_token=s5&max_tokens=100"
        val sanitized = AiHttpClient.sanitizeErrorMessage(raw)

        assertEquals(
            "Failed calling https://api.example.com/v1?alt=sse&key=[REDACTED]&API_KEY=[REDACTED]&apikey=[REDACTED]&token=[REDACTED]&access_token=[REDACTED]&max_tokens=100",
            sanitized
        )

        val jsonHttpError = AiHttpClient.extractHttpError(
            400,
            """{"error":{"message":"Bad URL https://host/v1?key=SECRET_JSON_KEY&alt=sse"}}"""
        )
        assertFalse(jsonHttpError.contains("SECRET_JSON_KEY"))
        assertTrue(jsonHttpError.contains("key=[REDACTED]"))
        assertTrue(jsonHttpError.contains("alt=sse"))

        val plainHttpError = AiHttpClient.extractHttpError(
            502,
            "Upstream error for https://host/v1?access_token=SECRET_PLAIN_TOKEN"
        )
        assertFalse(plainHttpError.contains("SECRET_PLAIN_TOKEN"))
        assertTrue(plainHttpError.contains("access_token=[REDACTED]"))
    }

    @Test
    fun httpErrorResponsesFromServerRedactSecretsInFetchModelsAndChatStream() {
        val markerKey = "INERT_MARKER_KEY_12345"
        val provider = GeminiProvider()

        withLoopbackServer(
            handler = { method, _ ->
                if (method == "GET") {
                    401 to (
                        "application/json" to
                            """{"error":{"message":"Invalid key for https://example.com/v1beta/models?key=$markerKey"}}"""
                    )
                } else {
                    403 to (
                        "application/json" to
                            """{"error":{"message":"Denied https://example.com/v1beta/models/g:stream?alt=sse&api_key=$markerKey"}}"""
                    )
                }
            }
        ) { port, _ ->
            val config = ProviderConfig(
                id = "gemini",
                name = "Google Gemini",
                description = "Test",
                protocol = ProviderProtocol.GEMINI,
                baseUrl = "http://127.0.0.1:$port/v1beta",
                apiKey = markerKey
            )

            val fetchMsg = runBlocking { provider.fetchModels(config) }.exceptionOrNull()?.message.orEmpty()
            assertFalse("fetchModels HTTP error leaked key: $fetchMsg", fetchMsg.contains(markerKey))
            assertTrue("Expected redacted key in fetchModels HTTP error: $fetchMsg", fetchMsg.contains("key=[REDACTED]"))

            val streamEvents = runBlocking {
                provider.chatStream(
                    messages = listOf(AiMessage("user", "hello")),
                    model = "gemini-2.5-flash",
                    config = config,
                    settings = AiGenerationSettings(enableTools = false),
                    tools = null
                ).toList()
            }
            val streamErr = streamEvents.firstOrNull { it.type == "error" }?.error.orEmpty()
            assertFalse("chatStream HTTP error leaked key: $streamErr", streamErr.contains(markerKey))
            assertTrue("Expected redacted api_key in chatStream HTTP error: $streamErr", streamErr.contains("api_key=[REDACTED]"))
        }
    }
}
