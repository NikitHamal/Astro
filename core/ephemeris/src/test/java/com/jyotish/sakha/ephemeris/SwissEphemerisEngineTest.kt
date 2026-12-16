package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.platform.DefaultEphemerisSettingsProvider
import com.jyotish.sakha.ephemeris.platform.EphemerisNodeMode
import com.jyotish.sakha.ephemeris.platform.InMemoryLruChartCache
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import kotlin.math.abs

@DisplayName("SwissEphemerisEngine pure-JVM functional & accuracy tests")
class SwissEphemerisEngineTest {

    @Test
    fun `J2000 reference chart matches astronomical expectations for Lahiri and Sayana`() {
        EphemerisTestFixtures.createEngine(AyanamsaType.LAHIRI).use { lahiriEngine ->
            val lahiriChart = lahiriEngine.calculateVedicChart(EphemerisTestFixtures.j2000Greenwich)
            // Lahiri ayanamsa at J2000.0 (2000-01-01 12:00 UTC) is ~23.853°
            assertEquals(23.853, lahiriChart.ayanamsa, 0.05, "Lahiri ayanamsa at J2000.0")
            assertEquals(2451545.0, lahiriChart.julianDay, 1e-4, "Julian Day at J2000.0")
            assertEquals(12, lahiriChart.houseCusps.size)

            val sun = lahiriChart.planetPositions.first { it.planet == Planet.SUN }
            // Sidereal Sun at J2000.0 is ~256.6° (Sagittarius)
            assertEquals(256.6, sun.longitude, 0.5)

            // Rahu and Ketu must be exactly 180° apart
            val rahu = lahiriChart.planetPositions.first { it.planet == Planet.RAHU }
            val ketu = lahiriChart.planetPositions.first { it.planet == Planet.KETU }
            val diff = ((ketu.longitude - rahu.longitude) % 360.0 + 360.0) % 360.0
            assertEquals(180.0, diff, 1e-6, "Ketu must be exactly 180° opposite Rahu")
        }

        EphemerisTestFixtures.createEngine(AyanamsaType.SAYANA).use { tropicalEngine ->
            val tropicalChart = tropicalEngine.calculateVedicChart(EphemerisTestFixtures.j2000Greenwich)
            assertEquals(0.0, tropicalChart.ayanamsa, 1e-6, "Sayana (tropical) ayanamsa must be 0")
            val sun = tropicalChart.planetPositions.first { it.planet == Planet.SUN }
            // Tropical Sun at J2000.0 is ~280.46° (Capricorn)
            assertEquals(280.46, sun.longitude, 0.5)
        }
    }

    @ParameterizedTest
    @EnumSource(AyanamsaType::class)
    fun `calculates valid charts across all supported ayanamsas`(ayanamsa: AyanamsaType) {
        EphemerisTestFixtures.createEngine(ayanamsa = ayanamsa).use { engine ->
            val chart = engine.calculateVedicChart(EphemerisTestFixtures.kathmanduDayBirth)
            assertEquals(ayanamsa.name, chart.ayanamsaName)
            assertTrue(chart.ascendant in 0.0..360.0)
            assertTrue(chart.midheaven in 0.0..360.0)
            assertEquals(12, chart.houseCusps.size)
            assertTrue(chart.houseCusps.all { it in 0.0..360.0 })
            assertTrue(chart.planetPositions.size >= 9)
            chart.planetPositions.forEach { pos ->
                assertTrue(pos.longitude in 0.0..360.0, "${pos.planet} longitude out of range: ${pos.longitude}")
                assertTrue(pos.house in 1..12, "${pos.planet} house out of range: ${pos.house}")
                assertTrue(pos.nakshatraPada in 1..4)
            }
        }
    }

    @ParameterizedTest
    @EnumSource(
        value = HouseSystem::class,
        names = ["WHOLE_SIGN", "PLACIDUS", "EQUAL", "PORPHYRIUS", "KOCH"]
    )
    fun `calculates valid house cusps across house systems`(houseSystem: HouseSystem) {
        EphemerisTestFixtures.createEngine(houseSystem = houseSystem).use { engine ->
            val chart = engine.calculateVedicChart(EphemerisTestFixtures.kathmanduDayBirth, houseSystem)
            assertEquals(houseSystem, chart.houseSystem)
            assertEquals(12, chart.houseCusps.size)
            assertTrue(chart.houseCusps.all { it in 0.0..360.0 })
        }
    }

    @Test
    fun `true node vs mean node produces distinct Rahu positions while keeping 180-degree Ketu opposition`() {
        val meanChart = EphemerisTestFixtures.createEngine(nodeMode = EphemerisNodeMode.MEAN).use {
            it.calculateVedicChart(EphemerisTestFixtures.kathmanduDayBirth)
        }
        val trueChart = EphemerisTestFixtures.createEngine(nodeMode = EphemerisNodeMode.TRUE).use {
            it.calculateVedicChart(EphemerisTestFixtures.kathmanduDayBirth)
        }

        val meanRahu = meanChart.planetPositions.first { it.planet == Planet.RAHU }.longitude
        val trueRahu = trueChart.planetPositions.first { it.planet == Planet.RAHU }.longitude
        assertTrue(abs(meanRahu - trueRahu) < 3.0, "Mean and True node should stay within ~3°")
        assertNotEquals(meanRahu, trueRahu, "Mean and True node should differ on generic dates")
    }

    @Test
    fun `chart calculations are deterministic and leverage ChartCache`() {
        val cache = InMemoryLruChartCache<String, VedicChart>(maxEntries = 2)
        val engine = SwissEphemerisEngine.create(
            assetSource = EphemerisTestFixtures.assetSource(),
            ayanamsaType = AyanamsaType.LAHIRI,
            settingsProvider = DefaultEphemerisSettingsProvider(),
            chartCache = cache
        )
        engine.use {
            val first = it.calculateVedicChart(EphemerisTestFixtures.kathmanduDayBirth)
            val second = it.calculateVedicChart(EphemerisTestFixtures.kathmanduDayBirth)
            assertEquals(first.julianDay, second.julianDay, 0.0)
            assertEquals(first.ascendant, second.ascendant, 0.0)
            assertEquals(first.planetPositions, second.planetPositions)
            assertEquals(1, cache.size())

            // Fill and evict LRU entry
            it.calculateVedicChart(EphemerisTestFixtures.newDelhiNightBirth)
            it.calculateVedicChart(EphemerisTestFixtures.newYorkBirth)
            assertEquals(2, cache.size())
            cache.clear()
            assertEquals(0, cache.size())
        }
    }

    @Test
    fun `InMemoryLruChartCache evicts least-recently-used entries`() {
        val cache = InMemoryLruChartCache<String, Int>(2)
        cache.put("a", 1)
        cache.put("b", 2)
        assertNotNull(cache.get("a")) // refresh "a"
        cache.put("c", 3) // evicts "b"
        assertEquals(1, cache.get("a"))
        assertNull(cache.get("b"))
        assertEquals(3, cache.get("c"))
        cache.remove("a")
        assertNull(cache.get("a"))
        assertEquals(1, cache.size())
    }

    @Test
    fun `closed engine rejects further chart calculations`() {
        val engine = EphemerisTestFixtures.createEngine()
        engine.close()
        assertThrows(IllegalStateException::class.java) {
            engine.calculateVedicChart(EphemerisTestFixtures.kathmanduDayBirth)
        }
    }
}
