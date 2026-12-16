package com.jyotish.sakha.data.api

import com.jyotish.sakha.util.TimezoneSanitizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File
import java.io.FileInputStream

class OfflineTimezoneEngineTest {

    companion object {
        private lateinit var engine: OfflineTimezoneEngine

        @JvmStatic
        @BeforeClass
        fun setUpClass() {
            val assetFile = locateBoundaryAsset()
            assertTrue(
                "Expected tz_boundaries.bin.gz to exist at ${assetFile.absolutePath}",
                assetFile.exists()
            )
            // Guardrail: compressed polygon data must stay under 10 MB
            val sizeMb = assetFile.length().toDouble() / (1024.0 * 1024.0)
            assertTrue(
                "Compressed boundary dataset (${"%.2f".format(sizeMb)} MB) must be under 10 MB",
                sizeMb < 10.0
            )
            engine = OfflineTimezoneEngine(
                openStream = { FileInputStream(assetFile) },
                ioDispatcher = Dispatchers.IO
            )
        }

        private fun locateBoundaryAsset(): File {
            val candidates = listOf(
                File("src/main/assets/${OfflineTimezoneEngine.ASSET_NAME}"),
                File("app/src/main/assets/${OfflineTimezoneEngine.ASSET_NAME}")
            )
            return candidates.firstOrNull { it.exists() } ?: candidates.first()
        }
    }

    @Test
    fun resolvesMajorGlobalCitiesOffline() = runBlocking {
        val cases = listOf(
            Triple(27.7172, 85.3240, "Asia/Kathmandu"),      // Kathmandu
            Triple(51.5074, -0.1278, "Europe/London"),       // London
            Triple(40.7128, -74.0060, "America/New_York"),   // New York
            Triple(-33.8688, 151.2093, "Australia/Sydney"),  // Sydney
            Triple(35.6762, 139.6503, "Asia/Tokyo"),         // Tokyo
            Triple(28.6139, 77.2090, "Asia/Kolkata"),        // New Delhi
            Triple(-23.5505, -46.6333, "America/Sao_Paulo"), // Sao Paulo
            Triple(-26.2041, 28.0473, "Africa/Johannesburg"),// Johannesburg
            Triple(64.1466, -21.9426, "Atlantic/Reykjavik"), // Reykjavik
            Triple(-36.8485, 174.7633, "Pacific/Auckland")   // Auckland
        )

        for ((lat, lon, expected) in cases) {
            assertEquals(
                "Unexpected timezone for ($lat, $lon)",
                expected,
                engine.resolve(lat, lon)
            )
        }
    }

    @Test
    fun resolvesNonCatalogRuralTownsAcrossHemispheres() = runBlocking {
        val ruralCases = listOf(
            Triple(27.6869, 86.7314, "Asia/Kathmandu"),               // Lukla, rural Nepal
            Triple(46.4083, -105.8406, "America/Denver"),             // Miles City, rural Montana
            Triple(-23.6980, 133.8807, "Australia/Darwin"),           // Alice Springs, Outback
            Triple(-50.3379, -72.2648, "America/Argentina/Rio_Gallegos"), // El Calafate, Patagonia
            Triple(62.0355, 129.6755, "Asia/Yakutsk"),                // Yakutsk, Siberia
            Triple(57.4778, -4.2247, "Europe/London"),                // Inverness, rural Scotland
            Triple(34.1526, 77.5771, "Asia/Kolkata"),                 // Leh, Ladakh
            Triple(21.3069, -157.8583, "Pacific/Honolulu")            // Honolulu, Hawaii
        )

        for ((lat, lon, expected) in ruralCases) {
            assertEquals(
                "Unexpected timezone for rural coordinate ($lat, $lon)",
                expected,
                engine.resolve(lat, lon)
            )
        }
    }

    @Test
    fun handlesPolygonHolesAndEnclaves() = runBlocking {
        // Arizona (no DST) vs Navajo Nation enclave inside Arizona (Mountain DST)
        assertEquals("America/Phoenix", engine.resolve(33.4484, -112.0740))
        assertEquals("America/Denver", engine.resolve(36.1500, -109.5500))

        // Lesotho enclave inside South Africa
        assertEquals("Africa/Maseru", engine.resolve(-29.3167, 27.4833))
        assertEquals("Africa/Johannesburg", engine.resolve(-29.1211, 26.2140))
    }

    @Test
    fun returnsNullForInternationalWatersAndInvalidCoordinates() = runBlocking {
        assertNull("Mid-Atlantic should be unmapped", engine.resolve(0.0, -30.0))
        assertNull("Mid-Pacific should be unmapped", engine.resolve(0.0, -140.0))
        assertNull("Mid-Indian Ocean should be unmapped", engine.resolve(-40.0, 80.0))

        assertNull(engine.resolve(Double.NaN, 85.3240))
        assertNull(engine.resolve(27.7172, Double.POSITIVE_INFINITY))
        assertNull(engine.resolve(91.0, 0.0))
        assertNull(engine.resolve(-91.0, 0.0))
        assertNull(engine.resolve(0.0, 181.0))
        assertNull(engine.resolve(0.0, -181.0))
    }

    @Test
    fun resolvesUnder50MsAfterInitialization() = runBlocking {
        // Warm up lazy initialization
        assertNotNull(engine.resolve(27.7172, 85.3240))

        val coords = listOf(
            27.7172 to 85.3240,
            51.5074 to -0.1278,
            40.7128 to -74.0060,
            -33.8688 to 151.2093,
            46.4083 to -105.8406,
            -23.6980 to 133.8807,
            36.1500 to -109.5500
        )

        for ((lat, lon) in coords) {
            val startNs = System.nanoTime()
            val tz = engine.resolve(lat, lon)
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
            assertNotNull("Expected timezone for ($lat, $lon)", tz)
            assertTrue(
                "Lookup for ($lat, $lon) took ${"%.2f".format(elapsedMs)} ms (budget < 50 ms)",
                elapsedMs < 50.0
            )
        }
    }

    @Test
    fun allBundledZonesAreCompatibleWithTimezoneSanitizer() = runBlocking {
        val allZones = engine.loadedTimezoneIds()
        assertTrue("Expected >350 IANA timezones in dataset", allZones.size > 350)

        val unsupported = mutableListOf<String>()
        for (rawZone in allZones) {
            val sanitized = OfflineTimezoneEngine.sanitizeForDeviceTzdata(rawZone)
            if (sanitized == null || TimezoneSanitizer.resolveZoneIdOrNull(sanitized) == null) {
                unsupported.add(rawZone)
            }
        }
        assertTrue(
            "Found timezones incompatible with TimezoneSanitizer: $unsupported",
            unsupported.isEmpty()
        )
    }
}
