package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.ephemeris.inference.CanonicalInferenceEngine
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaCalculator
import com.jyotish.sakha.ephemeris.nativeanalysis.NativeAnalysisCalculator
import com.jyotish.sakha.ephemeris.prashna.PrashnaCalculator
import com.jyotish.sakha.ephemeris.prashna.PrashnaCategory
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaCalculator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Verifies that all 11 previously Android Context-coupled calculators execute
 * directly on a pure JVM without Robolectric or an Android emulator.
 */
@DisplayName("Pure-JVM verification of all 11 decoupled calculators")
class DecoupledCalculatorsJvmTest {

    @ParameterizedTest
    @CsvSource(
        "2025, 1, 15, 12, 0, 27.7172, 85.3240, Asia/Kathmandu",
        "2025, 6, 21, 9, 30, 28.6139, 77.2090, Asia/Kolkata",
        "2024, 12, 21, 14, 0, 40.7128, -74.0060, America/New_York"
    )
    fun `PanchangaCalculator computes valid tithi, nakshatra, yoga, karana, and sunrise-sunset`(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        lat: Double,
        lon: Double,
        tz: String
    ) {
        val assetSource = EphemerisTestFixtures.assetSource()
        PanchangaCalculator(assetSource).use { calc ->
            val dateTime = LocalDateTime.of(year, month, day, hour, minute)
            val data = calc.calculatePanchanga(dateTime, lat, lon, tz)

            assertTrue(data.tithi.number in 1..30)
            assertTrue(data.nakshatra.number in 1..27)
            assertTrue(data.yoga.number in 1..27)
            assertTrue(data.sunrise.isNotBlank())
            assertTrue(data.sunset.isNotBlank())
            assertTrue(data.sunriseTime.isBefore(data.sunsetTime), "Sunrise (${data.sunriseTime}) must precede sunset (${data.sunsetTime})")
        }
    }

    @Test
    fun `ShadbalaCalculator and KalaBalaCalculator compute planetary strengths on pure JVM`() {
        val assetSource = EphemerisTestFixtures.assetSource()
        val dayChart = EphemerisTestFixtures.calculateChart(EphemerisTestFixtures.kathmanduDayBirth)
        val nightChart = EphemerisTestFixtures.calculateChart(EphemerisTestFixtures.newDelhiNightBirth)

        val shadbala = ShadbalaCalculator.calculateShadbala(assetSource, dayChart)
        assertEquals(7, shadbala.planetaryStrengths.size)
        assertNotNull(ShadbalaCalculator.getCachedShadbala(dayChart))
        shadbala.planetaryStrengths.values.forEach { strength ->
            assertTrue(strength.totalRupas > 0.0, "${strength.planet} rupas should be positive")
        }
        assertEquals(7, shadbala.getPlanetsByStrength().size)
        assertTrue(shadbala.getSummaryInterpretation(Language.ENGLISH).isNotBlank())

        val dayKalaBala = KalaBalaCalculator.analyzeKalaBala(assetSource, dayChart)
        val nightKalaBala = KalaBalaCalculator.analyzeKalaBala(assetSource, nightChart)
        assertEquals(7, dayKalaBala.planetaryKalaBala.size)
        assertEquals(7, nightKalaBala.planetaryKalaBala.size)
    }

    @Test
    fun `RetrogradeCombustionCalculator and RetrogradeEphemerisCalculator run on pure JVM`() {
        val assetSource = EphemerisTestFixtures.assetSource()
        val chart = EphemerisTestFixtures.calculateChart(EphemerisTestFixtures.kathmanduDayBirth)

        val conditions = RetrogradeCombustionCalculator.analyzePlanetaryConditions(chart)
        assertTrue(conditions.planetConditions.isNotEmpty())

        RetrogradeEphemerisCalculator(assetSource).use { calc ->
            val startDate = LocalDate.of(2025, 1, 1)
            val nextMercuryRetro = calc.findNextRetrogradePeriod(Planet.MERCURY, startDate)
            assertNotNull(nextMercuryRetro, "Mercury should have a retrograde period in 2025")
            assertTrue(nextMercuryRetro!!.endDate.isAfter(nextMercuryRetro.startDate))

            val nextMercuryCombust = calc.findNextCombustionPeriod(Planet.MERCURY, startDate)
            assertNotNull(nextMercuryCombust, "Mercury should have a combustion period in 2025")
        }
    }

    @Test
    fun `MuhurtaCalculator computes muhurta, choghadiya, and horas on pure JVM`() {
        val assetSource = EphemerisTestFixtures.assetSource()
        val calc = MuhurtaCalculator(assetSource)
        try {
            val dt = LocalDateTime.of(2025, 4, 15, 10, 0)
            val muhurta = calc.calculateMuhurta(dt, 27.7172, 85.3240, "Asia/Kathmandu")
            assertNotNull(muhurta)
            assertTrue(muhurta.overallScore in 0..100)

            val (dayChoghadiya, nightChoghadiya) = calc.getDailyChoghadiya(
                dt.toLocalDate(), 27.7172, 85.3240, "Asia/Kathmandu"
            )
            assertEquals(8, dayChoghadiya.size)
            assertEquals(8, nightChoghadiya.size)

            val horas = calc.getDailyHoras(dt.toLocalDate(), 27.7172, 85.3240, "Asia/Kathmandu")
            assertEquals(24, horas.size)
        } finally {
            calc.close()
        }
    }

    @Test
    fun `PrashnaCalculator analyzes horary questions on pure JVM`() {
        val assetSource = EphemerisTestFixtures.assetSource()
        val calc = PrashnaCalculator(assetSource)
        try {
            assertTrue(calc.getQuestionCategories().isNotEmpty())
            assertNotNull(calc.getHouseSignification(1))

            val result = calc.analyzePrashna(
                question = "Will the project succeed?",
                category = PrashnaCategory.CAREER,
                questionTime = LocalDateTime.of(2025, 5, 1, 11, 30),
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "Asia/Kathmandu",
                language = Language.ENGLISH
            )
            assertNotNull(result.chart)
            assertTrue(result.detailedInterpretation.isNotBlank())
        } finally {
            calc.close()
        }
    }

    @Test
    fun `VarshaphalaCalculator computes annual solar return chart on pure JVM`() {
        val assetSource = EphemerisTestFixtures.assetSource()
        val natalChart = EphemerisTestFixtures.calculateChart(EphemerisTestFixtures.kathmanduDayBirth)
        val calc = VarshaphalaCalculator(assetSource)
        try {
            val result = calc.calculateVarshaphala(natalChart, 2025, Language.ENGLISH)
            assertEquals(2025, result.year)
            assertNotNull(result.solarReturnChart)
            assertTrue(result.solarReturnChart.planetPositions.size >= 9)
        } finally {
            calc.close()
        }
    }

    @Test
    fun `CanonicalInferenceEngine and NativeAnalysisCalculator execute on pure JVM`() {
        val assetSource = EphemerisTestFixtures.assetSource()
        val chart = EphemerisTestFixtures.calculateChart(EphemerisTestFixtures.kathmanduDayBirth)

        val inferenceReport = CanonicalInferenceEngine.analyze(assetSource, chart, Language.ENGLISH)
        assertNotNull(inferenceReport)
        assertFalse(inferenceReport.evidenceGraph.nodes.isEmpty())

        val nativeAnalysis = NativeAnalysisCalculator.analyzeNative(chart, assetSource, Language.ENGLISH)
        assertNotNull(nativeAnalysis)
        assertTrue(nativeAnalysis.overallScore in 0.0..100.0)
    }

    @Test
    fun `TarabalaCalculator, GocharaVedhaCalculator, and HoroscopeCalculator execute on pure JVM`() {
        val chart = EphemerisTestFixtures.calculateChart(EphemerisTestFixtures.kathmanduDayBirth)
        EphemerisTestFixtures.createEngine().use { engine ->
            val tarabalaCalc = TarabalaCalculator(engine)
            val taraAnalysis = tarabalaCalc.calculateAnalysis(chart, LocalDateTime.of(2025, 3, 15, 10, 0))
            assertNotNull(taraAnalysis)
            assertTrue(tarabalaCalc.generateReport(taraAnalysis!!, Language.ENGLISH).isNotBlank())

            val vedhaCalc = GocharaVedhaCalculator(engine)
            val vedhaAnalysis = vedhaCalc.calculateCurrentVedha(chart, LocalDateTime.of(2025, 3, 15, 10, 0))
            assertNotNull(vedhaAnalysis)
            assertTrue(vedhaCalc.generateReport(vedhaAnalysis!!, Language.ENGLISH).isNotBlank())

            HoroscopeCalculator(engine).use { horoscopeCalc ->
                val daily = horoscopeCalc.calculateDailyHoroscope(chart, LocalDate.of(2025, 3, 15), Language.ENGLISH)
                assertNotNull(daily)
                assertTrue(daily.overallEnergy in 1..10)
            }
        }
    }
}
