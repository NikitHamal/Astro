package com.jyotish.sakha.data.ai.provider

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.URL
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class AiHttpClientStreamingTest {

    @Test
    fun readSseEvents_deliversLiveBeforeEofAndStopsOnFalse() = runBlocking(Dispatchers.IO) {
        val firstChunkReceived = CountDownLatch(1)
        val allowSecondChunk = CountDownLatch(1)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = Executors.newSingleThreadExecutor()
        server.createContext("/sse") { exchange ->
            exchange.responseHeaders.add("Content-Type", "text/event-stream")
            exchange.sendResponseHeaders(200, 0)
            exchange.responseBody.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write("event: delta\ndata: {\"chunk\":1}\n\n")
                writer.flush()
                // Hold stream open until client proves it received chunk 1 live
                allowSecondChunk.await(5, TimeUnit.SECONDS)
                writer.write("event: error\ndata: {\"error\":\"stop\"}\n\n")
                writer.flush()
                writer.write("event: delta\ndata: {\"chunk\":3}\n\n")
                writer.flush()
            }
        }
        server.start()
        try {
            val port = server.address.port
            val connection = URL("http://127.0.0.1:$port/sse").openConnection() as HttpURLConnection
            val received = mutableListOf<Pair<String?, String>>()
            try {
                AiHttpClient.readSseEvents(connection) { eventType, data ->
                    received.add(eventType to data)
                    if (received.size == 1) {
                        firstChunkReceived.countDown()
                        allowSecondChunk.countDown()
                        true
                    } else {
                        // Return false on second event to verify early termination before chunk 3
                        false
                    }
                }
            } finally {
                connection.disconnect()
            }

            assertTrue("First SSE event must arrive before EOF", firstChunkReceived.await(1, TimeUnit.SECONDS))
            assertEquals(2, received.size)
            assertEquals("delta" to "{\"chunk\":1}", received[0])
            assertEquals("error" to "{\"error\":\"stop\"}", received[1])
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun readNdjsonLines_deliversLiveBeforeEofAndStopsOnFalse() = runBlocking(Dispatchers.IO) {
        val firstLineReceived = CountDownLatch(1)
        val allowSecondLine = CountDownLatch(1)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = Executors.newSingleThreadExecutor()
        server.createContext("/ndjson") { exchange ->
            exchange.responseHeaders.add("Content-Type", "application/x-ndjson")
            exchange.sendResponseHeaders(200, 0)
            exchange.responseBody.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write("{\"line\":1}\n")
                writer.flush()
                allowSecondLine.await(5, TimeUnit.SECONDS)
                writer.write("{\"error\":\"boom\"}\n")
                writer.flush()
                writer.write("{\"line\":3}\n")
                writer.flush()
            }
        }
        server.start()
        try {
            val port = server.address.port
            val connection = URL("http://127.0.0.1:$port/ndjson").openConnection() as HttpURLConnection
            val received = mutableListOf<String>()
            try {
                AiHttpClient.readNdjsonLines(connection) { line ->
                    received.add(line)
                    if (received.size == 1) {
                        firstLineReceived.countDown()
                        allowSecondLine.countDown()
                        true
                    } else {
                        false
                    }
                }
            } finally {
                connection.disconnect()
            }

            assertTrue("First NDJSON line must arrive before EOF", firstLineReceived.await(1, TimeUnit.SECONDS))
            assertEquals(listOf("{\"line\":1}", "{\"error\":\"boom\"}"), received)
        } finally {
            server.stop(0)
        }
    }
}
