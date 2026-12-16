package com.jyotish.sakha.data.api

import com.jyotish.sakha.util.TimezoneSanitizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileInputStream
import java.util.concurrent.atomic.AtomicInteger

class GeocodingServiceTimezoneTest {

    private fun createEngine(): OfflineTimezoneEngine {
        val candidates = listOf(
            File("src/main/assets/${OfflineTimezoneEngine.ASSET_NAME}"),
            File("app/src/main/assets/${OfflineTimezoneEngine.ASSET_NAME}")
        )
        val assetFile = candidates.first { it.exists() }
        return OfflineTimezoneEngine(
            openStream = { FileInputStream(assetFile) },
            ioDispatcher = Dispatchers.IO
        )
    }

    @Test
    fun offlineCatalogPropagatesValidTimezoneIdToGeocodingResult() {
        assertTrue(OfflineLocationCatalog.LOCATIONS.isNotEmpty())
        for (loc in OfflineLocationCatalog.LOCATIONS) {
            val result = loc.toGeocodingResult()
            assertEquals(loc.timezoneId, result.timezoneId)
            assertNotNull(
                "Timezone ${loc.timezoneId} for ${loc.name} must be valid in TimezoneSanitizer",
                TimezoneSanitizer.resolveZoneIdOrNull(result.timezoneId)
            )
        }
    }

    @Test
    fun resolveTimezoneChecksCatalogThenBoundaryEngineWithZeroNetworkCalls() = runBlocking {
        val httpCalls = AtomicInteger(0)
        val service = GeocodingService(
            clockMs = { 0L },
            offlineTimezoneEngine = createEngine(),
            isOnlineFn = { true },
            httpFetchFn = { _, _ ->
                httpCalls.incrementAndGet()
                null
            }
        )

        // 1. Catalog hit (Kathmandu)
        val ktm = service.resolveTimezone(27.7172, 85.3240)
        assertTrue(ktm is GeocodingService.TimezoneResolutionResult.Resolved)
        assertEquals("Asia/Kathmandu", ktm.timezoneId)
        assertEquals(
            GeocodingService.TimezoneSource.OFFLINE_CATALOG,
            (ktm as GeocodingService.TimezoneResolutionResult.Resolved).source
        )

        // 2. Repeated call hits cache
        val ktmCached = service.resolveTimezone(27.7172, 85.3240)
        assertEquals(
            GeocodingService.TimezoneSource.CACHE,
            (ktmCached as GeocodingService.TimezoneResolutionResult.Resolved).source
        )

        // 3. Non-catalog rural town hits embedded boundary engine
        val rural = service.resolveTimezone(46.4083, -105.8406) // Miles City, Montana
        assertTrue(rural is GeocodingService.TimezoneResolutionResult.Resolved)
        assertEquals("America/Denver", rural.timezoneId)
        assertEquals(
            GeocodingService.TimezoneSource.OFFLINE_BOUNDARY_ENGINE,
            (rural as GeocodingService.TimezoneResolutionResult.Resolved).source
        )

        // Zero network requests occurred for either catalog or rural land coordinates
        assertEquals(0, httpCalls.get())
    }

    @Test
    fun resolveTimezoneNeverCachesFallbackFailuresAndFallsBackToHttpInWatersWhenOnline() = runBlocking {
        var online = false
        val httpCalls = AtomicInteger(0)
        val service = GeocodingService(
            clockMs = { 0L },
            offlineTimezoneEngine = createEngine(),
            isOnlineFn = { online },
            httpFetchFn = { _, _ ->
                httpCalls.incrementAndGet()
                """{"timeZone":"Etc/GMT+2"}"""
            }
        )

        // Mid-Atlantic international waters while offline -> Fallback, zero HTTP calls
        val offlineWater = service.resolveTimezone(0.0, -30.0)
        assertTrue(offlineWater is GeocodingService.TimezoneResolutionResult.Fallback)
        assertEquals(0, httpCalls.get())

        // Go back online and query the exact same coordinate: must NOT have cached the fallback!
        online = true
        val onlineWater = service.resolveTimezone(0.0, -30.0)
        assertTrue(onlineWater is GeocodingService.TimezoneResolutionResult.Resolved)
        assertEquals("Etc/GMT+2", onlineWater.timezoneId)
        assertEquals(
            GeocodingService.TimezoneSource.NETWORK_API,
            (onlineWater as GeocodingService.TimezoneResolutionResult.Resolved).source
        )
        assertEquals(1, httpCalls.get())
    }

    @Test
    fun searchLocationShortCircuitsNetworkWhenOffline() = runBlocking {
        val delayCalls = AtomicInteger(0)
        val service = GeocodingService(
            clockMs = { 0L },
            delayFn = { delayCalls.incrementAndGet() },
            offlineTimezoneEngine = createEngine(),
            isOnlineFn = { false }
        )

        val kathmanduSearch = service.searchLocation("Kathmandu")
        assertTrue(kathmanduSearch.isSuccess)
        val matches = kathmanduSearch.getOrThrow()
        assertTrue(matches.isNotEmpty())
        assertEquals("Asia/Kathmandu", matches.first().timezoneId)
        assertEquals("Offline search must not wait on rate limiter or retries", 0, delayCalls.get())

        val unknownSearch = service.searchLocation("ZzzNonExistentVillage123")
        assertTrue(unknownSearch.isFailure)
        assertTrue(unknownSearch.exceptionOrNull() is GeocodingService.GeocodingError.NetworkError)
        assertEquals(0, delayCalls.get())
    }
}
