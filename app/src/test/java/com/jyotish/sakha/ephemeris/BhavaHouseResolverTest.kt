package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.ephemeris.prashna.PrashnaHelpers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BhavaHouseResolverTest {

    @Test
    fun planetFiveDegreesBehindLagnaLandsInHouse1ForPorphyriusAndEqualAndHouse12ForPlacidus() {
        // Ascendant at 10.0 deg Aries; uniform 30-degree cusps for Equal, uneven for Sripati/Porphyrius
        val equalCusps = DoubleArray(12) { (10.0 + it * 30.0) % 360.0 }
        val sripatiCusps = doubleArrayOf(
            10.0, 36.0, 66.0, 100.0, 126.0, 156.0,
            190.0, 216.0, 246.0, 280.0, 306.0, 336.0
        )
        val planet5BehindLagna = 5.0 // 5 degrees behind Ascendant (10.0)

        assertEquals(
            1,
            BhavaHouseResolver.determineHouse(planet5BehindLagna, sripatiCusps, HouseSystem.PORPHYRIUS, 10.0)
        )
        assertEquals(
            1,
            BhavaHouseResolver.determineHouse(planet5BehindLagna, equalCusps, HouseSystem.EQUAL, 10.0)
        )
        assertEquals(
            12,
            BhavaHouseResolver.determineHouse(planet5BehindLagna, equalCusps, HouseSystem.PLACIDUS, 10.0)
        )
        assertEquals(
            12,
            BhavaHouseResolver.determineHouse(planet5BehindLagna, sripatiCusps, HouseSystem.KOCH, 10.0)
        )
    }

    @Test
    fun planetFiveDegreesBehindZeroDegreeLagnaWrapsAcross360Correctly() {
        val cusps = DoubleArray(12) { (it * 30.0) % 360.0 }
        val planetLon = 355.0 // 5 degrees behind 0 deg Lagna

        assertEquals(1, BhavaHouseResolver.determineHouse(planetLon, cusps, HouseSystem.PORPHYRIUS, 0.0))
        assertEquals(1, BhavaHouseResolver.determineHouse(planetLon, cusps, HouseSystem.EQUAL, 0.0))
        assertEquals(12, BhavaHouseResolver.determineHouse(planetLon, cusps, HouseSystem.PLACIDUS, 0.0))
        assertEquals(12, BhavaHouseResolver.determineHouse(planetLon, cusps, HouseSystem.WHOLE_SIGN, 0.0))
    }

    @Test
    fun prashnaHelpersDelegatesToBhavaHouseResolver() {
        val cusps = List(12) { (it * 30.0) % 360.0 }
        assertEquals(1, PrashnaHelpers.determineHouse(355.0, cusps, HouseSystem.PORPHYRIUS, 0.0))
        assertEquals(1, PrashnaHelpers.determineHouse(355.0, cusps, HouseSystem.EQUAL, 0.0))
        assertEquals(12, PrashnaHelpers.determineHouse(355.0, cusps, HouseSystem.PLACIDUS, 0.0))
    }

    @Test
    fun isNearHouseBoundaryUsesBhavaSandhiForMidpointSystemsAndCuspForStartSystems() {
        val equalCusps = DoubleArray(12) { (it * 30.0) % 360.0 }
        // Midpoint systems: Bhava Sandhi for House 1 is at 345.0 deg, House 1 madhya is at 0.0 deg
        assertTrue(BhavaHouseResolver.isNearHouseBoundary(345.005, equalCusps, HouseSystem.PORPHYRIUS))
        assertTrue(BhavaHouseResolver.isNearHouseBoundary(345.005, equalCusps, HouseSystem.EQUAL))
        assertFalse(BhavaHouseResolver.isNearHouseBoundary(0.0, equalCusps, HouseSystem.PORPHYRIUS))
        assertFalse(BhavaHouseResolver.isNearHouseBoundary(0.0, equalCusps, HouseSystem.EQUAL))

        // Start-cusp systems: boundary is at 0.0 deg, not 345.0 deg
        assertTrue(BhavaHouseResolver.isNearHouseBoundary(0.005, equalCusps, HouseSystem.PLACIDUS))
        assertFalse(BhavaHouseResolver.isNearHouseBoundary(345.0, equalCusps, HouseSystem.PLACIDUS))

        // Whole Sign never flags cusp proximity
        assertFalse(BhavaHouseResolver.isNearHouseBoundary(0.0, equalCusps, HouseSystem.WHOLE_SIGN))
    }
}
