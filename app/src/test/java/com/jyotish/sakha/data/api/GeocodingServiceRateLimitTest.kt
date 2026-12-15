package com.jyotish.sakha.data.api

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong

class GeocodingServiceRateLimitTest {

    @Test
    fun concurrentCallerDoesNotWaitForSlowIo() = runBlocking {
        val nowMs = AtomicLong(10_000L)
        val recordedWaits = CopyOnWriteArrayList<Long>()
        val slowStarted = CompletableDeferred<Unit>()
        val releaseSlowIo = CompletableDeferred<Unit>()

        val service = GeocodingService(
            clockMs = { nowMs.get() },
            rateLimitDelayMs = GeocodingService.RATE_LIMIT_DELAY_MS,
            delayFn = { waitMs ->
                recordedWaits.add(waitMs)
                // Advance virtual clock to the reserved slot without blocking the test
                nowMs.addAndGet(waitMs)
            }
        )

        val slowJob = async(Dispatchers.Default) {
            service.executeWithRateLimit {
                slowStarted.complete(Unit)
                releaseSlowIo.await()
                Result.success("slow")
            }
        }

        slowStarted.await()

        val fastResult = service.executeWithRateLimit {
            Result.success("fast")
        }

        assertEquals(Result.success("fast"), fastResult)
        assertTrue(
            "Fast caller should complete while slow I/O is still in flight",
            !slowJob.isCompleted
        )
        assertEquals(
            "Second caller should wait exactly RATE_LIMIT_DELAY_MS",
            listOf(GeocodingService.RATE_LIMIT_DELAY_MS),
            recordedWaits.toList()
        )

        releaseSlowIo.complete(Unit)
        assertEquals(Result.success("slow"), slowJob.await())
    }

    @Test
    fun multipleConcurrentCallersReserveDistinctSlotsWhileFirstIsBlockedOnIo() = runBlocking {
        val nowMs = AtomicLong(20_000L)
        val recordedWaits = CopyOnWriteArrayList<Long>()
        val firstStarted = CompletableDeferred<Unit>()
        val releaseFirstIo = CompletableDeferred<Unit>()

        val service = GeocodingService(
            clockMs = { nowMs.get() },
            rateLimitDelayMs = GeocodingService.RATE_LIMIT_DELAY_MS,
            delayFn = { waitMs ->
                recordedWaits.add(waitMs)
            }
        )

        val firstJob = async(Dispatchers.Default) {
            service.executeWithRateLimit {
                firstStarted.complete(Unit)
                releaseFirstIo.await()
                Result.success("first")
            }
        }
        firstStarted.await()

        val secondResult = service.executeWithRateLimit { Result.success("second") }
        val thirdResult = service.executeWithRateLimit { Result.success("third") }

        assertEquals(Result.success("second"), secondResult)
        assertEquals(Result.success("third"), thirdResult)
        assertTrue("First slow I/O should still be running", !firstJob.isCompleted)
        assertEquals(
            listOf(
                GeocodingService.RATE_LIMIT_DELAY_MS,
                2 * GeocodingService.RATE_LIMIT_DELAY_MS
            ),
            recordedWaits.toList()
        )

        releaseFirstIo.complete(Unit)
        assertEquals(Result.success("first"), firstJob.await())
    }

    @Test
    fun backToBackCallsSpaceRequestsByRateLimitDelay() = runBlocking {
        val nowMs = AtomicLong(5_000L)
        val startTimes = mutableListOf<Long>()
        val recordedWaits = mutableListOf<Long>()

        val service = GeocodingService(
            clockMs = { nowMs.get() },
            rateLimitDelayMs = GeocodingService.RATE_LIMIT_DELAY_MS,
            delayFn = { waitMs ->
                recordedWaits.add(waitMs)
                nowMs.addAndGet(waitMs)
            }
        )

        repeat(4) { index ->
            val result = service.executeWithRateLimit {
                startTimes.add(nowMs.get())
                Result.success(index)
            }
            assertEquals(Result.success(index), result)
        }

        assertEquals(
            listOf(
                5_000L,
                5_000L + GeocodingService.RATE_LIMIT_DELAY_MS,
                5_000L + 2 * GeocodingService.RATE_LIMIT_DELAY_MS,
                5_000L + 3 * GeocodingService.RATE_LIMIT_DELAY_MS
            ),
            startTimes
        )
        assertEquals(
            listOf(
                GeocodingService.RATE_LIMIT_DELAY_MS,
                GeocodingService.RATE_LIMIT_DELAY_MS,
                GeocodingService.RATE_LIMIT_DELAY_MS
            ),
            recordedWaits
        )

        // After an idle period larger than RATE_LIMIT_DELAY_MS, the next call proceeds immediately.
        nowMs.addAndGet(GeocodingService.RATE_LIMIT_DELAY_MS + 500L)
        val idleStartTime = nowMs.get()
        service.executeWithRateLimit {
            startTimes.add(nowMs.get())
            Result.success("after-idle")
        }
        assertEquals(idleStartTime, startTimes.last())
        assertEquals(3, recordedWaits.size)
    }

    @Test
    fun handlesNegativeMonotonicClockOrigin() = runBlocking {
        val nowMs = AtomicLong(-50_000L)
        val recordedWaits = mutableListOf<Long>()

        val service = GeocodingService(
            clockMs = { nowMs.get() },
            rateLimitDelayMs = GeocodingService.RATE_LIMIT_DELAY_MS,
            delayFn = { waitMs ->
                recordedWaits.add(waitMs)
                nowMs.addAndGet(waitMs)
            }
        )

        service.executeWithRateLimit { Result.success("first") }
        service.executeWithRateLimit { Result.success("second") }

        assertEquals(listOf(GeocodingService.RATE_LIMIT_DELAY_MS), recordedWaits)
    }

    @Test
    fun cancelledCallerDuringDelayDoesNotBlockSubsequentCallers() = runBlocking {
        val nowMs = AtomicLong(1_000L)
        val secondEnteredDelay = CompletableDeferred<Unit>()
        val secondCanResume = CompletableDeferred<Unit>()
        val recordedWaits = CopyOnWriteArrayList<Long>()

        val service = GeocodingService(
            clockMs = { nowMs.get() },
            rateLimitDelayMs = GeocodingService.RATE_LIMIT_DELAY_MS,
            delayFn = { waitMs ->
                recordedWaits.add(waitMs)
                if (waitMs == GeocodingService.RATE_LIMIT_DELAY_MS) {
                    secondEnteredDelay.complete(Unit)
                    secondCanResume.await()
                }
            }
        )

        // First call reserves [1000, 2100) and runs immediately.
        assertEquals(Result.success("first"), service.executeWithRateLimit { Result.success("first") })

        // Second call reserves [2100, 3200) and suspends in delay outside the mutex.
        val cancelledJob = launch(Dispatchers.Default) {
            service.executeWithRateLimit { Result.success("cancelled") }
        }
        secondEnteredDelay.await()
        cancelledJob.cancel(CancellationException("user typed another character"))
        cancelledJob.join()

        // Third call reserves [3200, 4300) without waiting for the cancelled caller.
        val thirdResult = service.executeWithRateLimit { Result.success("third") }
        assertEquals(Result.success("third"), thirdResult)
        assertEquals(
            listOf(
                GeocodingService.RATE_LIMIT_DELAY_MS,
                2 * GeocodingService.RATE_LIMIT_DELAY_MS
            ),
            recordedWaits.toList()
        )
    }

    @Test
    fun measureConcurrentLatencyBeforeAndAfterMutexRelease() = runBlocking {
        val slotDelayMs = 50L
        val slowIoMs = 350L

        // Legacy behavior: holds mutex across delay and slow I/O.
        val legacyMutex = Mutex()
        var legacyLastRequestTime = 0L
        val legacyStart = System.nanoTime()
        val legacySlowStarted = CompletableDeferred<Unit>()
        val legacySlow = async(Dispatchers.Default) {
            legacyMutex.withLock {
                val now = System.nanoTime() / 1_000_000L
                val elapsed = now - legacyLastRequestTime
                if (legacyLastRequestTime != 0L && elapsed < slotDelayMs) {
                    delay(slotDelayMs - elapsed)
                }
                legacySlowStarted.complete(Unit)
                delay(slowIoMs)
                legacyLastRequestTime = System.nanoTime() / 1_000_000L
                Result.success("slow")
            }
        }
        legacySlowStarted.await()
        val legacyFast = async(Dispatchers.Default) {
            legacyMutex.withLock {
                val now = System.nanoTime() / 1_000_000L
                val elapsed = now - legacyLastRequestTime
                if (legacyLastRequestTime != 0L && elapsed < slotDelayMs) {
                    delay(slotDelayMs - elapsed)
                }
                legacyLastRequestTime = System.nanoTime() / 1_000_000L
                Result.success("fast")
            }
        }
        assertEquals(Result.success("fast"), legacyFast.await())
        val legacyFastLatencyMs = (System.nanoTime() - legacyStart) / 1_000_000L
        legacySlow.await()

        // New behavior: reserves slot under mutex and releases before delay and slow I/O.
        val service = GeocodingService(
            clockMs = { System.nanoTime() / 1_000_000L },
            rateLimitDelayMs = slotDelayMs
        )
        val newStart = System.nanoTime()
        val newSlowStarted = CompletableDeferred<Unit>()
        val newSlow = async(Dispatchers.Default) {
            service.executeWithRateLimit {
                newSlowStarted.complete(Unit)
                delay(slowIoMs)
                Result.success("slow")
            }
        }
        newSlowStarted.await()
        val newFast = async(Dispatchers.Default) {
            service.executeWithRateLimit {
                Result.success("fast")
            }
        }
        assertEquals(Result.success("fast"), newFast.await())
        val newFastLatencyMs = (System.nanoTime() - newStart) / 1_000_000L
        newSlow.await()

        println(
            "Concurrent fast-request latency: before=${legacyFastLatencyMs}ms, after=${newFastLatencyMs}ms"
        )
        assertTrue(
            "Expected legacy concurrent latency (${legacyFastLatencyMs}ms) >= slow I/O (${slowIoMs}ms)",
            legacyFastLatencyMs >= slowIoMs
        )
        assertTrue(
            "Expected new concurrent latency (${newFastLatencyMs}ms) < slow I/O (${slowIoMs}ms)",
            newFastLatencyMs < slowIoMs
        )
        assertTrue(
            "Expected new concurrent latency (${newFastLatencyMs}ms) >= slot delay (${slotDelayMs}ms)",
            newFastLatencyMs >= slotDelayMs - 5L
        )
    }
}
