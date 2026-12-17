package com.jyotish.sakha.ui.viewmodel

import com.jyotish.sakha.ui.components.ContentCleaner
import com.jyotish.sakha.ui.screen.ai.formatLiveStreamText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

class ChatStreamThrottlingTest {

    @Before
    fun setUp() {
        ContentCleaner.clearDisplayCacheForTest()
    }

    @Test
    fun throttleIntervalIsWithin50To80MsWindow() {
        assertTrue(
            "Expected STREAM_THROTTLE_INTERVAL_MS ($STREAM_THROTTLE_INTERVAL_MS) to be in 50..80 ms",
            STREAM_THROTTLE_INTERVAL_MS in 50L..80L
        )
    }

    @Test
    fun coalescesRapidTokensToAtMostOneEmissionPerWindow() = runBlocking {
        var nowMs = 0L
        val pendingTimers = mutableListOf<Pair<Long, CompletableDeferred<Unit>>>()
        val emissions = mutableListOf<Pair<Long, String>>()

        val coalescer = StreamTextCoalescer(
            scope = this,
            intervalMs = STREAM_THROTTLE_INTERVAL_MS,
            clockMs = { nowMs },
            delayFn = { waitMs ->
                val gate = CompletableDeferred<Unit>()
                pendingTimers.add((nowMs + waitMs) to gate)
                gate.await()
            },
            onEmit = { text -> emissions.add(nowMs to text) }
        )

        val sb = StringBuilder()
        // 160 tokens arriving every 2 ms over 320 ms.
        for (i in 1..160) {
            sb.append("tok$i ")
            coalescer.offer(sb.toString())
            nowMs += 2L

            // Fire any scheduled timers whose target virtual time has elapsed.
            val due = pendingTimers.filter { it.first <= nowMs }
            if (due.isNotEmpty()) {
                pendingTimers.removeAll(due)
                due.forEach { it.second.complete(Unit) }
                // Yield so the launched timer coroutine completes flushFromTimer.
                kotlinx.coroutines.yield()
            }
        }
        coalescer.flush()

        // 320 ms / 64 ms = 5 intervals -> at most 1 leading + 5 interval emissions + 1 terminal flush.
        assertTrue(
            "Expected <= 7 emissions for 320ms window, got ${emissions.size}",
            emissions.size <= 7
        )
        assertEquals(sb.toString(), emissions.last().second)

        // Verify consecutive non-terminal emissions are spaced by at least STREAM_THROTTLE_INTERVAL_MS.
        for (i in 1 until emissions.size - 1) {
            val delta = emissions[i].first - emissions[i - 1].first
            assertTrue(
                "Emissions $i and ${i - 1} were only ${delta}ms apart",
                delta >= STREAM_THROTTLE_INTERVAL_MS
            )
        }
    }

    @Test
    fun simulated1500TokenStreamReducesEmissionsAndCleaningByOver90Percent() = runBlocking {
        // Seed displayCache with 32 prior completed messages to ensure streaming never evicts them.
        val priorMessages = (1..32).map { i -> "Prior completed astrology reading #$i with **bold** details." }
        priorMessages.forEach { ContentCleaner.cleanForDisplay(it) }
        val priorCacheKeys = ContentCleaner.displayCacheKeysForTest()
        assertEquals(32, priorCacheKeys.size)

        var nowMs = 0L
        val pendingTimers = mutableListOf<Pair<Long, CompletableDeferred<Unit>>>()
        val uiEmissions = AtomicInteger(0)
        val liveCleanCalls = AtomicInteger(0)
        var lastRenderedText = ""

        val coalescer = StreamTextCoalescer(
            scope = this,
            intervalMs = STREAM_THROTTLE_INTERVAL_MS,
            clockMs = { nowMs },
            delayFn = { waitMs ->
                val gate = CompletableDeferred<Unit>()
                pendingTimers.add((nowMs + waitMs) to gate)
                gate.await()
            },
            onEmit = { streamText ->
                uiEmissions.incrementAndGet()
                liveCleanCalls.incrementAndGet()
                lastRenderedText = formatLiveStreamText(streamText)
            }
        )

        val totalTokens = 1500
        val streamBuilder = StringBuilder(totalTokens * 8)
        for (i in 1..totalTokens) {
            streamBuilder.append("tok$i ")
            coalescer.offer(streamBuilder.toString())
            nowMs += 1L

            val due = pendingTimers.filter { it.first <= nowMs }
            if (due.isNotEmpty()) {
                pendingTimers.removeAll(due)
                due.forEach { it.second.complete(Unit) }
                kotlinx.coroutines.yield()
            }
        }
        // Terminal flush on "finish"
        coalescer.flush()
        // Clear on "done"
        coalescer.clear()

        val emissionReduction = 1.0 - (uiEmissions.get().toDouble() / totalTokens.toDouble())
        val cleaningReduction = 1.0 - (liveCleanCalls.get().toDouble() / totalTokens.toDouble())

        assertTrue(
            "Expected >90% UI emission reduction on 1,500-token stream, got ${emissionReduction * 100}% (${uiEmissions.get()} emissions)",
            emissionReduction > 0.90
        )
        assertTrue(
            "Expected >90% main-thread cleaning reduction on 1,500-token stream, got ${cleaningReduction * 100}% (${liveCleanCalls.get()} calls)",
            cleaningReduction > 0.90
        )
        assertEquals(streamBuilder.toString().trim(), lastRenderedText)

        // Streaming must not write intermediate prefixes into displayCache or evict prior messages.
        assertEquals(priorCacheKeys, ContentCleaner.displayCacheKeysForTest())

        // On completion, FinishedTurn calls cleanForDisplay once.
        val finalDisplay = ContentCleaner.cleanForDisplay(streamBuilder.toString())
        assertEquals(streamBuilder.toString().trim(), finalDisplay)
        assertTrue(ContentCleaner.displayCacheKeysForTest().contains(streamBuilder.toString()))
    }

    @Test
    fun flushesBufferedTextImmediatelyOnFinishAndErrorWithoutDelayedOverwrite() = runBlocking {
        val emissions = CopyOnWriteArrayList<String>()
        val coalescer = StreamTextCoalescer(
            scope = this,
            intervalMs = STREAM_THROTTLE_INTERVAL_MS,
            onEmit = { emissions.add(it) }
        )

        // First token emits immediately (leading edge).
        coalescer.offer("Hello")
        // Second and third tokens are buffered within the 64 ms window.
        coalescer.offer("Hello world")
        coalescer.offer("Hello world!")
        assertEquals(listOf("Hello"), emissions)

        // Simulate "finish" or "error" terminal flush.
        coalescer.flush()
        assertEquals(listOf("Hello", "Hello world!"), emissions)

        // Wait longer than throttle interval to ensure no delayed timer fires.
        delay(STREAM_THROTTLE_INTERVAL_MS * 2)
        assertEquals(listOf("Hello", "Hello world!"), emissions)
    }

    @Test
    fun clearsBufferedTextAndCancelsTimerOnStepDoneAndCancellation() = runBlocking {
        val emissions = CopyOnWriteArrayList<String>()
        val childScope = CoroutineScope(coroutineContext + SupervisorJob())
        val coalescer = StreamTextCoalescer(
            scope = childScope,
            intervalMs = STREAM_THROTTLE_INTERVAL_MS,
            onEmit = { emissions.add(it) }
        )

        // Step 1: emit leading token, buffer trailing token, then clear on "step" / "done".
        coalescer.offer("Step1-a")
        coalescer.offer("Step1-ab")
        assertEquals(listOf("Step1-a"), emissions)

        coalescer.clear()
        delay(STREAM_THROTTLE_INTERVAL_MS * 2)
        assertEquals(listOf("Step1-a"), emissions)

        // Step 2: after clear, first token emits immediately again, then cancel job mid-window.
        coalescer.offer("Step2-a")
        coalescer.offer("Step2-ab")
        assertEquals(listOf("Step1-a", "Step2-a"), emissions)

        childScope.cancel()
        coalescer.clear()
        delay(STREAM_THROTTLE_INTERVAL_MS * 2)
        assertEquals(listOf("Step1-a", "Step2-a"), emissions)
    }

    @Test
    fun cleanForStreamingAndFormatLiveStreamTextStripToolProtocolAndPreserveBody() {
        val raw = buildString {
            append("## Career Reading\n\n")
            append("Your **10th house** is strong during Jupiter Dasha.\n")
            append("data: [DONE]\n")
            append("<|tool_calls_section_begin|><|tool_call_begin|>functions.get_dasha_timeline:0<|tool_call_argument_begin|>{\"profile_id\":1}<|tool_call_end|><|tool_calls_section_end|>")
        }

        val cleaned = formatLiveStreamText(raw)

        assertTrue("Expected heading to remain visible during streaming", cleaned.contains("## Career Reading"))
        assertTrue("Expected bold body text to remain visible during streaming", cleaned.contains("**10th house**"))
        assertFalse("Expected tool protocol markers to be hidden", cleaned.contains("<|tool_calls_section_begin|>"))
        assertFalse("Expected leaked function call to be hidden", cleaned.contains("get_dasha_timeline"))
        assertFalse("Expected SSE [DONE] marker to be hidden", cleaned.contains("[DONE]"))
        assertTrue(
            "Expected formatLiveStreamText to never populate displayCache",
            ContentCleaner.displayCacheKeysForTest().isEmpty()
        )
    }
}
