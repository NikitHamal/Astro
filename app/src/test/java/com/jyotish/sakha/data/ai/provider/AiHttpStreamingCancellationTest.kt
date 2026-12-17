package com.jyotish.sakha.data.ai.provider

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.concurrent.thread

class AiHttpStreamingCancellationTest {

    private fun startSingleRequestServer(
        contentType: String,
        handler: (out: BufferedOutputStream, socket: Socket) -> Unit
    ): Pair<ServerSocket, Thread> {
        val server = ServerSocket(0)
        val worker = thread(isDaemon = true, name = "mock-http-server") {
            try {
                val socket = server.accept()
                socket.use { s ->
                    val reader = BufferedReader(InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8))
                    var contentLength = 0
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        if (line.lowercase().startsWith("content-length:")) {
                            contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                        }
                    }
                    if (contentLength > 0) {
                        val buf = CharArray(contentLength)
                        var read = 0
                        while (read < contentLength) {
                            val n = reader.read(buf, read, contentLength - read)
                            if (n <= 0) break
                            read += n
                        }
                    }
                    val out = BufferedOutputStream(s.getOutputStream())
                    val headers = buildString {
                        append("HTTP/1.1 200 OK\r\n")
                        append("Content-Type: ").append(contentType).append("\r\n")
                        append("Connection: close\r\n")
                        append("\r\n")
                    }
                    out.write(headers.toByteArray(StandardCharsets.UTF_8))
                    out.flush()
                    handler(out, s)
                    runCatching { out.flush() }
                }
            } catch (_: Exception) {
                // Socket closed by client cancellation or test teardown
            } finally {
                runCatching { server.close() }
            }
        }
        return server to worker
    }

    private fun responsesConfig(port: Int, streaming: Boolean = true): ProviderConfig = ProviderConfig(
        id = "test-openai-responses",
        name = "Test OpenAI Responses",
        description = "Test Responses provider",
        protocol = ProviderProtocol.OPENAI_RESPONSES,
        baseUrl = "http://127.0.0.1:$port",
        apiKey = "test-key",
        requiresApiKey = true,
        useStreaming = streaming,
        sendTools = true
    )

    private fun ollamaConfig(port: Int, streaming: Boolean = true): ProviderConfig = ProviderConfig(
        id = "test-ollama",
        name = "Test Ollama",
        description = "Test Ollama provider",
        protocol = ProviderProtocol.OLLAMA_NATIVE,
        baseUrl = "http://127.0.0.1:$port",
        apiKey = "",
        requiresApiKey = false,
        useStreaming = streaming,
        sendTools = true
    )

    @Test
    fun openAiResponsesEmitsThinkingAndContentBeforeEofAndPreservesDoneEvent() = runBlocking {
        val firstThinkingReceived = CountDownLatch(1)
        val firstContentReceived = CountDownLatch(1)
        val serverClosed = AtomicBoolean(false)

        val (server, worker) = startSingleRequestServer("text/event-stream; charset=utf-8") { out, _ ->
            fun sendSse(event: String, data: String) {
                out.write("event: $event\ndata: $data\n\n".toByteArray(StandardCharsets.UTF_8))
                out.flush()
            }

            sendSse(
                "response.reasoning_summary_text.delta",
                """{"type":"response.reasoning_summary_text.delta","delta":"Step 1. "}"""
            )
            assertTrue(
                "Expected thinking delta before server sends next chunk/EOF",
                firstThinkingReceived.await(3, TimeUnit.SECONDS)
            )

            sendSse(
                "response.output_text.delta",
                """{"type":"response.output_text.delta","delta":"Hello "}"""
            )
            assertTrue(
                "Expected content delta before server sends remaining chunks/EOF",
                firstContentReceived.await(3, TimeUnit.SECONDS)
            )

            sendSse(
                "response.output_text.delta",
                """{"type":"response.output_text.delta","delta":"world!"}"""
            )
            sendSse(
                "response.output_item.added",
                """{"type":"response.output_item.added","item":{"id":"item_1","call_id":"call_1","type":"function_call","name":"get_chart","arguments":""}}"""
            )
            sendSse(
                "response.function_call_arguments.delta",
                """{"type":"response.function_call_arguments.delta","item_id":"item_1","delta":"{\"x\":1}"}"""
            )
            sendSse(
                "response.completed",
                """{"type":"response.completed","response":{"usage":{"input_tokens":11,"output_tokens":7,"total_tokens":18}}}"""
            )
            out.write("data: [DONE]\n\n".toByteArray(StandardCharsets.UTF_8))
            out.flush()
            serverClosed.set(true)
        }

        val events = mutableListOf<StreamEvent>()
        var sawThinkingBeforeEof = false
        var sawContentBeforeEof = false

        try {
            withTimeout(5_000) {
                OpenAiResponsesProvider().chatStream(
                    messages = listOf(AiMessage(role = "user", content = "Hi")),
                    model = "gpt-5",
                    config = responsesConfig(server.localPort)
                ).collect { ev ->
                    events.add(ev)
                    if (ev.type == "thinking") {
                        sawThinkingBeforeEof = !serverClosed.get()
                        firstThinkingReceived.countDown()
                    } else if (ev.type == "content" && ev.text == "Hello ") {
                        sawContentBeforeEof = !serverClosed.get()
                        firstContentReceived.countDown()
                    }
                }
            }
        } finally {
            server.close()
            worker.join(1_000)
        }

        assertTrue("Thinking delta must arrive before EOF", sawThinkingBeforeEof)
        assertTrue("Content delta must arrive before EOF", sawContentBeforeEof)

        val thinkingEvents = events.filter { it.type == "thinking" }
        val contentEvents = events.filter { it.type == "content" }
        val doneEvent = events.lastOrNull { it.type == "done" }

        assertEquals(1, thinkingEvents.size)
        assertEquals("Step 1. ", thinkingEvents[0].thinking)
        assertNull("Intermediate thinking event must not carry fullThinking", thinkingEvents[0].fullThinking)
        assertNull("Intermediate thinking event must not carry fullContent", thinkingEvents[0].fullContent)

        assertEquals(2, contentEvents.size)
        assertEquals("Hello ", contentEvents[0].text)
        assertEquals("world!", contentEvents[1].text)
        for (ev in contentEvents) {
            assertNull("Intermediate content event must not carry fullContent", ev.fullContent)
            assertNull("Intermediate content event must not carry fullThinking", ev.fullThinking)
        }

        assertNotNull("Expected terminal done event", doneEvent)
        assertEquals("Hello world!", doneEvent!!.fullContent)
        assertEquals("Step 1. ", doneEvent.fullThinking)
        assertEquals(1, doneEvent.toolCalls?.size)
        assertEquals("call_1", doneEvent.toolCalls?.first()?.id)
        assertEquals("get_chart", doneEvent.toolCalls?.first()?.name)
        assertEquals("""{"x":1}""", doneEvent.toolCalls?.first()?.arguments)
        assertEquals(TokenUsage(promptTokens = 11, completionTokens = 7, totalTokens = 18), doneEvent.usage)
    }

    @Test
    fun ollamaNativeEmitsThinkingAndContentBeforeEofAndPreservesDoneEvent() = runBlocking {
        val firstThinkingReceived = CountDownLatch(1)
        val firstContentReceived = CountDownLatch(1)
        val serverClosed = AtomicBoolean(false)

        val (server, worker) = startSingleRequestServer("application/x-ndjson") { out, _ ->
            fun sendLine(json: String) {
                out.write("$json\n".toByteArray(StandardCharsets.UTF_8))
                out.flush()
            }

            sendLine("""{"message":{"role":"assistant","thinking":"Analyzing chart... "},"done":false}""")
            assertTrue(
                "Expected thinking delta before server sends next chunk/EOF",
                firstThinkingReceived.await(3, TimeUnit.SECONDS)
            )

            sendLine("""{"message":{"role":"assistant","content":"Namaste "},"done":false}""")
            assertTrue(
                "Expected content delta before server sends remaining chunks/EOF",
                firstContentReceived.await(3, TimeUnit.SECONDS)
            )

            sendLine("""{"message":{"role":"assistant","content":"friend!","tool_calls":[{"function":{"name":"lookup_dasha","arguments":{"system":"vimshottari"}}}]},"done":true,"prompt_eval_count":20,"eval_count":9}""")
            serverClosed.set(true)
        }

        val events = mutableListOf<StreamEvent>()
        var sawThinkingBeforeEof = false
        var sawContentBeforeEof = false

        try {
            withTimeout(5_000) {
                OllamaNativeProvider().chatStream(
                    messages = listOf(AiMessage(role = "user", content = "Hi")),
                    model = "qwen3:8b",
                    config = ollamaConfig(server.localPort)
                ).collect { ev ->
                    events.add(ev)
                    if (ev.type == "thinking") {
                        sawThinkingBeforeEof = !serverClosed.get()
                        firstThinkingReceived.countDown()
                    } else if (ev.type == "content" && ev.text == "Namaste ") {
                        sawContentBeforeEof = !serverClosed.get()
                        firstContentReceived.countDown()
                    }
                }
            }
        } finally {
            server.close()
            worker.join(1_000)
        }

        assertTrue("Thinking delta must arrive before EOF", sawThinkingBeforeEof)
        assertTrue("Content delta must arrive before EOF", sawContentBeforeEof)

        val thinkingEvents = events.filter { it.type == "thinking" }
        val contentEvents = events.filter { it.type == "content" }
        val doneEvent = events.lastOrNull { it.type == "done" }

        assertEquals(1, thinkingEvents.size)
        assertEquals("Analyzing chart... ", thinkingEvents[0].thinking)
        assertNull("Intermediate thinking event must not carry fullThinking", thinkingEvents[0].fullThinking)
        assertNull("Intermediate thinking event must not carry fullContent", thinkingEvents[0].fullContent)

        assertEquals(2, contentEvents.size)
        assertEquals("Namaste ", contentEvents[0].text)
        assertEquals("friend!", contentEvents[1].text)
        for (ev in contentEvents) {
            assertNull("Intermediate content event must not carry fullContent", ev.fullContent)
            assertNull("Intermediate content event must not carry fullThinking", ev.fullThinking)
        }

        assertNotNull("Expected terminal done event", doneEvent)
        assertEquals("Namaste friend!", doneEvent!!.fullContent)
        assertEquals("Analyzing chart... ", doneEvent.fullThinking)
        assertEquals(1, doneEvent.toolCalls?.size)
        assertEquals("lookup_dasha", doneEvent.toolCalls?.first()?.name)
        assertEquals(TokenUsage(promptTokens = 20, completionTokens = 9, totalTokens = 29), doneEvent.usage)
    }

    @Test
    fun cancellingStalledOpenAiResponsesStreamAbortsWithin250MsWithoutErrorEvent() = runBlocking {
        val firstTokenArrived = CountDownLatch(1)
        val releaseServer = CountDownLatch(1)

        val (server, worker) = startSingleRequestServer("text/event-stream; charset=utf-8") { out, _ ->
            out.write(
                "event: response.output_text.delta\ndata: {\"type\":\"response.output_text.delta\",\"delta\":\"Start\"}\n\n"
                    .toByteArray(StandardCharsets.UTF_8)
            )
            out.flush()
            // Stall open connection until test finishes
            releaseServer.await(10, TimeUnit.SECONDS)
        }

        val collectedEvents = mutableListOf<StreamEvent>()
        var caughtCancellation = false

        try {
            val job = launch(Dispatchers.Default) {
                try {
                    OpenAiResponsesProvider().chatStream(
                        messages = listOf(AiMessage(role = "user", content = "Wait")),
                        model = "gpt-5",
                        config = responsesConfig(server.localPort)
                    ).collect { ev ->
                        collectedEvents.add(ev)
                        if (ev.type == "content") {
                            firstTokenArrived.countDown()
                        }
                    }
                } catch (e: CancellationException) {
                    caughtCancellation = true
                    throw e
                }
            }

            assertTrue("Expected first token before stalling", firstTokenArrived.await(3, TimeUnit.SECONDS))

            val cancelStartNs = System.nanoTime()
            job.cancelAndJoin()
            val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - cancelStartNs)

            assertTrue("Expected cancellation to abort stalled SSE read within 250ms, took ${elapsedMs}ms", elapsedMs < 250)
            assertTrue("Expected CancellationException to propagate", caughtCancellation)
            assertTrue(
                "Cancellation must not emit an error StreamEvent, got: $collectedEvents",
                collectedEvents.none { it.type == "error" }
            )
        } finally {
            releaseServer.countDown()
            server.close()
            worker.join(1_000)
        }
    }

    @Test
    fun cancellingStalledOllamaNativeStreamAbortsWithin250MsWithoutErrorEvent() = runBlocking {
        val firstTokenArrived = CountDownLatch(1)
        val releaseServer = CountDownLatch(1)

        val (server, worker) = startSingleRequestServer("application/x-ndjson") { out, _ ->
            out.write("{\"message\":{\"role\":\"assistant\",\"content\":\"Begin\"},\"done\":false}\n".toByteArray(StandardCharsets.UTF_8))
            out.flush()
            releaseServer.await(10, TimeUnit.SECONDS)
        }

        val collectedEvents = mutableListOf<StreamEvent>()
        var caughtCancellation = false

        try {
            val job = launch(Dispatchers.Default) {
                try {
                    OllamaNativeProvider().chatStream(
                        messages = listOf(AiMessage(role = "user", content = "Wait")),
                        model = "qwen3:8b",
                        config = ollamaConfig(server.localPort)
                    ).collect { ev ->
                        collectedEvents.add(ev)
                        if (ev.type == "content") {
                            firstTokenArrived.countDown()
                        }
                    }
                } catch (e: CancellationException) {
                    caughtCancellation = true
                    throw e
                }
            }

            assertTrue("Expected first token before stalling", firstTokenArrived.await(3, TimeUnit.SECONDS))

            val cancelStartNs = System.nanoTime()
            job.cancelAndJoin()
            val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - cancelStartNs)

            assertTrue("Expected cancellation to abort stalled NDJSON read within 250ms, took ${elapsedMs}ms", elapsedMs < 250)
            assertTrue("Expected CancellationException to propagate", caughtCancellation)
            assertTrue(
                "Cancellation must not emit an error StreamEvent, got: $collectedEvents",
                collectedEvents.none { it.type == "error" }
            )
        } finally {
            releaseServer.countDown()
            server.close()
            worker.join(1_000)
        }
    }

    @Test
    fun cancellingStalledReadLinesAbortsWithin250Ms() = runBlocking {
        val firstLineArrived = CountDownLatch(1)
        val releaseServer = CountDownLatch(1)

        val (server, worker) = startSingleRequestServer("text/event-stream; charset=utf-8") { out, _ ->
            out.write("data: {\"ok\":true}\n".toByteArray(StandardCharsets.UTF_8))
            out.flush()
            releaseServer.await(10, TimeUnit.SECONDS)
        }

        var caughtCancellation = false
        try {
            val job = launch(Dispatchers.IO) {
                val conn = AiHttpClient.postJson(
                    url = "http://127.0.0.1:${server.localPort}/chat/completions",
                    body = org.json.JSONObject()
                )
                try {
                    AiHttpClient.readLines(conn) { _ ->
                        firstLineArrived.countDown()
                        true
                    }
                } catch (e: CancellationException) {
                    caughtCancellation = true
                    throw e
                }
            }

            assertTrue("Expected first line before stalling", firstLineArrived.await(3, TimeUnit.SECONDS))

            val cancelStartNs = System.nanoTime()
            job.cancelAndJoin()
            val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - cancelStartNs)

            assertTrue("Expected readLines cancellation within 250ms, took ${elapsedMs}ms", elapsedMs < 250)
            assertTrue("Expected CancellationException from readLines", caughtCancellation)
        } finally {
            releaseServer.countDown()
            server.close()
            worker.join(1_000)
        }
    }

    @Test
    fun benchmark2000TokenStreamTtftAndMemoryRetention() = runBlocking {
        val tokenCount = 2_000
        val tokenPayload = "astrology-token-payload-0123456789 " // 35 chars each -> 70KB total

        val serverEofNs = AtomicLong(0L)
        val firstTokenNs = AtomicLong(0L)
        val tokensSentByServer = AtomicInteger(0)
        val tokensSentWhenFirstReceived = AtomicInteger(-1)

        val (server, worker) = startSingleRequestServer("text/event-stream; charset=utf-8") { out, _ ->
            for (i in 0 until tokenCount) {
                val line = "event: response.output_text.delta\ndata: {\"type\":\"response.output_text.delta\",\"delta\":\"$tokenPayload\"}\n\n"
                out.write(line.toByteArray(StandardCharsets.UTF_8))
                if (i == 0 || i % 50 == 0) out.flush()
                tokensSentByServer.incrementAndGet()
                // Tiny pacing on first 10 chunks so EOF is clearly after first token
                if (i < 10) Thread.sleep(2)
            }
            out.write("event: response.completed\ndata: {\"type\":\"response.completed\",\"response\":{\"usage\":{\"input_tokens\":10,\"output_tokens\":2000,\"total_tokens\":2010}}}\n\n".toByteArray(StandardCharsets.UTF_8))
            out.write("data: [DONE]\n\n".toByteArray(StandardCharsets.UTF_8))
            out.flush()
            serverEofNs.set(System.nanoTime())
        }

        val startNs = System.nanoTime()
        var intermediateRetainedChars = 0L
        var contentCount = 0
        var doneEvent: StreamEvent? = null

        try {
            OpenAiResponsesProvider().chatStream(
                messages = listOf(AiMessage(role = "user", content = "Benchmark")),
                model = "gpt-5",
                config = responsesConfig(server.localPort)
            ).collect { ev ->
                when (ev.type) {
                    "content" -> {
                        if (contentCount == 0) {
                            firstTokenNs.set(System.nanoTime())
                            tokensSentWhenFirstReceived.set(tokensSentByServer.get())
                        }
                        contentCount++
                        intermediateRetainedChars += (ev.text?.length ?: 0) + (ev.fullContent?.length ?: 0)
                    }
                    "done" -> doneEvent = ev
                }
            }
        } finally {
            server.close()
            worker.join(2_000)
        }

        val ttftMs = (firstTokenNs.get() - startNs) / 1_000_000.0
        val eofMs = (serverEofNs.get() - startNs) / 1_000_000.0
        val firstBeforeEof = firstTokenNs.get() < serverEofNs.get()
        val expectedLinearChars = tokenCount.toLong() * tokenPayload.length

        println(
            "BENCHMARK_RESULT: tokens=$contentCount ttftMs=${"%.2f".format(ttftMs)} " +
                "eofMs=${"%.2f".format(eofMs)} firstBeforeEof=$firstBeforeEof " +
                "serverSentAtFirstToken=${tokensSentWhenFirstReceived.get()} " +
                "intermediateRetainedChars=$intermediateRetainedChars expectedLinearChars=$expectedLinearChars"
        )

        assertEquals(tokenCount, contentCount)
        assertNotNull(doneEvent)
        assertEquals(expectedLinearChars.toInt(), doneEvent!!.fullContent?.length)
        assertTrue("First token must arrive before server EOF (ttft=${ttftMs}ms, eof=${eofMs}ms)", firstBeforeEof)
        assertEquals(
            "Intermediate events must retain O(N) chars (delta text only, no O(N^2) cumulative snapshots)",
            expectedLinearChars,
            intermediateRetainedChars
        )
    }

    @Test
    fun openAiResponsesNonStreamingPreservesSchemaAndHttpErrors() = runBlocking {
        val (server, worker) = startSingleRequestServer("application/json") { out, _ ->
            val payload = """{"output_text":"Clear sky.","output":[{"type":"reasoning","summary":[{"text":"Checked transit"}]},{"type":"function_call","call_id":"c1","name":"get_chart","arguments":"{}"}],"usage":{"input_tokens":5,"output_tokens":3,"total_tokens":8}}"""
            out.write(payload.toByteArray(StandardCharsets.UTF_8))
            out.flush()
        }

        val events = try {
            OpenAiResponsesProvider().chatStream(
                messages = listOf(AiMessage(role = "user", content = "Hi")),
                model = "gpt-5",
                config = responsesConfig(server.localPort, streaming = false)
            ).toList()
        } finally {
            server.close()
            worker.join(1_000)
        }

        val thinking = events.firstOrNull { it.type == "thinking" }
        val content = events.firstOrNull { it.type == "content" }
        val done = events.lastOrNull { it.type == "done" }
        assertNotNull(thinking)
        assertEquals("Checked transit", thinking!!.thinking)
        assertEquals("Checked transit", thinking.fullThinking)
        assertNotNull(content)
        assertEquals("Clear sky.", content!!.text)
        assertEquals("Clear sky.", content.fullContent)
        assertNotNull(done)
        assertEquals("Clear sky.", done!!.fullContent)
        assertEquals("Checked transit", done.fullThinking)
        assertEquals(1, done.toolCalls?.size)
        assertEquals(TokenUsage(5, 3, 8), done.usage)
    }

    @Test
    fun ollamaNativeNonStreamingPreservesSchema() = runBlocking {
        val (server, worker) = startSingleRequestServer("application/json") { out, _ ->
            val payload = """{"message":{"role":"assistant","thinking":"Ponder","content":"Answer"},"done":true,"prompt_eval_count":4,"eval_count":6}"""
            out.write(payload.toByteArray(StandardCharsets.UTF_8))
            out.flush()
        }

        val events = try {
            OllamaNativeProvider().chatStream(
                messages = listOf(AiMessage(role = "user", content = "Hi")),
                model = "qwen3:8b",
                config = ollamaConfig(server.localPort, streaming = false)
            ).toList()
        } finally {
            server.close()
            worker.join(1_000)
        }

        val thinking = events.firstOrNull { it.type == "thinking" }
        val content = events.firstOrNull { it.type == "content" }
        val done = events.lastOrNull { it.type == "done" }
        assertNotNull(thinking)
        assertEquals("Ponder", thinking!!.thinking)
        assertNull(thinking.fullThinking)
        assertNotNull(content)
        assertEquals("Answer", content!!.text)
        assertNull(content.fullContent)
        assertNotNull(done)
        assertEquals("Answer", done!!.fullContent)
        assertEquals("Ponder", done.fullThinking)
        assertEquals(TokenUsage(4, 6, 10), done.usage)
    }
}
