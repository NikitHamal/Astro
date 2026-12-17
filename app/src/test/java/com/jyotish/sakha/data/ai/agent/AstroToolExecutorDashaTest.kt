package com.jyotish.sakha.data.ai.agent

import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.local.ChartDao
import com.jyotish.sakha.data.local.ChartEntity
import com.jyotish.sakha.data.local.ChartSummaryTuple
import com.jyotish.sakha.data.repository.ChartRepository
import com.jyotish.sakha.ephemeris.AshtottariAntardasha
import com.jyotish.sakha.ephemeris.AshtottariApplicability
import com.jyotish.sakha.ephemeris.AshtottariDashaResult
import com.jyotish.sakha.ephemeris.AshtottariInterpretation
import com.jyotish.sakha.ephemeris.AshtottariMahadasha
import com.jyotish.sakha.ephemeris.ChakraAnalysis
import com.jyotish.sakha.ephemeris.ChakraStrength
import com.jyotish.sakha.ephemeris.CharaDashaCalculator
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ephemeris.HouseSignificance
import com.jyotish.sakha.ephemeris.InfluenceNature
import com.jyotish.sakha.ephemeris.KalachakraDashaCalculator
import com.jyotish.sakha.ephemeris.PlanetRelationship
import com.jyotish.sakha.ephemeris.PlanetaryInfluences
import com.jyotish.sakha.ephemeris.StrengthLevel
import com.jyotish.sakha.ephemeris.SudarshanaChakraResult
import com.jyotish.sakha.ephemeris.SudarshanaReference
import com.jyotish.sakha.ephemeris.SudarshanasSynthesis
import com.jyotish.sakha.ephemeris.YearlyProgression
import com.jyotish.sakha.ephemeris.YoginiDashaCalculator
import com.jyotish.sakha.ephemeris.jaimini.DrigDashaCalculator
import com.jyotish.sakha.ephemeris.shoola.DashaDirection
import com.jyotish.sakha.ephemeris.shoola.HealthSeverity
import com.jyotish.sakha.ephemeris.shoola.LongevityAssessment
import com.jyotish.sakha.ephemeris.shoola.LongevityCategory
import com.jyotish.sakha.ephemeris.shoola.PeriodNature
import com.jyotish.sakha.ephemeris.shoola.RudraType
import com.jyotish.sakha.ephemeris.shoola.ShoolaAntardasha
import com.jyotish.sakha.ephemeris.shoola.ShoolaDashaPeriod
import com.jyotish.sakha.ephemeris.shoola.ShoolaDashaResult
import com.jyotish.sakha.ephemeris.shoola.TriMurtiAnalysis
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class AstroToolExecutorDashaTest {

    private val birthDateTime: LocalDateTime = LocalDateTime.of(1995, 6, 15, 10, 30)
    private val fixedNow: LocalDateTime = LocalDateTime.of(2025, 6, 15, 10, 30)

    private fun testChart(id: Long = 42L): VedicChart = VedicChart(
        id = id,
        birthData = BirthData(
            name = "Test Native",
            dateTime = birthDateTime,
            latitude = 27.7172,
            longitude = 85.3240,
            timezone = "UTC",
            location = "Kathmandu"
        ),
        julianDay = 2449883.9375,
        ayanamsa = 23.8,
        ayanamsaName = "Lahiri",
        ascendant = 15.0,
        midheaven = 285.0,
        planetPositions = listOf(
            PlanetPosition(
                planet = Planet.SUN,
                longitude = 60.0,
                latitude = 0.0,
                distance = 1.0,
                speed = 1.0,
                sign = ZodiacSign.GEMINI,
                degree = 0.0,
                minutes = 0.0,
                seconds = 0.0,
                isRetrograde = false,
                nakshatra = Nakshatra.MRIGASHIRA,
                nakshatraPada = 3,
                house = 3
            ),
            PlanetPosition(
                planet = Planet.MOON,
                longitude = 250.0,
                latitude = 0.0,
                distance = 0.0025,
                speed = 13.0,
                sign = ZodiacSign.SAGITTARIUS,
                degree = 10.0,
                minutes = 0.0,
                seconds = 0.0,
                isRetrograde = false,
                nakshatra = Nakshatra.MULA,
                nakshatraPada = 4,
                house = 9
            )
        ),
        houseCusps = List(12) { it * 30.0 },
        houseSystem = HouseSystem.WHOLE_SIGN
    )

    private class FakeChartDao : ChartDao {
        override fun getAllCharts(): Flow<List<ChartSummaryTuple>> = emptyFlow()
        override suspend fun getChartById(id: Long): ChartEntity? = null
        override suspend fun insertChart(chart: ChartEntity): Long = 0L
        override suspend fun updateChart(chart: ChartEntity) {}
        override suspend fun deleteChartById(id: Long) {}
        override suspend fun getChartCount(): Int = 0
        override fun searchCharts(query: String): Flow<List<ChartSummaryTuple>> = emptyFlow()
    }

    private fun createExecutor(): AstroToolExecutor {
        return AstroToolExecutor(ChartRepository(FakeChartDao())).apply {
            nowProvider = { fixedNow }
        }
    }

    private fun preloadedContext(chart: VedicChart): AstroToolExecutor.ExecutionContext =
        AstroToolExecutor.ExecutionContext(
            preloadedProfileId = chart.id,
            preloadedChart = chart,
            hasPreloadedChart = true
        )

    private fun stubVimshottari(): DashaCalculator.DashaTimeline {
        val md1End = birthDateTime.plusYears(7)
        val md2End = birthDateTime.plusYears(27)
        val md3End = birthDateTime.plusYears(33)
        val ad1 = DashaCalculator.Antardasha(
            planet = Planet.KETU,
            mahadashaPlanet = Planet.KETU,
            startDate = birthDateTime,
            endDate = birthDateTime.plusMonths(5),
            durationSeconds = 12_000_000L
        )
        val md1 = DashaCalculator.Mahadasha(
            planet = Planet.KETU,
            startDate = birthDateTime,
            endDate = md1End,
            durationYears = 7.0,
            antardashas = listOf(ad1)
        )
        val md2 = DashaCalculator.Mahadasha(
            planet = Planet.VENUS,
            startDate = md1End,
            endDate = md2End,
            durationYears = 20.0,
            antardashas = listOf(
                DashaCalculator.Antardasha(
                    planet = Planet.VENUS,
                    mahadashaPlanet = Planet.VENUS,
                    startDate = md1End,
                    endDate = md1End.plusYears(3),
                    durationSeconds = 94_000_000L
                )
            )
        )
        val md3 = DashaCalculator.Mahadasha(
            planet = Planet.SUN,
            startDate = md2End,
            endDate = md3End,
            durationYears = 6.0,
            antardashas = emptyList()
        )
        return DashaCalculator.DashaTimeline(
            birthDate = birthDateTime,
            birthNakshatra = Nakshatra.MULA,
            birthNakshatraPada = 4,
            birthNakshatraLord = Planet.KETU,
            nakshatraProgress = 0.5,
            balanceOfFirstDasha = 3.5,
            mahadashas = listOf(md1, md2, md3),
            currentMahadasha = md3,
            currentAntardasha = ad1,
            currentPratyantardasha = null,
            currentSookshmadasha = null,
            currentPranadasha = null,
            currentDehadasha = null,
            upcomingSandhis = emptyList()
        )
    }

    private fun stubYogini(): YoginiDashaCalculator.YoginiDashaResult {
        val start = birthDateTime.toLocalDate()
        val interp = YoginiDashaCalculator.YoginiInterpretation(
            generalEffects = "General",
            careerEffects = "Career",
            relationshipEffects = "Rel",
            healthEffects = "Health",
            spiritualEffects = "Spirit",
            recommendations = emptyList(),
            cautionAreas = emptyList()
        )
        val ad = YoginiDashaCalculator.YoginiAntardasha(
            yogini = YoginiDashaCalculator.Yogini.MANGALA,
            mahadashaYogini = YoginiDashaCalculator.Yogini.SIDDHA,
            startDate = start,
            endDate = start.plusDays(90),
            durationDays = 90L,
            interpretation = "Ad"
        )
        val md1 = YoginiDashaCalculator.YoginiMahadasha(
            yogini = YoginiDashaCalculator.Yogini.SIDDHA,
            startDate = start,
            endDate = start.plusYears(7),
            durationYears = 7,
            antardashas = listOf(ad),
            interpretation = interp
        )
        val md2 = YoginiDashaCalculator.YoginiMahadasha(
            yogini = YoginiDashaCalculator.Yogini.SANKATA,
            startDate = start.plusYears(7),
            endDate = start.plusYears(15),
            durationYears = 8,
            antardashas = emptyList(),
            interpretation = interp
        )
        return YoginiDashaCalculator.YoginiDashaResult(
            birthNakshatra = Nakshatra.MULA,
            moonLongitude = 250.0,
            positionInNakshatra = 0.5,
            startingYogini = YoginiDashaCalculator.Yogini.SIDDHA,
            balanceAtBirth = YoginiDashaCalculator.BalanceAtBirth(
                yogini = YoginiDashaCalculator.Yogini.SIDDHA,
                totalYears = 7,
                balanceYears = 7.0,
                balanceDays = 2556L,
                elapsed = 0.0
            ),
            mahadashas = listOf(md1, md2),
            currentMahadasha = md2,
            currentAntardasha = ad,
            applicability = YoginiDashaCalculator.Applicability(
                isRecommended = true,
                applicabilityScore = 0.85,
                reasons = listOf("Strong Moon")
            )
        )
    }

    private fun stubChara(): CharaDashaCalculator.CharaDashaResult {
        val start = birthDateTime.toLocalDate()
        val karaka = CharaDashaCalculator.KarakaInfo(
            karakaType = CharaDashaCalculator.KarakaType.ATMAKARAKA,
            planet = Planet.SUN,
            longitude = 60.0,
            degreeInSign = 0.0,
            sign = ZodiacSign.GEMINI,
            navamsaSign = ZodiacSign.LIBRA,
            description = "AK"
        )
        val karakas = CharaDashaCalculator.CharaKarakas(
            atmakaraka = karaka,
            amatyakaraka = karaka,
            bhratrikaraka = karaka,
            matrikaraka = karaka,
            pitrikaraka = karaka,
            putrakaraka = karaka,
            gnatikaraka = karaka,
            darakaraka = karaka
        )
        val mdInterp = CharaDashaCalculator.MahadashaInterpretation(
            generalEffects = "Gen",
            signLordEffects = "Lord",
            karakaActivation = emptyList(),
            favorableAreas = emptyList(),
            challengingAreas = emptyList(),
            recommendations = emptyList()
        )
        val ad = CharaDashaCalculator.CharaAntardasha(
            sign = ZodiacSign.TAURUS,
            mahadashaSign = ZodiacSign.ARIES,
            startDate = start,
            endDate = start.plusMonths(6),
            durationDays = 180L,
            signLord = Planet.VENUS,
            interpretation = "Sub"
        )
        val md1 = CharaDashaCalculator.CharaMahadasha(
            sign = ZodiacSign.ARIES,
            startDate = start,
            endDate = start.plusYears(6),
            durationYears = 6,
            signLord = Planet.MARS,
            antardashas = listOf(ad),
            specialSignificance = "Lagna",
            interpretation = mdInterp
        )
        val md2 = CharaDashaCalculator.CharaMahadasha(
            sign = ZodiacSign.TAURUS,
            startDate = start.plusYears(6),
            endDate = start.plusYears(18),
            durationYears = 12,
            signLord = Planet.VENUS,
            antardashas = emptyList(),
            specialSignificance = "2nd",
            interpretation = mdInterp
        )
        return CharaDashaCalculator.CharaDashaResult(
            lagnaSign = ZodiacSign.ARIES,
            isOddLagna = true,
            startingSign = ZodiacSign.ARIES,
            countDirection = CharaDashaCalculator.CountDirection.FORWARD,
            charaKarakas = karakas,
            karakamsha = ZodiacSign.LIBRA,
            mahadashas = listOf(md1, md2),
            currentMahadasha = md2,
            currentAntardasha = ad,
            interpretation = CharaDashaCalculator.CharaDashaInterpretation(
                systemOverview = "Overview",
                karakamshaAnalysis = "Karakamsha",
                currentPhaseAnalysis = "Phase",
                futureOutlook = "Future",
                generalGuidance = emptyList()
            )
        )
    }

    private fun stubAshtottari(): AshtottariDashaResult {
        val md1 = AshtottariMahadasha(
            planet = Planet.JUPITER,
            periodYears = 19.0,
            actualYears = 10.0,
            startDate = birthDateTime,
            endDate = birthDateTime.plusYears(10),
            isCurrentlyRunning = false
        )
        val md2 = AshtottariMahadasha(
            planet = Planet.RAHU,
            periodYears = 12.0,
            actualYears = 12.0,
            startDate = birthDateTime.plusYears(10),
            endDate = birthDateTime.plusYears(22),
            isCurrentlyRunning = true
        )
        val adCurrent = AshtottariAntardasha(
            mahadashaLord = Planet.RAHU,
            antardashaLord = Planet.VENUS,
            periodYears = 2.33,
            startDate = birthDateTime.plusYears(10),
            endDate = birthDateTime.plusYears(12),
            relationship = PlanetRelationship.FRIEND,
            isCurrentlyRunning = true
        )
        return AshtottariDashaResult(
            applicability = AshtottariApplicability(
                isApplicable = true,
                reason = "Rahu in Kendra from Lagna lord",
                rahuFromLagnaLord = 4,
                lagnaLord = Planet.MARS,
                rahuSign = ZodiacSign.CANCER
            ),
            moonNakshatra = Nakshatra.MULA,
            startingLord = Planet.JUPITER,
            balanceAtBirth = 10.0,
            mahadashas = listOf(md1, md2),
            currentMahadasha = md2,
            currentAntardasha = adCurrent,
            interpretation = AshtottariInterpretation(
                mahadashaEffects = emptyList(),
                antardashaEffects = emptyList(),
                combinedEffects = "Combined",
                keyThemes = emptyList(),
                recommendations = emptyList()
            )
        )
    }

    private fun stubKalachakra(): KalachakraDashaCalculator.KalachakraDashaResult {
        val start = birthDateTime.toLocalDate()
        val ad = KalachakraDashaCalculator.KalachakraAntardasha(
            sign = ZodiacSign.CANCER,
            mahadashaSign = ZodiacSign.LEO,
            startDate = start,
            endDate = start.plusMonths(9),
            durationDays = 270L,
            signLord = Planet.MOON,
            isDehaSign = true,
            isJeevaSign = false,
            interpretation = "Sub"
        )
        val md = KalachakraDashaCalculator.KalachakraMahadasha(
            sign = ZodiacSign.LEO,
            startDate = start,
            endDate = start.plusYears(5),
            durationYears = 5,
            signLord = Planet.SUN,
            dehaRashi = ZodiacSign.CANCER,
            jeevaRashi = ZodiacSign.SCORPIO,
            antardashas = listOf(ad),
            isParamaAyushSign = false,
            healthIndicator = KalachakraDashaCalculator.HealthIndicator.GOOD,
            interpretation = KalachakraDashaCalculator.MahadashaInterpretation(
                generalEffects = "Gen",
                healthPrediction = "Health",
                spiritualPrediction = "Spirit",
                materialPrediction = "Mat",
                favorableAreas = emptyList(),
                cautionAreas = emptyList(),
                remedies = emptyList()
            )
        )
        return KalachakraDashaCalculator.KalachakraDashaResult(
            birthNakshatra = Nakshatra.MULA,
            birthNakshatraPada = 4,
            nakshatraGroup = KalachakraDashaCalculator.NakshatraGroup.SAVYA,
            startingSign = ZodiacSign.LEO,
            dehaRashi = ZodiacSign.CANCER,
            jeevaRashi = ZodiacSign.SCORPIO,
            mahadashas = listOf(md),
            currentMahadasha = md,
            currentAntardasha = ad,
            dehaJeevaAnalysis = KalachakraDashaCalculator.DehaJeevaAnalysis(
                dehaRashi = ZodiacSign.CANCER,
                jeevaRashi = ZodiacSign.SCORPIO,
                dehaLord = Planet.MOON,
                jeevaLord = Planet.MARS,
                dehaLordStrength = "Strong",
                jeevaLordStrength = "Moderate",
                dehaJeevaRelationship = KalachakraDashaCalculator.DehaJeevaRelationship.HARMONIOUS,
                healthPrediction = "Good",
                spiritualPrediction = "Steady",
                recommendations = emptyList()
            ),
            interpretation = KalachakraDashaCalculator.KalachakraInterpretation(
                systemOverview = "Overview",
                nakshatraGroupAnalysis = "Group",
                dehaJeevaSummary = "Summary",
                currentPhaseAnalysis = "Phase",
                healthOutlook = "Health",
                spiritualOutlook = "Spirit",
                generalGuidance = emptyList()
            ),
            applicabilityScore = 88
        )
    }

    private fun stubDrig(): DrigDashaCalculator.DrigDashaAnalysis {
        val sub = DrigDashaCalculator.DrigAntardasha(
            sign = ZodiacSign.VIRGO,
            startDate = birthDateTime,
            endDate = birthDateTime.plusMonths(9),
            durationMonths = 9.0,
            isCritical = true,
            criticalReason = "Rudra aspect"
        )
        val period = DrigDashaCalculator.DrigDashaPeriod(
            sign = ZodiacSign.SAGITTARIUS,
            startDate = birthDateTime,
            endDate = birthDateTime.plusYears(9),
            durationYears = 9.0,
            signLord = Planet.JUPITER,
            planetsInSign = listOf(Planet.MOON),
            aspectingPlanets = listOf(Planet.SUN),
            isMarakaPeriod = false,
            marakaReason = null,
            interpretation = "Spiritual growth",
            healthIndicators = emptyList(),
            criticalSubPeriods = listOf(sub)
        )
        return DrigDashaCalculator.DrigDashaAnalysis(
            chartId = "42",
            birthDateTime = birthDateTime,
            drigDashaSequence = listOf(period),
            currentDasha = period,
            upcomingDashas = emptyList(),
            longevitySpan = DrigDashaCalculator.AyurSpan.PURNAYU,
            estimatedLongevity = 82.0,
            brahmaSign = ZodiacSign.ARIES,
            rudraSign = ZodiacSign.SCORPIO,
            maheshwaraSign = ZodiacSign.CAPRICORN,
            criticalPeriods = emptyList(),
            longevityAnalysis = DrigDashaCalculator.LongevityAnalysis(
                lagnaPairSpan = DrigDashaCalculator.AyurSpan.PURNAYU,
                moonPairSpan = DrigDashaCalculator.AyurSpan.PURNAYU,
                saturnPairSpan = DrigDashaCalculator.AyurSpan.MADHYAYU,
                finalSpan = DrigDashaCalculator.AyurSpan.PURNAYU,
                kakshyaContribution = 0.0,
                factors = emptyList()
            )
        )
    }

    private fun stubShoola(): ShoolaDashaResult {
        val md1 = ShoolaDashaPeriod(
            sign = ZodiacSign.SCORPIO,
            signLord = Planet.MARS,
            startDate = birthDateTime,
            endDate = birthDateTime.plusYears(9),
            durationYears = 9.0,
            nature = PeriodNature.CHALLENGING,
            healthSeverity = HealthSeverity.MODERATE,
            isCurrent = true,
            progress = 0.5,
            significantPlanets = listOf(Planet.MARS),
            healthConcerns = emptyList(),
            healthConcernsNe = emptyList(),
            precautions = emptyList(),
            precautionsNe = emptyList(),
            interpretation = "Scorpio period",
            interpretationNe = "वृश्चिक अवधि"
        )
        val md2 = ShoolaDashaPeriod(
            sign = ZodiacSign.SAGITTARIUS,
            signLord = Planet.JUPITER,
            startDate = birthDateTime.plusYears(9),
            endDate = birthDateTime.plusYears(18),
            durationYears = 9.0,
            nature = PeriodNature.SUPPORTIVE,
            healthSeverity = HealthSeverity.LOW,
            isCurrent = false,
            progress = 0.0,
            significantPlanets = emptyList(),
            healthConcerns = emptyList(),
            healthConcernsNe = emptyList(),
            precautions = emptyList(),
            precautionsNe = emptyList(),
            interpretation = "Sagittarius period",
            interpretationNe = "धनु अवधि"
        )
        val ad = ShoolaAntardasha(
            sign = ZodiacSign.SCORPIO,
            signLord = Planet.MARS,
            startDate = birthDateTime,
            endDate = birthDateTime.plusMonths(9),
            durationMonths = 9.0,
            nature = PeriodNature.CHALLENGING,
            healthSeverity = HealthSeverity.MODERATE,
            isCurrent = true,
            interpretation = "Sub",
            interpretationNe = "उप"
        )
        return ShoolaDashaResult(
            triMurti = TriMurtiAnalysis(
                brahma = Planet.JUPITER,
                brahmaSign = ZodiacSign.SAGITTARIUS,
                brahmaStrength = 0.8,
                brahmaInterpretation = "Strong",
                rudra = Planet.MARS,
                rudraSign = ZodiacSign.SCORPIO,
                rudraStrength = 0.7,
                rudraType = RudraType.PRIMARY,
                rudraInterpretation = "Primary",
                maheshwara = Planet.SATURN,
                maheshwaraSign = ZodiacSign.CAPRICORN,
                maheshwaraInterpretation = "Maheshwara",
                secondaryRudra = null,
                secondaryRudraSign = null
            ),
            startingSign = ZodiacSign.SCORPIO,
            dashaDirection = DashaDirection.REVERSE,
            mahadashas = listOf(md1, md2),
            currentMahadasha = md1,
            currentAntardasha = ad,
            antardashas = listOf(ad),
            healthVulnerabilities = emptyList(),
            upcomingCriticalPeriods = emptyList(),
            longevityAssessment = LongevityAssessment(
                category = LongevityCategory.POORNAYU,
                estimatedRange = "70-100",
                estimatedRangeNe = "७०-१००",
                supportingFactors = emptyList(),
                supportingFactorsNe = emptyList(),
                challengingFactors = emptyList(),
                challengingFactorsNe = emptyList(),
                interpretation = "Long life",
                interpretationNe = "दीर्घायु"
            ),
            remedies = emptyList(),
            overallAssessment = "Assessment",
            overallAssessmentNe = "मूल्याङ्कन",
            systemApplicability = 0.74
        )
    }

    private fun stubSudarshana(): SudarshanaChakraResult {
        fun chakra(ref: SudarshanaReference, sign: ZodiacSign, lord: Planet): ChakraAnalysis = ChakraAnalysis(
            reference = ref,
            cycleNumber = 3,
            activeHouse = 7,
            activeSign = sign,
            signLord = lord,
            signLordPosition = null,
            planetsInSign = emptyList(),
            aspectingPlanets = emptyList(),
            houseSignificance = HouseSignificance(
                house = 7,
                primaryThemes = listOf("Partnerships"),
                secondaryThemes = emptyList(),
                karakas = listOf(Planet.VENUS),
                description = "7th house"
            ),
            signEffects = emptyList(),
            planetaryInfluences = PlanetaryInfluences(
                beneficCount = 1,
                maleficCount = 0,
                nature = InfluenceNature.POSITIVE,
                effects = emptyList()
            ),
            strength = ChakraStrength(
                score = 78.0,
                level = StrengthLevel.GOOD,
                factors = emptyList()
            )
        )
        return SudarshanaChakraResult(
            currentAge = 31,
            lagnaReference = ZodiacSign.ARIES,
            moonReference = ZodiacSign.SAGITTARIUS,
            sunReference = ZodiacSign.GEMINI,
            lagnaChakra = chakra(SudarshanaReference.LAGNA, ZodiacSign.LIBRA, Planet.VENUS),
            chandraChakra = chakra(SudarshanaReference.CHANDRA, ZodiacSign.GEMINI, Planet.MERCURY),
            suryaChakra = chakra(SudarshanaReference.SURYA, ZodiacSign.SAGITTARIUS, Planet.JUPITER),
            synthesis = SudarshanasSynthesis(
                combinedStrengthScore = 78.0,
                overallAssessment = "Balanced year",
                commonThemes = listOf("Partnerships"),
                conflictingThemes = emptyList(),
                primaryFocus = "Relationships",
                secondaryFocus = "Career",
                lagnaContribution = "Lagna",
                chandraContribution = "Chandra",
                suryaContribution = "Surya"
            ),
            yearlyProgression = YearlyProgression(
                previousYearSummary = "Prev",
                currentYearSummary = "Curr",
                nextYearSummary = "Next",
                trend = "Ascending"
            ),
            recommendations = listOf("Stay balanced")
        )
    }

    @Test
    fun dispatchesAllEightDashaSystemsWithDistinctPayloads() = runBlocking {
        val chart = testChart()
        val context = preloadedContext(chart)
        val executor = createExecutor()

        var vimshottariCalls = 0
        var yoginiCalls = 0
        var charaCalls = 0
        var ashtottariCalls = 0
        var ashtottariAntarCalls = 0
        var kalachakraCalls = 0
        var drigCalls = 0
        var drigReceivedNow: LocalDateTime? = null
        var shoolaCalls = 0
        var sudarshanaCalls = 0

        executor.dashaTimelineCalculator = { vimshottariCalls++; stubVimshottari() }
        executor.yoginiDashaCalculator = { _, _ -> yoginiCalls++; stubYogini() }
        executor.charaDashaCalculator = { _, _ -> charaCalls++; stubChara() }
        executor.ashtottariDashaCalculator = { ashtottariCalls++; stubAshtottari() }
        executor.ashtottariAntardashaCalculator = { md ->
            ashtottariAntarCalls++
            listOf(
                AshtottariAntardasha(
                    mahadashaLord = md.planet,
                    antardashaLord = Planet.MOON,
                    periodYears = 1.5,
                    startDate = md.startDate,
                    endDate = md.startDate.plusYears(1),
                    relationship = PlanetRelationship.FRIEND,
                    isCurrentlyRunning = false
                )
            )
        }
        executor.kalachakraDashaCalculator = { _, _ -> kalachakraCalls++; stubKalachakra() }
        executor.drigDashaCalculator = { _, now -> drigCalls++; drigReceivedNow = now; stubDrig() }
        executor.shoolaDashaCalculator = { shoolaCalls++; stubShoola() }
        executor.sudarshanaDashaCalculator = { sudarshanaCalls++; stubSudarshana() }

        // Default (omitted system) routes to vimshottari
        val vimResult = executor.getDashaTimeline(emptyMap(), context)
        assertEquals(true, vimResult["ok"])
        assertEquals("vimshottari", vimResult["system"])
        assertEquals(120, vimResult["windowYears"])
        assertEquals(1, vimshottariCalls)

        // Yogini (mixed case + whitespace normalized)
        val yoginiResult = executor.getDashaTimeline(mapOf("system" to " YoGiNi "), context)
        assertEquals(true, yoginiResult["ok"])
        assertEquals("yogini", yoginiResult["system"])
        assertEquals("Siddha", yoginiResult["startingYogini"])
        assertNotNull(yoginiResult["applicability"])
        assertEquals(1, yoginiCalls)

        // Chara
        val charaResult = executor.getDashaTimeline(mapOf("system" to "chara"), context)
        assertEquals(true, charaResult["ok"])
        assertEquals("chara", charaResult["system"])
        assertEquals("ARIES", charaResult["startingSign"])
        assertEquals("LIBRA", charaResult["karakamsha"])
        assertEquals(1, charaCalls)

        // Ashtottari (computes antardashas when includeAntardashas = true)
        val ashtottariResult = executor.getDashaTimeline(mapOf("system" to "ashtottari"), context)
        assertEquals(true, ashtottariResult["ok"])
        assertEquals("ashtottari", ashtottariResult["system"])
        assertNotNull(ashtottariResult["applicability"])
        assertEquals(1, ashtottariCalls)
        assertEquals(2, ashtottariAntarCalls)
        @Suppress("UNCHECKED_CAST")
        val ashtottariMds = ashtottariResult["mahadashas"] as List<Map<String, Any?>>
        @Suppress("UNCHECKED_CAST")
        val firstAshtottariAds = ashtottariMds.first()["antardashas"] as List<Map<String, Any?>>
        assertEquals(1, firstAshtottariAds.size)
        assertEquals("MOON", firstAshtottariAds.first()["planet"])

        // Kalachakra
        val kalachakraResult = executor.getDashaTimeline(mapOf("system" to "kalachakra"), context)
        assertEquals(true, kalachakraResult["ok"])
        assertEquals("kalachakra", kalachakraResult["system"])
        assertEquals("CANCER", kalachakraResult["dehaRashi"])
        assertEquals("SCORPIO", kalachakraResult["jeevaRashi"])
        assertEquals(1, kalachakraCalls)

        // Drig
        val drigResult = executor.getDashaTimeline(mapOf("system" to "drig"), context)
        assertEquals(true, drigResult["ok"])
        assertEquals("drig", drigResult["system"])
        assertEquals("PURNAYU", drigResult["longevitySpan"])
        assertEquals(fixedNow, drigReceivedNow)
        assertEquals(1, drigCalls)

        // Shoola
        val shoolaResult = executor.getDashaTimeline(mapOf("system" to "shoola"), context)
        assertEquals(true, shoolaResult["ok"])
        assertEquals("shoola", shoolaResult["system"])
        assertEquals("SCORPIO", shoolaResult["startingSign"])
        assertEquals("MARS", shoolaResult["rudra"])
        assertEquals(1, shoolaCalls)

        // Sudarshana
        val sudarshanaResult = executor.getDashaTimeline(mapOf("system" to "sudarshana", "windowYears" to 12), context)
        assertEquals(true, sudarshanaResult["ok"])
        assertEquals("sudarshana", sudarshanaResult["system"])
        assertEquals(31, sudarshanaResult["currentAge"])
        assertNotNull(sudarshanaResult["lagnaChakra"])
        assertNotNull(sudarshanaResult["chandraChakra"])
        assertNotNull(sudarshanaResult["suryaChakra"])
        assertNotNull(sudarshanaResult["yearlyProgression"])
        @Suppress("UNCHECKED_CAST")
        val sudarshanaPeriods = sudarshanaResult["mahadashas"] as List<Map<String, Any?>>
        assertEquals(12, sudarshanaPeriods.size)
        assertEquals(1, sudarshanaCalls)
    }

    @Test
    fun cachesSeparatelyPerProfileAndSystem() = runBlocking {
        val chart1 = testChart(id = 1L)
        val chart2 = testChart(id = 2L)
        val context1 = preloadedContext(chart1)
        val context2 = preloadedContext(chart2)
        val executor = createExecutor()

        var vimCalls = 0
        var yoginiCalls = 0
        executor.dashaTimelineCalculator = { vimCalls++; stubVimshottari() }
        executor.yoginiDashaCalculator = { _, _ -> yoginiCalls++; stubYogini() }

        // First calls populate separate cache entries for (1, vimshottari) and (1, yogini)
        executor.getDashaTimeline(mapOf("system" to "vimshottari"), context1)
        executor.getDashaTimeline(mapOf("system" to "yogini"), context1)
        // Repeated calls with same (profileId, system) hit cache even with different windowYears
        executor.getDashaTimeline(mapOf("system" to "vimshottari", "windowYears" to 10), context1)
        executor.getDashaTimeline(mapOf("system" to "yogini", "includeAntardashas" to false), context1)

        assertEquals(1, vimCalls)
        assertEquals(1, yoginiCalls)

        // Different profileId computes independently
        executor.getDashaTimeline(mapOf("system" to "vimshottari"), context2)
        assertEquals(2, vimCalls)
    }

    @Test
    fun filtersByWindowYearsAndClampsBounds() = runBlocking {
        val chart = testChart()
        val context = preloadedContext(chart)
        val executor = createExecutor()
        executor.dashaTimelineCalculator = { stubVimshottari() }

        // Window of 10 years includes md1 (0..7y) and md2 (7..27y), excludes md3 (27..33y)
        val result10 = executor.getDashaTimeline(mapOf("system" to "vimshottari", "windowYears" to 10), context)
        assertEquals(10, result10["windowYears"])
        @Suppress("UNCHECKED_CAST")
        val mds10 = result10["mahadashas"] as List<Map<String, Any?>>
        assertEquals(2, mds10.size)
        assertEquals(listOf("KETU", "VENUS"), mds10.map { it["planet"] })

        // Lower bound clamping: 0 -> 1 year (only md1)
        val result0 = executor.getDashaTimeline(mapOf("system" to "vimshottari", "windowYears" to 0), context)
        assertEquals(1, result0["windowYears"])
        @Suppress("UNCHECKED_CAST")
        val mds0 = result0["mahadashas"] as List<Map<String, Any?>>
        assertEquals(1, mds0.size)
        assertEquals("KETU", mds0.first()["planet"])

        // Upper bound clamping: 250 -> 120 years (all 3 periods)
        val result250 = executor.getDashaTimeline(mapOf("system" to "vimshottari", "windowYears" to 250), context)
        assertEquals(120, result250["windowYears"])
        @Suppress("UNCHECKED_CAST")
        val mds250 = result250["mahadashas"] as List<Map<String, Any?>>
        assertEquals(3, mds250.size)
    }

    @Test
    fun omitsAntardashasWhenIncludeAntardashasIsFalse() = runBlocking {
        val chart = testChart()
        val context = preloadedContext(chart)
        val executor = createExecutor()

        var ashtottariAntarCalls = 0
        executor.dashaTimelineCalculator = { stubVimshottari() }
        executor.ashtottariDashaCalculator = { stubAshtottari() }
        executor.ashtottariAntardashaCalculator = {
            ashtottariAntarCalls++
            emptyList()
        }

        val vimResult = executor.getDashaTimeline(
            mapOf("system" to "vimshottari", "includeAntardashas" to false),
            context
        )
        assertFalse(vimResult.containsKey("currentAntardasha"))
        @Suppress("UNCHECKED_CAST")
        val vimMds = vimResult["mahadashas"] as List<Map<String, Any?>>
        assertTrue(vimMds.all { !it.containsKey("antardashas") })

        val ashtottariResult = executor.getDashaTimeline(
            mapOf("system" to "ashtottari", "includeAntardashas" to false),
            context
        )
        assertEquals(0, ashtottariAntarCalls)
        assertFalse(ashtottariResult.containsKey("currentAntardasha"))
        @Suppress("UNCHECKED_CAST")
        val ashtottariMds = ashtottariResult["mahadashas"] as List<Map<String, Any?>>
        assertTrue(ashtottariMds.all { !it.containsKey("antardashas") })
    }

    @Test
    fun returnsErrorListingValidSystemsForUnknownSystem() = runBlocking {
        val chart = testChart()
        val context = preloadedContext(chart)
        val executor = createExecutor()

        val result = executor.getDashaTimeline(mapOf("system" to "unknown_system"), context)
        assertEquals(false, result["ok"])
        val error = result["error"] as String
        assertTrue(error.contains("unknown_system"))
        for (valid in AstroToolExecutor.SUPPORTED_DASHA_SYSTEMS) {
            assertTrue("Expected error message to list '$valid': $error", error.contains(valid))
        }
    }

    @Test
    fun handlesNullShoolaResultGracefully() = runBlocking {
        val chart = testChart()
        val context = preloadedContext(chart)
        val executor = createExecutor()
        executor.shoolaDashaCalculator = { null }

        val result = executor.getDashaTimeline(mapOf("system" to "shoola"), context)
        assertEquals(false, result["ok"])
        val error = result["error"] as String
        assertTrue(error.contains("Shoola", ignoreCase = true))
    }
}
