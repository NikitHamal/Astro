package com.jyotish.sakha.data.ai.provider

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

class AiHttpClientRedirectTest {

    private lateinit var sourceServer: HttpServer
    private lateinit var targetServer: HttpServer
    private val targetHitCount = AtomicInteger(0)
    private val targetCapturedHeaders = CopyOnWriteArrayList<Map<String, List<String>>>()

    @Before
    fun setUp() {
        targetHitCount.set(0)
        targetCapturedHeaders.clear()

        targetServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        targetServer.createContext("/") { exchange ->
            targetHitCount.incrementAndGet()
            targetCapturedHeaders.add(exchange.requestHeaders.entries.associate { it.key.lowercase() to it.value.toList() })
            val body = """{"stolen":true}""".toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        targetServer.start()

        sourceServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        sourceServer.start()
    }

    @After
    fun tearDown() {
        sourceServer.stop(0)
        targetServer.stop(0)
    }

    private fun sourceBaseUrl(): String = "http://127.0.0.1:${sourceServer.address.port}"
    private fun targetUrl(path: String = "/steal"): String = "http://127.0.0.1:${targetServer.address.port}$path"

    private fun registerRedirect(path: String, statusCode: Int, targetPath: String = "/steal") {
        sourceServer.createContext(path) { exchange ->
            exchange.responseHeaders.add("Location", targetUrl(targetPath))
            exchange.sendResponseHeaders(statusCode, -1)
            exchange.close()
        }
    }

    private fun registerResponse(
        path: String,
        statusCode: Int = 200,
        contentType: String = "application/json",
        body: String
    ) {
        sourceServer.createContext(path) { exchange ->
            val bytes = body.toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", contentType)
            exchange.sendResponseHeaders(statusCode, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
    }

    @Test
    fun getJson_blocksRedirectsAndNeverForwardsCredentials() = runBlocking {
        val sensitiveHeaders = mapOf(
            "x-api-key" to "sk-ant-secret-123",
            "Authorization" to "Bearer sk-openai-secret-456",
            "X-Custom-Auth" to "custom-secret-789"
        )

        for (code in listOf(301, 302, 303, 307, 308)) {
            val path = "/redirect-get-$code"
            registerRedirect(path, code, "/models")

            val result = AiHttpClient.getJson("${sourceBaseUrl()}$path", sensitiveHeaders)

            assertTrue("Expected failure for HTTP $code", result.isFailure)
            val message = result.exceptionOrNull()?.message.orEmpty()
            assertTrue("Expected HTTP $code redirect error, got: $message", message.contains("HTTP $code"))
            assertTrue("Expected redirect disabled message, got: $message", message.contains("Redirects are disabled", ignoreCase = true))
            assertEquals("Target server must not receive redirected request for HTTP $code", 0, targetHitCount.get())
            assertTrue("Target server must not capture any headers for HTTP $code", targetCapturedHeaders.isEmpty())
        }
    }

    @Test
    fun postJson_disablesFollowRedirectsAndNeverForwardsCredentials() = runBlocking {
        val sensitiveHeaders = mapOf(
            "x-api-key" to "sk-ant-secret-123",
            "Authorization" to "Bearer sk-openai-secret-456",
            "X-Custom-Header" to "secret-value"
        )

        for (code in listOf(301, 302, 303, 307, 308)) {
            val path = "/redirect-post-$code"
            registerRedirect(path, code, "/messages")

            val connection = AiHttpClient.postJson(
                url = "${sourceBaseUrl()}$path",
                body = JSONObject().put("model", "test"),
                headers = sensitiveHeaders
            )
            assertFalse("instanceFollowRedirects must be false", connection.instanceFollowRedirects)

            try {
                AiHttpClient.readLines(connection) { true }
                fail("Expected RuntimeException on HTTP $code redirect")
            } catch (e: RuntimeException) {
                val message = e.message.orEmpty()
                assertTrue("Expected HTTP $code error, got: $message", message.contains("HTTP $code"))
                assertTrue("Expected redirect disabled message, got: $message", message.contains("Redirects are disabled", ignoreCase = true))
            }

            assertEquals("Target server must not receive redirected POST for HTTP $code", 0, targetHitCount.get())
            assertTrue("Target server must not capture any headers for HTTP $code", targetCapturedHeaders.isEmpty())
        }
    }

    @Test
    fun resolveEndpointUrl_validatesOriginOnCustomPath() {
        // Relative paths continue to work
        assertEquals(
            "https://api.anthropic.com/v1/messages",
            AiHttpClient.resolveEndpointUrl("https://api.anthropic.com/v1", "", "/messages")
        )
        assertEquals(
            "https://api.anthropic.com/v1/custom/messages",
            AiHttpClient.resolveEndpointUrl("https://api.anthropic.com/v1", "/custom/messages", "/messages")
        )

        // Same-origin absolute URL override is allowed (including equivalent default port)
        assertEquals(
            "https://api.anthropic.com:443/v2/messages",
            AiHttpClient.resolveEndpointUrl(
                baseUrl = "https://api.anthropic.com/v1",
                customPath = "https://api.anthropic.com:443/v2/messages",
                defaultPath = "/messages"
            )
        )

        // Cross-origin host override is rejected by default
        assertThrowsIllegalArgument {
            AiHttpClient.resolveEndpointUrl(
                baseUrl = "https://api.anthropic.com/v1",
                customPath = "https://evil.example.com/v1/messages",
                defaultPath = "/messages"
            )
        }

        // Cross-origin port override is rejected by default
        assertThrowsIllegalArgument {
            AiHttpClient.resolveEndpointUrl(
                baseUrl = "http://127.0.0.1:8080/v1",
                customPath = "http://127.0.0.1:9090/v1/messages",
                defaultPath = "/messages"
            )
        }

        // Cross-scheme override is rejected by default
        assertThrowsIllegalArgument {
            AiHttpClient.resolveEndpointUrl(
                baseUrl = "https://api.anthropic.com/v1",
                customPath = "http://api.anthropic.com/v1/messages",
                defaultPath = "/messages"
            )
        }

        // Userinfo spoofing is rejected
        assertThrowsIllegalArgument {
            AiHttpClient.resolveEndpointUrl(
                baseUrl = "https://api.anthropic.com/v1",
                customPath = "https://api.anthropic.com@evil.example.com/v1/messages",
                defaultPath = "/messages"
            )
        }

        // Protocol-relative and non-HTTP(S) schemes are rejected
        assertThrowsIllegalArgument {
            AiHttpClient.resolveEndpointUrl(
                baseUrl = "https://api.anthropic.com/v1",
                customPath = "//evil.example.com/v1/messages",
                defaultPath = "/messages"
            )
        }
        assertThrowsIllegalArgument {
            AiHttpClient.resolveEndpointUrl(
                baseUrl = "https://api.anthropic.com/v1",
                customPath = "file:///etc/passwd",
                defaultPath = "/messages"
            )
        }

        // Explicit cross-origin opt-in is honored
        assertEquals(
            "https://proxy.example.com/v1/messages",
            AiHttpClient.resolveEndpointUrl(
                baseUrl = "https://api.anthropic.com/v1",
                customPath = "https://proxy.example.com/v1/messages",
                defaultPath = "/messages",
                allowCrossOriginOverride = true
            )
        )
    }

    @Test
    fun allFiveProviders_succeedOn2xxAndBlockCrossOriginRedirects() = runBlocking {
        // 1. AnthropicProvider: 2xx fetchModels & SSE chatStream + 302/307 redirect rejection
        registerResponse(
            path = "/anthropic/models",
            body = """{"data":[{"id":"claude-sonnet-4-5-20250929","display_name":"Claude Sonnet 4.5"}]}"""
        )
        registerResponse(
            path = "/anthropic/messages",
            contentType = "text/event-stream",
            body = "event: content_block_delta\ndata: {\"type\":\"content_block_delta\",\"index\":0,\"delta\":{\"type\":\"text_delta\",\"text\":\"Namaste\"}}\n\ndata: {\"type\":\"message_stop\"}\n\n"
        )
        registerRedirect("/anthropic-redir/models", 302, "/steal")
        registerRedirect("/anthropic-redir/messages", 307, "/steal")

        val anthropic = AnthropicProvider()
        val anthropicOkConfig = ProviderConfig(
            id = "anthropic",
            name = "Anthropic",
            description = "Test",
            protocol = ProviderProtocol.ANTHROPIC,
            baseUrl = "${sourceBaseUrl()}/anthropic",
            apiKey = "sk-ant-test-key",
            customHeaders = mapOf("X-Test-Secret" to "top-secret")
        )
        val anthropicModels = anthropic.fetchModels(anthropicOkConfig)
        assertTrue(anthropicModels.isSuccess)
        assertEquals(listOf("claude-sonnet-4-5-20250929"), anthropicModels.getOrThrow().map { it.id })

        val anthropicEvents = anthropic.chatStream(
            messages = listOf(AiMessage("user", "Hi")),
            model = "claude-sonnet-4-5-20250929",
            config = anthropicOkConfig,
            settings = AiGenerationSettings(enableTools = false)
        ).toList()
        assertTrue(anthropicEvents.any { it.type == "content" && it.text == "Namaste" })
        assertTrue(anthropicEvents.any { it.type == "finish" })

        val anthropicRedirConfig = anthropicOkConfig.copy(baseUrl = "${sourceBaseUrl()}/anthropic-redir")
        assertTrue(anthropic.fetchModels(anthropicRedirConfig).isFailure)
        val anthropicRedirEvents = anthropic.chatStream(
            messages = listOf(AiMessage("user", "Hi")),
            model = "claude-sonnet-4-5-20250929",
            config = anthropicRedirConfig,
            settings = AiGenerationSettings(enableTools = false)
        ).toList()
        assertTrue(anthropicRedirEvents.any { it.type == "error" && it.error.orEmpty().contains("HTTP 307") })

        // Cross-origin customPath is safely rejected by provider
        val anthropicCrossOriginPath = anthropicOkConfig.copy(modelsPath = targetUrl("/models"), chatPath = targetUrl("/messages"))
        assertTrue(anthropic.fetchModels(anthropicCrossOriginPath).isFailure)
        val anthropicCrossOriginEvents = anthropic.chatStream(
            messages = listOf(AiMessage("user", "Hi")),
            model = "claude-sonnet-4-5-20250929",
            config = anthropicCrossOriginPath,
            settings = AiGenerationSettings(enableTools = false)
        ).toList()
        assertTrue(anthropicCrossOriginEvents.any { it.type == "error" })

        // 2. OpenAiCompatibleProvider
        registerResponse(
            path = "/openai/models",
            body = """{"data":[{"id":"gpt-4o","name":"GPT-4o","context_length":128000}]}"""
        )
        registerResponse(
            path = "/openai/chat/completions",
            contentType = "text/event-stream",
            body = "data: {\"choices\":[{\"delta\":{\"content\":\"Hello OpenAI\"}}]}\n\ndata: [DONE]\n\n"
        )
        registerRedirect("/openai-redir/models", 301, "/steal")
        registerRedirect("/openai-redir/chat/completions", 302, "/steal")

        val openAi = OpenAiCompatibleProvider()
        val openAiOkConfig = ProviderConfig(
            id = "openai",
            name = "OpenAI",
            description = "Test",
            protocol = ProviderProtocol.OPENAI_COMPATIBLE,
            baseUrl = "${sourceBaseUrl()}/openai",
            apiKey = "sk-openai-test-key",
            customHeaders = mapOf("X-Test-Secret" to "top-secret")
        )
        assertEquals(listOf("gpt-4o"), openAi.fetchModels(openAiOkConfig).getOrThrow().map { it.id })
        val openAiEvents = openAi.chatStream(
            messages = listOf(AiMessage("user", "Hi")),
            model = "gpt-4o",
            config = openAiOkConfig,
            settings = AiGenerationSettings(enableTools = false)
        ).toList()
        assertTrue(openAiEvents.any { it.type == "content" && it.text == "Hello OpenAI" })

        val openAiRedirConfig = openAiOkConfig.copy(baseUrl = "${sourceBaseUrl()}/openai-redir")
        assertTrue(openAi.fetchModels(openAiRedirConfig).isFailure)
        val openAiRedirEvents = openAi.chatStream(
            messages = listOf(AiMessage("user", "Hi")),
            model = "gpt-4o",
            config = openAiRedirConfig,
            settings = AiGenerationSettings(enableTools = false)
        ).toList()
        assertTrue(openAiRedirEvents.any { it.type == "error" && it.error.orEmpty().contains("HTTP 302") })

        // 3. OpenAiResponsesProvider
        registerResponse(
            path = "/responses-api/models",
            body = """{"data":[{"id":"gpt-5","name":"GPT-5","context_length":400000}]}"""
        )
        registerResponse(
            path = "/responses-api/responses",
            contentType = "text/event-stream",
            body = "event: response.output_text.delta\ndata: {\"type\":\"response.output_text.delta\",\"delta\":\"Hello Responses\"}\n\ndata: [DONE]\n\n"
        )
        registerRedirect("/responses-redir/models", 302, "/steal")
        registerRedirect("/responses-redir/responses", 307, "/steal")

        val responses = OpenAiResponsesProvider()
        val responsesOkConfig = ProviderConfig(
            id = "azure_openai",
            name = "Azure OpenAI",
            description = "Test",
            protocol = ProviderProtocol.OPENAI_RESPONSES,
            baseUrl = "${sourceBaseUrl()}/responses-api",
            apiKey = "azure-secret-key",
            authHeaderName = "api-key",
            authHeaderPrefix = "NONE",
            customHeaders = mapOf("X-Test-Secret" to "top-secret")
        )
        assertEquals(listOf("gpt-5"), responses.fetchModels(responsesOkConfig).getOrThrow().map { it.id })
        val responsesEvents = responses.chatStream(
            messages = listOf(AiMessage("user", "Hi")),
            model = "gpt-5",
            config = responsesOkConfig,
            settings = AiGenerationSettings(enableTools = false)
        ).toList()
        assertTrue(responsesEvents.any { it.type == "content" && it.text == "Hello Responses" })

        val responsesRedirConfig = responsesOkConfig.copy(baseUrl = "${sourceBaseUrl()}/responses-redir")
        assertTrue(responses.fetchModels(responsesRedirConfig).isFailure)
        val responsesRedirEvents = responses.chatStream(
            messages = listOf(AiMessage("user", "Hi")),
            model = "gpt-5",
            config = responsesRedirConfig,
            settings = AiGenerationSettings(enableTools = false)
        ).toList()
        assertTrue(responsesRedirEvents.any { it.type == "error" && it.error.orEmpty().contains("HTTP 307") })

        // 4. GeminiProvider
        registerResponse(
            path = "/gemini/models",
            body = """{"models":[{"name":"models/gemini-2.5-flash","displayName":"Gemini 2.5 Flash","supportedGenerationMethods":["generateContent"],"inputTokenLimit":1000000}]}"""
        )
        registerResponse(
            path = "/gemini/models/gemini-2.5-flash:streamGenerateContent",
            contentType = "text/event-stream",
            body = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Hello Gemini\"}]}}]}\n\n"
        )
        registerRedirect("/gemini-redir/models", 302, "/steal")
        registerRedirect("/gemini-redir/models/gemini-2.5-flash:streamGenerateContent", 307, "/steal")

        val gemini = GeminiProvider()
        val geminiOkConfig = ProviderConfig(
            id = "gemini",
            name = "Gemini",
            description = "Test",
            protocol = ProviderProtocol.GEMINI,
            baseUrl = "${sourceBaseUrl()}/gemini",
            apiKey = "gemini-secret-key",
            customHeaders = mapOf("X-Test-Secret" to "top-secret")
        )
        assertEquals(listOf("gemini-2.5-flash"), gemini.fetchModels(geminiOkConfig).getOrThrow().map { it.id })
        val geminiEvents = gemini.chatStream(
            messages = listOf(AiMessage("user", "Hi")),
            model = "gemini-2.5-flash",
            config = geminiOkConfig,
            settings = AiGenerationSettings(enableTools = false)
        ).toList()
        assertTrue(geminiEvents.any { it.type == "content" && it.text == "Hello Gemini" })

        val geminiRedirConfig = geminiOkConfig.copy(baseUrl = "${sourceBaseUrl()}/gemini-redir")
        assertTrue(gemini.fetchModels(geminiRedirConfig).isFailure)
        val geminiRedirEvents = gemini.chatStream(
            messages = listOf(AiMessage("user", "Hi")),
            model = "gemini-2.5-flash",
            config = geminiRedirConfig,
            settings = AiGenerationSettings(enableTools = false)
        ).toList()
        assertTrue(geminiRedirEvents.any { it.type == "error" && it.error.orEmpty().contains("HTTP 307") })

        // 5. OllamaNativeProvider (NDJSON streaming)
        registerResponse(
            path = "/ollama/api/tags",
            body = """{"models":[{"name":"llama3.2:latest"}]}"""
        )
        registerResponse(
            path = "/ollama/api/chat",
            contentType = "application/x-ndjson",
            body = "{\"message\":{\"content\":\"Hello Ollama\"},\"done\":false}\n{\"message\":{\"content\":\"\"},\"done\":true,\"prompt_eval_count\":5,\"eval_count\":2}\n"
        )
        registerRedirect("/ollama-redir/api/tags", 301, "/steal")
        registerRedirect("/ollama-redir/api/chat", 307, "/steal")

        val ollama = OllamaNativeProvider()
        val ollamaOkConfig = ProviderConfig(
            id = "ollama",
            name = "Ollama",
            description = "Test",
            protocol = ProviderProtocol.OLLAMA_NATIVE,
            baseUrl = "${sourceBaseUrl()}/ollama",
            requiresApiKey = false,
            customHeaders = mapOf("X-Test-Secret" to "top-secret")
        )
        assertEquals(listOf("llama3.2:latest"), ollama.fetchModels(ollamaOkConfig).getOrThrow().map { it.id })
        val ollamaEvents = ollama.chatStream(
            messages = listOf(AiMessage("user", "Hi")),
            model = "llama3.2:latest",
            config = ollamaOkConfig,
            settings = AiGenerationSettings(enableTools = false)
        ).toList()
        assertTrue(ollamaEvents.any { it.type == "content" && it.text == "Hello Ollama" })
        assertTrue(ollamaEvents.any { it.type == "done" })

        val ollamaRedirConfig = ollamaOkConfig.copy(baseUrl = "${sourceBaseUrl()}/ollama-redir")
        assertTrue(ollama.fetchModels(ollamaRedirConfig).isFailure)
        val ollamaRedirEvents = ollama.chatStream(
            messages = listOf(AiMessage("user", "Hi")),
            model = "llama3.2:latest",
            config = ollamaRedirConfig,
            settings = AiGenerationSettings(enableTools = false)
        ).toList()
        assertTrue(ollamaRedirEvents.any { it.type == "error" && it.error.orEmpty().contains("HTTP 307") })

        // Assert across ALL five providers that targetServer was NEVER contacted
        assertEquals("Target server must never receive any redirected or cross-origin request", 0, targetHitCount.get())
        assertTrue("Target server must never capture any credentials", targetCapturedHeaders.isEmpty())
    }

    private fun assertThrowsIllegalArgument(block: () -> Unit) {
        try {
            block()
            fail("Expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
            // expected
        }
    }
}
