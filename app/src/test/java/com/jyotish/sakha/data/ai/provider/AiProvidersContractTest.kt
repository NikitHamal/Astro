package com.jyotish.sakha.data.ai.provider

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class AiProvidersContractTest {

    private data class RecordedRequest(
        val path: String,
        val query: String?,
        val body: JSONObject
    )

    private val sampleTool = ToolDefinition(
        name = "get_vedic_factors",
        description = "Get Vedic factors",
        parameters = mapOf(
            "profileId" to ToolDefinition.ToolParameter(
                type = "string",
                description = "Profile ID",
                required = true
            )
        )
    )

    private fun startServer(
        handler: (path: String, query: String?, body: JSONObject, exchange: com.sun.net.httpserver.HttpExchange) -> Unit
    ): Pair<HttpServer, String> {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = Executors.newCachedThreadPool()
        server.createContext("/") { exchange ->
            val rawBody = exchange.requestBody.bufferedReader(Charsets.UTF_8).readText()
            val bodyJson = runCatching { JSONObject(rawBody) }.getOrElse { JSONObject() }
            handler(exchange.requestURI.path, exchange.requestURI.rawQuery, bodyJson, exchange)
        }
        server.start()
        return server to "http://127.0.0.1:${server.address.port}"
    }

    private fun writeResponse(
        exchange: com.sun.net.httpserver.HttpExchange,
        contentType: String,
        body: String,
        status: Int = 200
    ) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", contentType)
        exchange.sendResponseHeaders(status, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }

    @Test
    fun openAiResponsesProvider_streamsLiveAndEmitsUnifiedEvents() = runBlocking {
        val firstDelivered = CountDownLatch(1)
        val allowSecond = CountDownLatch(1)
        val requests = CopyOnWriteArrayList<RecordedRequest>()

        val (server, baseUrl) = startServer { path, query, body, exchange ->
            requests.add(RecordedRequest(path, query, body))
            exchange.responseHeaders.add("Content-Type", "text/event-stream")
            exchange.sendResponseHeaders(200, 0)
            exchange.responseBody.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write("event: response.reasoning_summary_text.delta\ndata: {\"type\":\"response.reasoning_summary_text.delta\",\"delta\":\"Thinking...\"}\n\n")
                writer.flush()
                allowSecond.await(5, TimeUnit.SECONDS)
                writer.write("event: response.output_text.delta\ndata: {\"type\":\"response.output_text.delta\",\"delta\":\"Hello!\"}\n\n")
                writer.write("event: response.output_item.done\ndata: {\"type\":\"response.output_item.done\",\"item\":{\"type\":\"function_call\",\"id\":\"item_1\",\"call_id\":\"call_1\",\"name\":\"get_vedic_factors\",\"arguments\":\"{\\\"profileId\\\":\\\"42\\\"}\"}}\n\n")
                writer.write("event: response.completed\ndata: {\"type\":\"response.completed\",\"response\":{\"usage\":{\"input_tokens\":5,\"output_tokens\":7,\"total_tokens\":12}}}\n\n")
                writer.flush()
            }
        }

        try {
            val provider = OpenAiResponsesProvider()
            val config = ProviderConfig(
                id = "openai_resp",
                name = "OpenAI Responses",
                description = "test",
                protocol = ProviderProtocol.OPENAI_RESPONSES,
                baseUrl = baseUrl,
                apiKey = "sk-test",
                useStreaming = true,
                sendTools = true
            )
            val events = mutableListOf<StreamEvent>()
            provider.chatStream(
                messages = listOf(AiMessage(role = "user", content = "Hi")),
                model = "gpt-5",
                config = config,
                tools = listOf(sampleTool)
            ).collect { ev ->
                events.add(ev)
                if (ev.type == "thinking") {
                    firstDelivered.countDown()
                    allowSecond.countDown()
                }
            }

            assertTrue("Thinking delta must arrive live before EOF", firstDelivered.await(1, TimeUnit.SECONDS))
            assertEquals("Thinking...", events.first { it.type == "thinking" }.text)
            assertEquals("Hello!", events.first { it.type == "content" }.text)
            val toolEvent = events.first { it.type == "tool_call" }
            assertEquals("call_1", toolEvent.toolCall?.id)
            assertEquals("get_vedic_factors", toolEvent.toolCall?.name)
            val finishEvent = events.last()
            assertEquals("finish", finishEvent.type)
            assertEquals("tool_calls", finishEvent.finishReason)
            assertEquals(12, finishEvent.usage?.totalTokens)
            assertTrue(events.none { it.type == "done" })
            assertTrue(requests.single().body.has("tools"))
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun openAiResponsesProvider_nonStreamingAndSendToolsFalse() = runBlocking {
        val requests = CopyOnWriteArrayList<RecordedRequest>()
        val (server, baseUrl) = startServer { path, query, body, exchange ->
            requests.add(RecordedRequest(path, query, body))
            val resp = """
                {
                  "output": [
                    {"type": "reasoning", "summary": [{"text": "Deep thought"}]},
                    {"type": "message", "content": [{"text": "Answer"}]},
                    {"type": "function_call", "call_id": "c1", "name": "get_vedic_factors", "arguments": "{\"profileId\":\"1\"}"}
                  ],
                  "usage": {"input_tokens": 3, "output_tokens": 4, "total_tokens": 7}
                }
            """.trimIndent()
            writeResponse(exchange, "application/json", resp)
        }

        try {
            val provider = OpenAiResponsesProvider()
            val config = ProviderConfig(
                id = "openai_resp",
                name = "OpenAI Responses",
                description = "test",
                protocol = ProviderProtocol.OPENAI_RESPONSES,
                baseUrl = baseUrl,
                apiKey = "sk-test",
                useStreaming = false,
                sendTools = false
            )
            val events = provider.chatStream(
                messages = listOf(AiMessage(role = "system", content = "Sys"), AiMessage(role = "user", content = "Hi")),
                model = "gpt-5",
                config = config,
                tools = listOf(sampleTool)
            ).toList()

            val reqBody = requests.single().body
            assertFalse(reqBody.getBoolean("stream"))
            assertFalse(reqBody.has("tools"))
            assertTrue(reqBody.getString("instructions").contains("AVAILABLE TOOLS"))

            assertEquals("Deep thought", events.first { it.type == "thinking" }.text)
            assertEquals("Answer", events.first { it.type == "content" }.text)
            assertEquals("c1", events.first { it.type == "tool_call" }.toolCall?.id)
            assertEquals("finish", events.last().type)
            assertTrue(events.none { it.type == "done" })
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun ollamaNativeProvider_streamsLiveAndSerializesMultiTurnNativeAndTextTools() = runBlocking {
        val firstDelivered = CountDownLatch(1)
        val allowSecond = CountDownLatch(1)
        val requests = CopyOnWriteArrayList<RecordedRequest>()

        val (server, baseUrl) = startServer { path, query, body, exchange ->
            requests.add(RecordedRequest(path, query, body))
            if (body.optBoolean("stream", true)) {
                exchange.responseHeaders.add("Content-Type", "application/x-ndjson")
                exchange.sendResponseHeaders(200, 0)
                exchange.responseBody.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write("{\"message\":{\"role\":\"assistant\",\"thinking\":\"Step 1\"},\"done\":false}\n")
                    writer.flush()
                    allowSecond.await(5, TimeUnit.SECONDS)
                    writer.write("{\"message\":{\"role\":\"assistant\",\"content\":\"Done\",\"tool_calls\":[{\"function\":{\"name\":\"get_vedic_factors\",\"arguments\":{\"profileId\":\"9\"}}}]},\"done\":true,\"prompt_eval_count\":4,\"eval_count\":6}\n")
                    writer.flush()
                }
            } else {
                writeResponse(
                    exchange,
                    "application/json",
                    "{\"message\":{\"role\":\"assistant\",\"thinking\":\"NonStreamThink\",\"content\":\"NonStream\"},\"done\":true}"
                )
            }
        }

        val multiTurnMessages = listOf(
            AiMessage(role = "system", content = "You are an astrologer."),
            AiMessage(role = "user", content = "Check chart"),
            AiMessage(
                role = "assistant",
                content = "Calling tools",
                toolCalls = listOf(
                    ToolCall(id = "tc1", name = "get_vedic_factors", arguments = "{\"profileId\":\"7\"}"),
                    ToolCall(id = "tc2", name = "get_vedic_factors", arguments = "not-valid-json")
                )
            ),
            AiMessage(role = "tool", content = "{\"ok\":true}", toolCallId = "tc1", name = "get_vedic_factors")
        )

        try {
            val provider = OllamaNativeProvider()

            // 1. Streaming + native tools
            val nativeConfig = ProviderConfig(
                id = "ollama",
                name = "Ollama",
                description = "test",
                protocol = ProviderProtocol.OLLAMA_NATIVE,
                baseUrl = baseUrl,
                requiresApiKey = false,
                useStreaming = true,
                sendTools = true
            )
            val streamEvents = mutableListOf<StreamEvent>()
            provider.chatStream(
                messages = multiTurnMessages,
                model = "qwen3:8b",
                config = nativeConfig,
                tools = listOf(sampleTool)
            ).collect { ev ->
                streamEvents.add(ev)
                if (ev.type == "thinking") {
                    firstDelivered.countDown()
                    allowSecond.countDown()
                }
            }

            assertTrue("NDJSON thinking delta must arrive live before EOF", firstDelivered.await(1, TimeUnit.SECONDS))
            assertEquals("Step 1", streamEvents.first { it.type == "thinking" }.text)
            assertEquals("Done", streamEvents.first { it.type == "content" }.text)
            assertEquals("get_vedic_factors", streamEvents.first { it.type == "tool_call" }.toolCall?.name)
            assertEquals("finish", streamEvents.last().type)
            assertEquals(10, streamEvents.last().usage?.totalTokens)
            assertTrue(streamEvents.none { it.type == "done" })

            val nativeReq = requests[0].body
            assertTrue(nativeReq.has("tools"))
            val nativeMsgs = nativeReq.getJSONArray("messages")
            val assistantMsg = nativeMsgs.getJSONObject(2)
            assertEquals("assistant", assistantMsg.getString("role"))
            val serializedCalls = assistantMsg.getJSONArray("tool_calls")
            assertEquals(2, serializedCalls.length())
            assertEquals("7", serializedCalls.getJSONObject(0).getJSONObject("function").getJSONObject("arguments").getString("profileId"))
            // Malformed arguments fall back to empty JSON object
            assertEquals(0, serializedCalls.getJSONObject(1).getJSONObject("function").getJSONObject("arguments").length())
            val toolMsg = nativeMsgs.getJSONObject(3)
            assertEquals("tool", toolMsg.getString("role"))
            assertEquals("get_vedic_factors", toolMsg.getString("tool_name"))

            // 2. Non-streaming + text tools (sendTools = false)
            val textToolConfig = nativeConfig.copy(useStreaming = false, sendTools = false)
            val nonStreamEvents = provider.chatStream(
                messages = multiTurnMessages,
                model = "qwen3:8b",
                config = textToolConfig,
                tools = listOf(sampleTool)
            ).toList()

            val textReq = requests[1].body
            assertFalse(textReq.getBoolean("stream"))
            assertFalse(textReq.has("tools"))
            val textMsgs = textReq.getJSONArray("messages")
            assertTrue(textMsgs.getJSONObject(0).getString("content").contains("AVAILABLE TOOLS"))
            val textAssistant = textMsgs.getJSONObject(2)
            assertFalse(textAssistant.has("tool_calls"))
            assertTrue(textAssistant.getString("content").contains("««TOOL_CALL»»"))
            val textToolResult = textMsgs.getJSONObject(3)
            assertEquals("user", textToolResult.getString("role"))
            assertTrue(textToolResult.getString("content").startsWith("TOOL_RESULT get_vedic_factors:"))

            assertEquals("NonStreamThink", nonStreamEvents.first { it.type == "thinking" }.text)
            assertEquals("NonStream", nonStreamEvents.first { it.type == "content" }.text)
            assertEquals("finish", nonStreamEvents.last().type)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun anthropicProvider_handlesNonStreamingAndNonSseJsonAndSendTools() = runBlocking {
        val requests = CopyOnWriteArrayList<RecordedRequest>()
        val rawAnthropicJson = """
            {
              "id": "msg_1",
              "type": "message",
              "role": "assistant",
              "content": [
                {"type": "thinking", "thinking": "Claude thinks"},
                {"type": "text", "text": "Claude replies"},
                {"type": "tool_use", "id": "toolu_1", "name": "get_vedic_factors", "input": {"profileId": "3"}}
              ]
            }
        """.trimIndent()

        val (server, baseUrl) = startServer { path, query, body, exchange ->
            requests.add(RecordedRequest(path, query, body))
            // Return raw application/json for both non-streaming and streaming fallback test
            writeResponse(exchange, "application/json", rawAnthropicJson)
        }

        try {
            val provider = AnthropicProvider()
            val nonStreamingConfig = ProviderConfig(
                id = "anthropic",
                name = "Anthropic",
                description = "test",
                protocol = ProviderProtocol.ANTHROPIC,
                baseUrl = baseUrl,
                apiKey = "sk-ant",
                useStreaming = false,
                sendTools = false
            )
            val nonStreamEvents = provider.chatStream(
                messages = listOf(AiMessage(role = "user", content = "Hi")),
                model = "claude-sonnet-4-20250514",
                config = nonStreamingConfig,
                tools = listOf(sampleTool)
            ).toList()

            assertFalse(requests[0].body.getBoolean("stream"))
            assertFalse(requests[0].body.has("tools"))
            assertEquals("Claude thinks", nonStreamEvents.first { it.type == "thinking" }.text)
            assertEquals("Claude replies", nonStreamEvents.first { it.type == "content" }.text)
            assertEquals("toolu_1", nonStreamEvents.first { it.type == "tool_call" }.toolCall?.id)
            assertEquals("finish", nonStreamEvents.last().type)
            assertEquals("tool_calls", nonStreamEvents.last().finishReason)

            // Also verify when useStreaming = true but server returns raw JSON via readLines
            val fallbackEvents = provider.chatStream(
                messages = listOf(AiMessage(role = "user", content = "Hi")),
                model = "claude-sonnet-4-20250514",
                config = nonStreamingConfig.copy(useStreaming = true, sendTools = true),
                tools = listOf(sampleTool)
            ).toList()

            assertTrue(requests[1].body.getBoolean("stream"))
            assertTrue(requests[1].body.has("tools"))
            assertEquals("Claude replies", fallbackEvents.first { it.type == "content" }.text)
            assertEquals("finish", fallbackEvents.last().type)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun geminiProvider_honorsEndpointOverridesStreamingAndSendTools() = runBlocking {
        val requests = CopyOnWriteArrayList<RecordedRequest>()
        val rawGeminiJson = """
            {
              "candidates": [{
                "content": {
                  "parts": [
                    {"thought": true, "text": "Gem thought"},
                    {"text": "Gem answer"},
                    {"functionCall": {"name": "get_vedic_factors", "args": {"profileId": "5"}}}
                  ]
                }
              }]
            }
        """.trimIndent()

        val (server, baseUrl) = startServer { path, query, body, exchange ->
            requests.add(RecordedRequest(path, query, body))
            writeResponse(exchange, "application/json", rawGeminiJson)
        }

        val multiTurn = listOf(
            AiMessage(role = "system", content = "Sys"),
            AiMessage(role = "user", content = "Hi"),
            AiMessage(role = "assistant", content = "", toolCalls = listOf(ToolCall("c1", "get_vedic_factors", "{\"profileId\":\"5\"}"))),
            AiMessage(role = "tool", content = "{\"ok\":true}", toolCallId = "c1", name = "get_vedic_factors")
        )

        try {
            val provider = GeminiProvider()
            // 1. Non-streaming + custom queryParams + sendTools = false
            val nonStreamConfig = ProviderConfig(
                id = "gemini",
                name = "Gemini",
                description = "test",
                protocol = ProviderProtocol.GEMINI,
                baseUrl = baseUrl,
                apiKey = "gem-key",
                queryParams = mapOf("trace" to "1"),
                useStreaming = false,
                sendTools = false
            )
            val nonStreamEvents = provider.chatStream(
                messages = multiTurn,
                model = "gemini-2.5-flash",
                config = nonStreamConfig,
                tools = listOf(sampleTool)
            ).toList()

            assertEquals("/models/gemini-2.5-flash:generateContent", requests[0].path)
            assertTrue(requests[0].query.orEmpty().contains("trace=1"))
            assertTrue(requests[0].query.orEmpty().contains("key=gem-key"))
            assertFalse(requests[0].query.orEmpty().contains("alt=sse"))
            assertFalse(requests[0].body.has("tools"))
            val sysText = requests[0].body.getJSONObject("systemInstruction").getJSONArray("parts").getJSONObject(0).getString("text")
            assertTrue(sysText.contains("AVAILABLE TOOLS"))
            val contents = requests[0].body.getJSONArray("contents")
            assertTrue(contents.getJSONObject(1).getJSONArray("parts").getJSONObject(0).getString("text").contains("««TOOL_CALL»»"))
            assertTrue(contents.getJSONObject(2).getJSONArray("parts").getJSONObject(0).getString("text").startsWith("TOOL_RESULT get_vedic_factors:"))

            assertEquals("Gem thought", nonStreamEvents.first { it.type == "thinking" }.text)
            assertEquals("Gem answer", nonStreamEvents.first { it.type == "content" }.text)
            assertEquals("get_vedic_factors", nonStreamEvents.first { it.type == "tool_call" }.toolCall?.name)
            assertEquals("finish", nonStreamEvents.last().type)

            // 2. Streaming + custom chatPath + sendTools = true + raw JSON via readLines
            val customPathConfig = nonStreamConfig.copy(
                chatPath = "/proxy/gemini",
                useStreaming = true,
                sendTools = true
            )
            val streamFallbackEvents = provider.chatStream(
                messages = listOf(AiMessage(role = "user", content = "Hi")),
                model = "gemini-2.5-flash",
                config = customPathConfig,
                tools = listOf(sampleTool)
            ).toList()

            assertEquals("/proxy/gemini", requests[1].path)
            assertTrue(requests[1].query.orEmpty().contains("alt=sse"))
            assertTrue(requests[1].query.orEmpty().contains("trace=1"))
            assertTrue(requests[1].body.has("tools"))
            assertEquals("Gem answer", streamFallbackEvents.first { it.type == "content" }.text)
            assertEquals("finish", streamFallbackEvents.last().type)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun openAiCompatibleProvider_honorsSendToolsFalseAndUseStreamingFalse() = runBlocking {
        val requests = CopyOnWriteArrayList<RecordedRequest>()
        val (server, baseUrl) = startServer { path, query, body, exchange ->
            requests.add(RecordedRequest(path, query, body))
            val resp = """
                {
                  "choices": [{
                    "message": {
                      "reasoning_content": "Compat think",
                      "content": "Compat answer"
                    }
                  }]
                }
            """.trimIndent()
            writeResponse(exchange, "application/json", resp)
        }

        try {
            val provider = OpenAiCompatibleProvider()
            val config = ProviderConfig(
                id = "openai",
                name = "OpenAI",
                description = "test",
                protocol = ProviderProtocol.OPENAI_COMPATIBLE,
                baseUrl = baseUrl,
                apiKey = "sk-test",
                useStreaming = false,
                sendTools = false
            )
            val events = provider.chatStream(
                messages = listOf(AiMessage(role = "system", content = "Sys"), AiMessage(role = "user", content = "Hi")),
                model = "gpt-4o",
                config = config,
                tools = listOf(sampleTool)
            ).toList()

            assertEquals(1, requests.size)
            val body = requests.single().body
            assertFalse(body.getBoolean("stream"))
            assertFalse(body.has("tools"))
            assertNull(body.optJSONArray("tools"))
            val sysMsg = body.getJSONArray("messages").getJSONObject(0).getString("content")
            assertTrue(sysMsg.contains("AVAILABLE TOOLS"))

            assertEquals("Compat think", events.first { it.type == "thinking" }.text)
            assertEquals("Compat answer", events.first { it.type == "content" }.text)
            assertEquals("finish", events.last().type)
            assertNotNull(events.last().finishReason)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun responsesAndOllama_stopEarlyOnInlineStreamError() = runBlocking {
        val (server, baseUrl) = startServer { path, _, _, exchange ->
            if (path.endsWith("/responses")) {
                exchange.responseHeaders.add("Content-Type", "text/event-stream")
                exchange.sendResponseHeaders(200, 0)
                exchange.responseBody.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write("event: response.output_text.delta\ndata: {\"type\":\"response.output_text.delta\",\"delta\":\"Before error\"}\n\n")
                    writer.write("event: response.failed\ndata: {\"type\":\"response.failed\",\"error\":{\"message\":\"Quota exceeded\"}}\n\n")
                    writer.write("event: response.output_text.delta\ndata: {\"type\":\"response.output_text.delta\",\"delta\":\"After error\"}\n\n")
                    writer.flush()
                }
            } else {
                exchange.responseHeaders.add("Content-Type", "application/x-ndjson")
                exchange.sendResponseHeaders(200, 0)
                exchange.responseBody.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write("{\"message\":{\"role\":\"assistant\",\"content\":\"Before error\"},\"done\":false}\n")
                    writer.write("{\"error\":\"Model crashed\"}\n")
                    writer.write("{\"message\":{\"role\":\"assistant\",\"content\":\"After error\"},\"done\":true}\n")
                    writer.flush()
                }
            }
        }

        try {
            val respEvents = OpenAiResponsesProvider().chatStream(
                messages = listOf(AiMessage(role = "user", content = "Hi")),
                model = "gpt-5",
                config = ProviderConfig(
                    id = "resp",
                    name = "Responses",
                    description = "test",
                    protocol = ProviderProtocol.OPENAI_RESPONSES,
                    baseUrl = baseUrl,
                    apiKey = "sk-test",
                    useStreaming = true
                )
            ).toList()

            assertEquals(listOf("content", "error"), respEvents.map { it.type })
            assertEquals("Before error", respEvents[0].text)
            assertTrue(respEvents[1].error.orEmpty().contains("Quota exceeded"))

            val ollamaEvents = OllamaNativeProvider().chatStream(
                messages = listOf(AiMessage(role = "user", content = "Hi")),
                model = "qwen3:8b",
                config = ProviderConfig(
                    id = "ollama",
                    name = "Ollama",
                    description = "test",
                    protocol = ProviderProtocol.OLLAMA_NATIVE,
                    baseUrl = baseUrl,
                    requiresApiKey = false,
                    useStreaming = true
                )
            ).toList()

            assertEquals(listOf("content", "error"), ollamaEvents.map { it.type })
            assertEquals("Before error", ollamaEvents[0].text)
            assertTrue(ollamaEvents[1].error.orEmpty().contains("Model crashed"))
        } finally {
            server.stop(0)
        }
    }
}
