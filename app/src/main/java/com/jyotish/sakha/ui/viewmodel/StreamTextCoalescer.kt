package com.jyotish.sakha.ui.viewmodel

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Fixed throttle interval for coalescing live stream text updates in [ChatViewModel].
 * Kept in the 50–80 ms window so streaming feels responsive while avoiding per-token
 * Compose recompositions.
 */
internal const val STREAM_THROTTLE_INTERVAL_MS = 64L

/**
 * Coalesces rapid streaming text updates so [onEmit] runs at most once per [intervalMs]
 * window (leading-edge for immediate first-token feedback, trailing-edge for subsequent
 * tokens) and flushes or clears deterministically on terminal events or cancellation.
 */
internal class StreamTextCoalescer(
    private val scope: CoroutineScope,
    private val intervalMs: Long = STREAM_THROTTLE_INTERVAL_MS,
    private val clockMs: () -> Long = { System.nanoTime() / 1_000_000L },
    private val delayFn: suspend (Long) -> Unit = { delay(it) },
    private val onEmit: (String) -> Unit
) {
    private val lock = Any()
    private var generation: Long = 0L
    private var lastEmitTimeMs: Long = Long.MIN_VALUE
    private var lastEmittedText: String? = null
    private var pendingText: String? = null
    private var flushJob: Job? = null

    fun offer(text: String) {
        var immediateText: String? = null
        synchronized(lock) {
            if (pendingText == null && text == lastEmittedText) return
            val now = clockMs()
            val elapsed = if (lastEmitTimeMs == Long.MIN_VALUE) intervalMs else now - lastEmitTimeMs
            if (elapsed >= intervalMs && flushJob?.isActive != true) {
                lastEmitTimeMs = now
                lastEmittedText = text
                pendingText = null
                immediateText = text
            } else {
                pendingText = text
                if (flushJob?.isActive != true) {
                    val delayMs = (intervalMs - elapsed).coerceAtLeast(1L)
                    val expectedGen = generation
                    flushJob = scope.launch {
                        delayFn(delayMs)
                        flushFromTimer(expectedGen)
                    }
                }
            }
        }
        immediateText?.let(onEmit)
    }

    /**
     * Cancels any scheduled timer and immediately emits any buffered text.
     */
    fun flush() {
        val textToEmit: String?
        val jobToCancel: Job?
        synchronized(lock) {
            generation++
            jobToCancel = flushJob
            flushJob = null
            textToEmit = pendingText
            pendingText = null
            if (textToEmit != null) {
                lastEmitTimeMs = clockMs()
                lastEmittedText = textToEmit
            }
        }
        jobToCancel?.cancel()
        textToEmit?.let(onEmit)
    }

    /**
     * Cancels any scheduled timer and discards buffered state so no delayed callback
     * can overwrite a reset, completed, or cancelled stream.
     */
    fun clear() {
        val jobToCancel: Job?
        synchronized(lock) {
            generation++
            jobToCancel = flushJob
            flushJob = null
            pendingText = null
            lastEmitTimeMs = Long.MIN_VALUE
            lastEmittedText = null
        }
        jobToCancel?.cancel()
    }

    private fun flushFromTimer(expectedGen: Long) {
        val textToEmit: String?
        synchronized(lock) {
            if (generation != expectedGen || flushJob == null) return
            flushJob = null
            textToEmit = pendingText
            pendingText = null
            if (textToEmit != null) {
                lastEmitTimeMs = clockMs()
                lastEmittedText = textToEmit
            }
        }
        textToEmit?.let(onEmit)
    }
}
