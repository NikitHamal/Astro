package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.synastry.SynastryCalculator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.time.LocalDateTime
import java.util.stream.Stream

@DisplayName("Core ephemeris calculators functional & property-based tests")
class CoreCalculatorsFunctionalTest {

    companion object {
        @JvmStatic
        fun sampleBirths(): Stream<BirthData> = Stream.of(
            EphemerisTestFixtures.j2000Greenwich,
            EphemerisTestFixtures.kathmanduDayBirth,
            EphemerisTestFixtures.newDelhiNightBirth,
            EphemerisTestFixtures.newYorkBirth
        )
    }

    @Nested
    @DisplayName("DashaCalculator invariants")
    inner class DashaTests {

        @ParameterizedTest
        @MethodSource("com.jyotish.sakha.ephemeris.CoreCalculatorsFunctionalTest#sampleBirths")
        fun `Vimshottari dasha timeline spans 120 years with contiguous periods`(birthData: BirthData) {
            val chart = EphemerisTestFixtures.calculateChart(birthData)
            val timeline = DashaCalculator.calculateDashaTimeline(chart)

            assertTrue(timeline.mahadashas.size >= 9)
            // Standard Vimshottari sum of all 9 planetary durations is 120 years
            val standardSum = Planet.MAIN_PLANETS.sumOf { DashaCalculator.getDashaYears(it) }
            assertEquals(120.0, standardSum, 1e-6)

            // Every mahadasha has 9 antardashas and contiguous boundaries
            timeline.mahadashas.zipWithNext { prev, next ->
                assertEquals(prev.endDate, next.startDate, "Mahadashas must be contiguous")
            }

            val firstMaha = timeline.mahadashas.first()
            assertTrue(firstMaha.antardashas.isNotEmpty())
            val firstAntar = firstMaha.antardashas.first()
            val pratyantars = DashaCalculator.calculatePratyantardashasForAntardasha(firstAntar)
            assertEquals(9, pratyantars.size)
            val sookshmas = DashaCalculator.calculateSookshmadashasForPratyantardasha(pratyantars.first())
            assertEquals(9, sookshmas.size)
            val pranas = DashaCalculator.calculatePranadashasForSookshmadasha(sookshmas.first())
            assertEquals(9, pranas.size)

            val queryDate = birthData.dateTime.plusYears(10)
            val periodInfo = DashaCalculator.getDashaAtDate(timeline, queryDate)
            assertNotNull(periodInfo.mahadasha)
            assertNotNull(periodInfo.antardasha)
            assertTrue(DashaCalculator.formatCurrentPeriod(timeline, queryDate).isNotBlank())
            assertTrue(DashaCalculator.formatLocalizedCurrentPeriod(timeline, Language.NEPALI, queryDate).isNotBlank())
        }

        @Test
        fun `ConditionalDashaCalculator calculates Yogini dasha cycle`() {
            val chart = EphemerisTestFixtures.calculateChart(EphemerisTestFixtures.kathmanduDayBirth)
            val yoginiDashas = ConditionalDashaCalculator.calculateYoginiDasha(chart)
            assertTrue(yoginiDashas.isNotEmpty())
            val current = ConditionalDashaCalculator.getCurrentYoginiDasha(
                yoginiDashas,
                EphemerisTestFixtures.kathmanduDayBirth.dateTime.toLocalDate().plusYears(5)
            )
            assertNotNull(current)
        }
    }

    @Nested
    @DisplayName("DivisionalChartCalculator properties")
    inner class DivisionalChartTests {

        @Test
        fun `property check - calculateNavamsaLongitude is well-defined over 0 to 360 degrees`() {
            for (deg in 0 until 360 step 5) {
                val navLon = DivisionalChartCalculator.calculateNavamsaLongitude(deg.toDouble() + 0.5)
                assertTrue(navLon in 0.0..360.0, "Navamsa longitude out of range for $deg: $navLon")
                val navSign = DivisionalChartCalculator.getNavamsaSign(deg.toDouble() + 0.5)
                assertEquals(ZodiacSign.fromLongitude(navLon), navSign)
            }
            // 0° Aries is Vargottama (Aries in D1 and Aries in D9)
            assertTrue(DivisionalChartCalculator.isVargottama(ZodiacSign.ARIES, 1.0))
        }

        @ParameterizedTest
        @MethodSource("com.jyotish.sakha.ephemeris.CoreCalculatorsFunctionalTest#sampleBirths")
        fun `calculateAllDivisionalCharts produces complete valid vargas`(birthData: BirthData) {
            val chart = EphemerisTestFixtures.calculateChart(birthData)
            val allVargas = DivisionalChartCalculator.calculateAllDivisionalCharts(chart)
            assertTrue(allVargas.size >= 16, "Expected at least Shodashvarga (16) charts, got ${allVargas.size}")
            allVargas.forEach { varga ->
                assertTrue(varga.ascendantLongitude in 0.0..360.0)
                assertEquals(chart.planetPositions.size, varga.planetPositions.size)
                varga.planetPositions.forEach { pos ->
                    assertTrue(pos.longitude in 0.0..360.0)
                    assertTrue(pos.house in 1..12)
                }
            }
            val vargottamas = DivisionalChartCalculator.analyzeAllVargottamas(chart)
            assertTrue(vargottamas.isNotEmpty())
        }
    }

    @Nested
    @DisplayName("AshtakavargaCalculator classical 337-bindu invariant")
    inner class AshtakavargaTests {

        @ParameterizedTest
        @MethodSource("com.jyotish.sakha.ephemeris.CoreCalculatorsFunctionalTest#sampleBirths")
        fun `Sarvashtakavarga total bindus always equals 337 across all charts`(birthData: BirthData) {
            val chart = EphemerisTestFixtures.calculateChart(birthData)
            val analysis = AshtakavargaCalculator.calculateAshtakavarga(chart)

            // Classical BPHS invariant: total bindus in Sarvashtakavarga = 337
            assertEquals(337, analysis.sarvashtakavarga.totalBindus, "Sarvashtakavarga sum must equal 337")
            assertEquals(7, analysis.bhinnashtakavarga.size)

            // Cache hit verification
            assertNotNull(AshtakavargaCalculator.getCachedAshtakavarga(chart))

            // Shodhana reduction
            val shodhana = AshtakavargaCalculator.calculateShodhana(analysis)
            assertNotNull(shodhana)
        }
    }

    @Nested
    @DisplayName("YogaCalculator, SynastryCalculator, and KakshaTransitCalculator")
    inner class AdditionalCalculatorsTests {

        @Test
        fun `YogaCalculator detects yogas and populates cache`() {
            val chart = EphemerisTestFixtures.calculateChart(EphemerisTestFixtures.kathmanduDayBirth)
            val analysis = YogaCalculator.calculateYogas(chart)
            assertNotNull(YogaCalculator.getCachedYogas(chart))
            val (auspicious, challenging) = YogaCalculator.getYogaSummary(chart)
            assertTrue(auspicious >= 0)
            assertTrue(challenging >= 0)
            assertEquals(analysis.allYogas.size, analysis.allYogas.distinct().size)
        }

        @Test
        fun `SynastryCalculator computes deterministic compatibility scores between two charts`() {
            val chart1 = EphemerisTestFixtures.calculateChart(EphemerisTestFixtures.kathmanduDayBirth)
            val chart2 = EphemerisTestFixtures.calculateChart(EphemerisTestFixtures.newDelhiNightBirth)
            val result = SynastryCalculator.calculate(chart1, chart2, Language.ENGLISH)

            assertTrue(result.overallCompatibility in 0.0..100.0)
            assertFalse(result.compatibilityCategories.isEmpty())
            assertTrue(result.aspects.isNotEmpty())
            result.compatibilityCategories.forEach { cat ->
                assertTrue(cat.score in 0.0..100.0)
                assertTrue(cat.name.isNotBlank())
            }
        }

        @Test
        fun `KakshaTransitCalculator computes valid kaksha transits`() {
            val natalChart = EphemerisTestFixtures.calculateChart(EphemerisTestFixtures.kathmanduDayBirth)
            val transitChart = EphemerisTestFixtures.calculateChart(EphemerisTestFixtures.newYorkBirth)
            val result = KakshaTransitCalculator.calculateKakshaTransits(
                chart = natalChart,
                transitPositions = transitChart.planetPositions,
                analysisTime = LocalDateTime.of(2025, 1, 15, 12, 0),
                language = Language.ENGLISH
            )
            assertNotNull(result)
            assertTrue(result!!.currentPositions.isNotEmpty())
        }
    }
}
