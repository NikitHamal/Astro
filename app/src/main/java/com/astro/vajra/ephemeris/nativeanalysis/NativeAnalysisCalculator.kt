package com.astro.vajra.ephemeris.nativeanalysis

import android.content.Context
import com.astro.vajra.core.common.Language
import com.astro.vajra.core.common.StringKeyNative
import com.astro.vajra.core.model.LifeArea
import com.astro.vajra.core.model.Planet
import com.astro.vajra.core.model.PlanetPosition
import com.astro.vajra.core.model.VedicChart
import com.astro.vajra.core.model.ZodiacSign
import com.astro.vajra.ephemeris.AshtakavargaCalculator
import com.astro.vajra.ephemeris.AvasthaCalculator
import com.astro.vajra.ephemeris.DashaCalculator
import com.astro.vajra.ephemeris.DivisionalChartCalculator
import com.astro.vajra.ephemeris.VedicAstrologyUtils
import com.astro.vajra.ephemeris.inference.AreaJudgment
import com.astro.vajra.ephemeris.inference.AreaNarrative
import com.astro.vajra.ephemeris.inference.CanonicalInferenceEngine
import com.astro.vajra.ephemeris.inference.CanonicalInferenceReport
import com.astro.vajra.ephemeris.inference.JudgmentLevel
import com.astro.vajra.ephemeris.nativeanalysis.NativeAnalysisHelpers.aspectsHouse
import com.astro.vajra.ephemeris.nativeanalysis.NativeAnalysisHelpers.dignityToStrength
import com.astro.vajra.ephemeris.nativeanalysis.NativeAnalysisHelpers.getDignity
import com.astro.vajra.ephemeris.nativeanalysis.NativeAnalysisHelpers.getSignElement
import com.astro.vajra.ephemeris.nativeanalysis.NativeAnalysisHelpers.getSignModality
import com.astro.vajra.ephemeris.remedy.RemedyPriority
import com.astro.vajra.ephemeris.yoga.Yoga
import com.astro.vajra.ephemeris.yoga.YogaCategory
import kotlin.math.abs
import kotlin.math.roundToInt

object NativeAnalysisCalculator {

    fun analyzeNative(context: Context, chart: VedicChart): NativeAnalysisResult {
        val avasthas = AvasthaCalculator.analyzeAvasthas(chart, Language.ENGLISH)
        val ashtakavarga = AshtakavargaCalculator.calculateAshtakavarga(chart)
        val sav = ashtakavarga.sarvashtakavarga.binduMatrix
        val yogas = com.astro.vajra.ephemeris.YogaCalculator.calculateYogas(chart).allYogas
        val report = CanonicalInferenceEngine.analyze(context, chart, Language.ENGLISH)

        val character = analyzeCharacter(chart, avasthas, sav, yogas, report)
        val career = analyzeCareer(chart, avasthas, sav, yogas, report)
        val marriage = analyzeMarriage(chart, avasthas, sav, yogas, report)
        val health = analyzeHealth(chart, avasthas, sav, yogas, report)
        val wealth = analyzeWealth(chart, avasthas, sav, yogas, report)
        val education = analyzeEducation(chart, avasthas, sav, yogas, report)
        val spiritual = analyzeSpirituality(chart, avasthas, sav, yogas, report)

        val temperamentProfile = buildTemperamentProfile(chart, avasthas, report)
        val contradictionThemes = buildContradictions(report)
        val patternEchoes = buildPatternEchoes(report)
        val lifeRoadmap = buildLifeRoadmap(report, contradictionThemes, patternEchoes)
        val remedyPlan = buildPrecisionRemedyPlan(chart, report)
        val keyStrengths = identifyKeyStrengths(chart, report)
        val keyChallenges = identifyKeyChallenges(chart, report)

        val areaScores = report.judgments.areas.map { (((it.netScore + 10.0) / 4.0).roundToInt()).coerceIn(1, 5) }
        val overallScore = (areaScores.average() * 20.0).coerceIn(0.0, 100.0)

        return NativeAnalysisResult(
            characterAnalysis = character,
            careerAnalysis = career,
            marriageAnalysis = marriage,
            healthAnalysis = health,
            wealthAnalysis = wealth,
            educationAnalysis = education,
            spiritualAnalysis = spiritual,
            keyStrengths = keyStrengths,
            keyChallenges = keyChallenges,
            overallScore = overallScore,
            temperamentProfile = temperamentProfile,
            contradictionThemes = contradictionThemes,
            patternEchoes = patternEchoes,
            lifeRoadmap = lifeRoadmap,
            remedyPlan = remedyPlan,
            currentTimingSummaryEn = report.narratives.currentPeriod.dashaEffect,
            currentTimingSummaryNe = report.narratives.currentPeriod.dashaEffect
        )
    }

    private fun analyzeCharacter(
        chart: VedicChart,
        avasthas: AvasthaCalculator.AvasthaAnalysis,
        sav: Map<ZodiacSign, Int>,
        yogas: List<Yoga>,
        report: CanonicalInferenceReport
    ): CharacterAnalysis {
        val asc = VedicAstrologyUtils.getAscendantSign(chart)
        val moon = chart.planetPositions.find { it.planet == Planet.MOON }
        val moonSign = moon?.sign ?: asc
        val sunSign = chart.planetPositions.find { it.planet == Planet.SUN }?.sign ?: asc
        val lagnaLord = asc.ruler
        val lagnaLordPos = chart.planetPositions.find { it.planet == lagnaLord }
        val lagnaLordAvastha = avasthas.planetaryAvasthas.find { it.planet == lagnaLord }
        val lagnaBindus = sav[asc] ?: 0
        val personalityYogas = yogas.filter { it.category in setOf(YogaCategory.RAJA_YOGA, YogaCategory.MAHAPURUSHA_YOGA, YogaCategory.SPECIAL_YOGA) }
        val dominantElement = calculateDominantElement(chart)
        val dominantModality = calculateDominantModality(chart)
        val personalityStrength = mapNetStrength(report.judgments.areas.firstOrNull { it.area == LifeArea.GENERAL }?.netScore ?: 2.0)
        val nakName = moon?.nakshatra?.displayName ?: "Unknown"
        val nakLord = moon?.nakshatra?.ruler?.displayName ?: "Unknown"
        val nakPada = moon?.nakshatraPada ?: 1
        val overview = report.narratives.overview
        val currentPeriod = report.narratives.currentPeriod
        val summary = buildString {
            append(overview.overallPath)
            append(' ')
            append("Temperament repeats through ")
            append(temperamentFragment(dominantElement, dominantModality, lagnaLord))
            append(". ")
            append("Current timing: ")
            append(currentPeriod.dashaEffect)
        }.trim()

        return CharacterAnalysis(
            ascendantSign = asc,
            moonSign = moonSign,
            sunSign = sunSign,
            ascendantTrait = getAscendantTrait(asc),
            moonTrait = getMoonSignTrait(moonSign),
            nakshatraInfluence = "Birth star $nakName (Pada $nakPada), ruled by $nakLord, colors how you interpret experience before you act on it.",
            nakshatraInfluenceNe = "Birth star $nakName (Pada $nakPada), ruled by $nakLord, colors how you interpret experience before you act on it.",
            lagnaLordAvastha = lagnaLordAvastha,
            lagnaBindus = lagnaBindus,
            personalityYogas = personalityYogas,
            personalityStrength = personalityStrength,
            dominantElement = dominantElement,
            dominantModality = dominantModality,
            summaryEn = summary,
            summaryNe = summary
        )
    }

    private fun analyzeCareer(
        chart: VedicChart,
        avasthas: AvasthaCalculator.AvasthaAnalysis,
        sav: Map<ZodiacSign, Int>,
        yogas: List<Yoga>,
        report: CanonicalInferenceReport
    ): CareerAnalysis {
        val lord = VedicAstrologyUtils.getHouseLord(chart, 10)
        val pos = chart.planetPositions.find { it.planet == lord }
        val dignity = pos?.let { getDignity(it) } ?: PlanetaryDignity.NEUTRAL_SIGN
        val tenthPlanets = VedicAstrologyUtils.getPlanetsInHouse(chart, 10).map { it.planet }
        val tenthSign = VedicAstrologyUtils.getHouseSign(chart, 10)
        val tenthHouseBindus = sav[tenthSign] ?: 0
        val tenthLordAvastha = avasthas.planetaryAvasthas.find { it.planet == lord }
        val d10 = DivisionalChartCalculator.calculateDasamsa(chart)
        val area = requireArea(report, LifeArea.CAREER)
        val narrative = requireNarrative(report, LifeArea.CAREER)
        val dashaState = areaTimingState(area)
        val subdomains = buildCareerSubdomains(chart, report)
        val indicators = mutableListOf<StringKeyNative>()
        subdomains.forEach {
            when {
                it.contains("lead", true) || it.contains("institution", true) -> indicators += StringKeyNative.CAREER_SUN_STRONG
                it.contains("technical", true) || it.contains("systems", true) -> indicators += StringKeyNative.CAREER_MARS_STRONG
                it.contains("communication", true) || it.contains("product", true) || it.contains("commercial", true) -> indicators += StringKeyNative.CAREER_MERCURY_STRONG
                it.contains("teaching", true) || it.contains("law", true) || it.contains("advis", true) -> indicators += StringKeyNative.CAREER_JUPITER_STRONG
                it.contains("design", true) || it.contains("creative", true) -> indicators += StringKeyNative.CAREER_VENUS_STRONG
                it.contains("operations", true) || it.contains("compliance", true) -> indicators += StringKeyNative.CAREER_SATURN_STRONG
            }
        }
        val careerYogas = yogas.filter { it.category in setOf(YogaCategory.RAJA_YOGA, YogaCategory.CHANDRA_YOGA, YogaCategory.SPECIAL_YOGA) }
        val summary = buildString {
            append(narrative.headline)
            append(' ')
            append("Natal promise is ")
            append(area.promiseLevel.name.lowercase().replace('_', ' '))
            append(" and is currently ")
            append(dashaState)
            append(". ")
            append("Best fit subdomains: ")
            append(subdomains.take(5).joinToString())
            append(". ")
            append(narrative.shortTerm)
        }.trim()

        return CareerAnalysis(
            tenthLord = lord,
            tenthLordHouse = pos?.house ?: 10,
            tenthLordDignity = dignity,
            tenthHousePlanets = tenthPlanets,
            tenthLordAvastha = tenthLordAvastha,
            d10Ascendant = d10.ascendantSign,
            d10TenthLord = getRelativeHouseLord(d10.ascendantSign, 10),
            tenthHouseBindus = tenthHouseBindus,
            careerYogas = careerYogas,
            careerIndicators = indicators.distinct(),
            favorableFields = subdomains,
            favorableFieldsNe = subdomains,
            careerStrength = mapNetStrength(area.netScore),
            summaryEn = summary,
            summaryNe = summary
        )
    }

    private fun analyzeMarriage(
        chart: VedicChart,
        avasthas: AvasthaCalculator.AvasthaAnalysis,
        sav: Map<ZodiacSign, Int>,
        yogas: List<Yoga>,
        report: CanonicalInferenceReport
    ): MarriageAnalysis {
        val lord = VedicAstrologyUtils.getHouseLord(chart, 7)
        val lordPos = chart.planetPositions.find { it.planet == lord }
        val dignity = lordPos?.let { getDignity(it) } ?: PlanetaryDignity.NEUTRAL_SIGN
        val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }
        val venusStrength = dignityToStrength(venusPos?.let { getDignity(it) } ?: PlanetaryDignity.NEUTRAL_SIGN)
        val venusAvastha = avasthas.planetaryAvasthas.find { it.planet == Planet.VENUS }
        val d9 = DivisionalChartCalculator.calculateNavamsa(chart)
        val seventhSign = VedicAstrologyUtils.getHouseSign(chart, 7)
        val seventhHouseBindus = sav[seventhSign] ?: 0
        val area = requireArea(report, LifeArea.RELATIONSHIPS)
        val narrative = requireNarrative(report, LifeArea.RELATIONSHIPS)
        val spouseNature = buildRelationshipSubdomains(chart, report)
        val timing = when {
            area.activationScore >= 2.5 && area.resistanceScore <= 1.5 -> MarriageTiming.EARLY
            area.resistanceScore >= 3.0 -> MarriageTiming.DELAYED
            else -> MarriageTiming.NORMAL
        }
        val summary = buildString {
            append(narrative.headline)
            append(' ')
            append("The relationship promise is ")
            append(areaTimingState(area))
            append(" and shaped most strongly by ")
            append(spouseNature.take(4).joinToString())
            append(". ")
            append(narrative.mediumTerm)
        }.trim()

        return MarriageAnalysis(
            seventhLord = lord,
            seventhLordHouse = lordPos?.house ?: 7,
            seventhLordDignity = dignity,
            venusPosition = venusPos,
            venusStrength = venusStrength,
            venusAvastha = venusAvastha,
            d9Ascendant = d9.ascendantSign,
            d9SeventhLord = getRelativeHouseLord(d9.ascendantSign, 7),
            seventhHouseBindus = seventhHouseBindus,
            marriageYogas = yogas.filter { it.category in setOf(YogaCategory.SPECIAL_YOGA, YogaCategory.CHANDRA_YOGA) },
            marriageTiming = timing,
            spouseNature = spouseNature.joinToString(),
            spouseNatureNe = spouseNature.joinToString(),
            relationshipStrength = mapNetStrength(area.netScore),
            summaryEn = summary,
            summaryNe = summary
        )
    }

    private fun analyzeHealth(
        chart: VedicChart,
        avasthas: AvasthaCalculator.AvasthaAnalysis,
        sav: Map<ZodiacSign, Int>,
        yogas: List<Yoga>,
        report: CanonicalInferenceReport
    ): HealthAnalysis {
        val asc = VedicAstrologyUtils.getAscendantSign(chart)
        val lagnaLord = asc.ruler
        val lagnaPos = chart.planetPositions.find { it.planet == lagnaLord }
        val lagnaDignity = lagnaPos?.let { getDignity(it) } ?: PlanetaryDignity.NEUTRAL_SIGN
        val sixthLord = VedicAstrologyUtils.getHouseLord(chart, 6)
        val eighthLord = VedicAstrologyUtils.getHouseLord(chart, 8)
        val sixthHouseBindus = sav[VedicAstrologyUtils.getHouseSign(chart, 6)] ?: 0
        val eighthHouseBindus = sav[VedicAstrologyUtils.getHouseSign(chart, 8)] ?: 0
        val lagnaLordAvastha = avasthas.planetaryAvasthas.find { it.planet == lagnaLord }
        val area = requireArea(report, LifeArea.HEALTH)
        val narrative = requireNarrative(report, LifeArea.HEALTH)
        val concerns = buildHealthConcerns(chart)
        val strength = mapNetStrength(area.netScore)
        val constitution = when {
            area.promiseScore >= 2.5 && area.resistanceScore <= 1.2 -> ConstitutionType.STRONG
            area.resistanceScore >= 2.8 -> ConstitutionType.SENSITIVE
            else -> ConstitutionType.MODERATE
        }
        val longevity = when {
            eighthHouseBindus >= 30 && strength.value >= StrengthLevel.STRONG.value -> LongevityIndicator.LONG
            area.resistanceScore >= 3.2 -> LongevityIndicator.REQUIRES_CARE
            else -> LongevityIndicator.MEDIUM
        }
        val summary = buildString {
            append(narrative.headline)
            append(' ')
            append("Health resilience is ")
            append(strength.displayName.lowercase())
            append(" with focus on ")
            append(concerns.joinToString())
            append(". ")
            append(narrative.advice)
        }.trim()

        return HealthAnalysis(
            ascendantStrength = dignityToStrength(lagnaDignity),
            sixthLord = sixthLord,
            eighthLord = eighthLord,
            lagnaLordAvastha = lagnaLordAvastha,
            sixthHouseBindus = sixthHouseBindus,
            eighthHouseBindus = eighthHouseBindus,
            healthYogas = yogas.filter { it.category == YogaCategory.NEGATIVE_YOGA },
            constitution = constitution,
            vulnerableAreas = getHealthAreasForSign(asc),
            longevityIndicator = longevity,
            healthConcerns = concerns,
            healthConcernsNe = concerns,
            summaryEn = summary,
            summaryNe = summary
        )
    }

    private fun analyzeWealth(
        chart: VedicChart,
        avasthas: AvasthaCalculator.AvasthaAnalysis,
        sav: Map<ZodiacSign, Int>,
        yogas: List<Yoga>,
        report: CanonicalInferenceReport
    ): WealthAnalysis {
        val secondLord = VedicAstrologyUtils.getHouseLord(chart, 2)
        val eleventhLord = VedicAstrologyUtils.getHouseLord(chart, 11)
        val secondStrength = dignityToStrength(chart.planetPositions.find { it.planet == secondLord }?.let { getDignity(it) } ?: PlanetaryDignity.NEUTRAL_SIGN)
        val eleventhStrength = dignityToStrength(chart.planetPositions.find { it.planet == eleventhLord }?.let { getDignity(it) } ?: PlanetaryDignity.NEUTRAL_SIGN)
        val jupiterStrength = dignityToStrength(chart.planetPositions.find { it.planet == Planet.JUPITER }?.let { getDignity(it) } ?: PlanetaryDignity.NEUTRAL_SIGN)
        val jupiterAvastha = avasthas.planetaryAvasthas.find { it.planet == Planet.JUPITER }
        val secondHouseBindus = sav[VedicAstrologyUtils.getHouseSign(chart, 2)] ?: 0
        val eleventhHouseBindus = sav[VedicAstrologyUtils.getHouseSign(chart, 11)] ?: 0
        val wealthYogas = yogas.filter { it.category == YogaCategory.DHANA_YOGA }
        val area = requireArea(report, LifeArea.FINANCE)
        val narrative = requireNarrative(report, LifeArea.FINANCE)
        val primarySources = buildWealthSubdomains(chart, report)
        val summary = buildString {
            append(narrative.headline)
            append(' ')
            append("Money themes split into ")
            append(primarySources.take(5).joinToString())
            append(". ")
            append("The promise is ")
            append(area.promiseLevel.name.lowercase().replace('_', ' '))
            append(" but resistance remains ")
            append(area.resistanceLevel.name.lowercase().replace('_', ' '))
            append(". ")
            append(narrative.longTerm)
        }.trim()

        return WealthAnalysis(
            secondLord = secondLord,
            secondLordStrength = secondStrength,
            eleventhLord = eleventhLord,
            eleventhLordStrength = eleventhStrength,
            jupiterStrength = jupiterStrength,
            jupiterAvastha = jupiterAvastha,
            secondHouseBindus = secondHouseBindus,
            eleventhHouseBindus = eleventhHouseBindus,
            dhanaYogaPresent = wealthYogas.isNotEmpty(),
            wealthYogas = wealthYogas,
            primarySources = primarySources,
            primarySourcesNe = primarySources,
            wealthPotential = mapNetStrength(area.netScore),
            summaryEn = summary,
            summaryNe = summary
        )
    }

    private fun analyzeEducation(
        chart: VedicChart,
        avasthas: AvasthaCalculator.AvasthaAnalysis,
        sav: Map<ZodiacSign, Int>,
        yogas: List<Yoga>,
        report: CanonicalInferenceReport
    ): EducationAnalysis {
        val fourthLord = VedicAstrologyUtils.getHouseLord(chart, 4)
        val fifthLord = VedicAstrologyUtils.getHouseLord(chart, 5)
        val mercuryStrength = dignityToStrength(chart.planetPositions.find { it.planet == Planet.MERCURY }?.let { getDignity(it) } ?: PlanetaryDignity.NEUTRAL_SIGN)
        val mercuryAvastha = avasthas.planetaryAvasthas.find { it.planet == Planet.MERCURY }
        val d24 = DivisionalChartCalculator.calculateChaturvimsamsa(chart)
        val fourthHouseBindus = sav[VedicAstrologyUtils.getHouseSign(chart, 4)] ?: 0
        val fifthHouseBindus = sav[VedicAstrologyUtils.getHouseSign(chart, 5)] ?: 0
        val area = requireArea(report, LifeArea.EDUCATION)
        val narrative = requireNarrative(report, LifeArea.EDUCATION)
        val favorableSubjects = buildEducationSubdomains(chart, report)
        val jupiterAspect = chart.planetPositions.any { it.planet == Planet.JUPITER && aspectsHouse(it, 4, chart) }
        val summary = buildString {
            append(narrative.headline)
            append(' ')
            append("Learning style is strongest in ")
            append(favorableSubjects.take(5).joinToString())
            append(". ")
            append(narrative.shortTerm)
        }.trim()

        return EducationAnalysis(
            fourthLord = fourthLord,
            fifthLord = fifthLord,
            mercuryStrength = mercuryStrength,
            mercuryAvastha = mercuryAvastha,
            fourthHouseBindus = fourthHouseBindus,
            fifthHouseBindus = fifthHouseBindus,
            d24Ascendant = d24.ascendantSign,
            educationYogas = yogas.filter { it.category in setOf(YogaCategory.CHANDRA_YOGA, YogaCategory.SPECIAL_YOGA) },
            jupiterAspectOnEducation = jupiterAspect,
            favorableSubjects = favorableSubjects,
            favorableSubjectsNe = favorableSubjects,
            academicPotential = mapNetStrength(area.netScore),
            summaryEn = summary,
            summaryNe = summary
        )
    }

    private fun analyzeSpirituality(
        chart: VedicChart,
        avasthas: AvasthaCalculator.AvasthaAnalysis,
        sav: Map<ZodiacSign, Int>,
        yogas: List<Yoga>,
        report: CanonicalInferenceReport
    ): SpiritualAnalysis {
        val ninthLord = VedicAstrologyUtils.getHouseLord(chart, 9)
        val twelfthLord = VedicAstrologyUtils.getHouseLord(chart, 12)
        val ketuPosition = chart.planetPositions.find { it.planet == Planet.KETU }
        val ninthHouseBindus = sav[VedicAstrologyUtils.getHouseSign(chart, 9)] ?: 0
        val area = requireArea(report, LifeArea.SPIRITUAL)
        val narrative = requireNarrative(report, LifeArea.SPIRITUAL)
        val practices = buildSpiritualPractices(chart, report)
        val jupiterStrength = mapNetStrength((area.promiseScore * 2.0) - area.resistanceScore)
        val summary = buildString {
            append(narrative.headline)
            append(' ')
            append("Practice is best anchored through ")
            append(practices.take(4).joinToString())
            append(". ")
            append(narrative.longTerm)
        }.trim()

        return SpiritualAnalysis(
            ninthLord = ninthLord,
            twelfthLord = twelfthLord,
            ketuPosition = ketuPosition,
            jupiterStrength = jupiterStrength,
            ninthHouseBindus = ninthHouseBindus,
            spiritualYogas = yogas.filter { it.category == YogaCategory.SPECIAL_YOGA },
            spiritualInclination = mapNetStrength(area.netScore),
            recommendedPractices = practices,
            recommendedPracticesNe = practices,
            summaryEn = summary,
            summaryNe = summary
        )
    }

    private fun getAscendantTrait(sign: ZodiacSign): StringKeyNative = when (sign) {
        ZodiacSign.ARIES -> StringKeyNative.CHAR_ARIES_ASC
        ZodiacSign.TAURUS -> StringKeyNative.CHAR_TAURUS_ASC
        ZodiacSign.GEMINI -> StringKeyNative.CHAR_GEMINI_ASC
        ZodiacSign.CANCER -> StringKeyNative.CHAR_CANCER_ASC
        ZodiacSign.LEO -> StringKeyNative.CHAR_LEO_ASC
        ZodiacSign.VIRGO -> StringKeyNative.CHAR_VIRGO_ASC
        ZodiacSign.LIBRA -> StringKeyNative.CHAR_LIBRA_ASC
        ZodiacSign.SCORPIO -> StringKeyNative.CHAR_SCORPIO_ASC
        ZodiacSign.SAGITTARIUS -> StringKeyNative.CHAR_SAGITTARIUS_ASC
        ZodiacSign.CAPRICORN -> StringKeyNative.CHAR_CAPRICORN_ASC
        ZodiacSign.AQUARIUS -> StringKeyNative.CHAR_AQUARIUS_ASC
        ZodiacSign.PISCES -> StringKeyNative.CHAR_PISCES_ASC
    }

    private fun getMoonSignTrait(sign: ZodiacSign): StringKeyNative = when (sign) {
        ZodiacSign.ARIES -> StringKeyNative.MOON_ARIES
        ZodiacSign.TAURUS -> StringKeyNative.MOON_TAURUS
        ZodiacSign.GEMINI -> StringKeyNative.MOON_GEMINI
        ZodiacSign.CANCER -> StringKeyNative.MOON_CANCER
        ZodiacSign.LEO -> StringKeyNative.MOON_LEO
        ZodiacSign.VIRGO -> StringKeyNative.MOON_VIRGO
        ZodiacSign.LIBRA -> StringKeyNative.MOON_LIBRA
        ZodiacSign.SCORPIO -> StringKeyNative.MOON_SCORPIO
        ZodiacSign.SAGITTARIUS -> StringKeyNative.MOON_SAGITTARIUS
        ZodiacSign.CAPRICORN -> StringKeyNative.MOON_CAPRICORN
        ZodiacSign.AQUARIUS -> StringKeyNative.MOON_AQUARIUS
        ZodiacSign.PISCES -> StringKeyNative.MOON_PISCES
    }

    private fun calculateDominantElement(chart: VedicChart): Element =
        chart.planetPositions.groupBy { getSignElement(it.sign) }.maxByOrNull { it.value.size }?.key ?: Element.FIRE

    private fun calculateDominantModality(chart: VedicChart): Modality =
        chart.planetPositions.groupBy { getSignModality(it.sign) }.maxByOrNull { it.value.size }?.key ?: Modality.CARDINAL

    private fun buildTemperamentProfile(
        chart: VedicChart,
        avasthas: AvasthaCalculator.AvasthaAnalysis,
        report: CanonicalInferenceReport
    ): TemperamentProfile {
        val mercury = chart.planetPositions.find { it.planet == Planet.MERCURY }
        val moon = chart.planetPositions.find { it.planet == Planet.MOON }
        val saturn = chart.planetPositions.find { it.planet == Planet.SATURN }
        val venus = chart.planetPositions.find { it.planet == Planet.VENUS }
        val mars = chart.planetPositions.find { it.planet == Planet.MARS }
        val ketu = chart.planetPositions.find { it.planet == Planet.KETU }
        val lagnaLord = VedicAstrologyUtils.getAscendantSign(chart).ruler
        val lagnaAvastha = avasthas.planetaryAvasthas.find { it.planet == lagnaLord }

        return TemperamentProfile(
            cognitiveStyle = when {
                mercury != null && mercury.sign in listOf(ZodiacSign.GEMINI, ZodiacSign.VIRGO, ZodiacSign.AQUARIUS) -> "Processes life through pattern recognition, fast comparison, and context switching; meaning comes from linking signals rather than following one rigid narrative."
                saturn != null && saturn.house in listOf(1, 3, 10) -> "Processes life slowly and structurally; prefers tested frameworks, sequenced effort, and decisions that age well."
                else -> "Balances intuition with analysis; understanding deepens when experience is reviewed, named, and integrated rather than reacted to immediately."
            },
            emotionalRegulationPattern = when {
                moon != null && moon.sign in listOf(ZodiacSign.CANCER, ZodiacSign.TAURUS, ZodiacSign.PISCES) -> "Emotion is absorbent and memory-based; safety improves when routines, sleep, and trusted emotional anchors stay stable."
                moon != null && moon.sign in listOf(ZodiacSign.ARIES, ZodiacSign.SCORPIO) -> "Emotion runs hot and fast; regulation depends on physical discharge, direct truth-telling, and not storing resentment in silence."
                else -> "Emotion is filtered through thought first; over-analysis can delay release, so feelings become clear only after distance or reflection."
            },
            dutyVsDesireConflict = when {
                saturn != null && venus != null && abs(saturn.longitude - venus.longitude) <= 45 -> "Duty and desire are tightly interlocked; pleasure is rarely clean unless responsibility has been honored first."
                report.judgments.currentPeriod.overallEnergy < 5.0 -> "Duty currently outweighs desire; progress comes from patient alignment rather than forcing fulfillment on exhausted cycles."
                else -> "Desire is healthy when given form; the chart rewards disciplined appetite, not suppression and not excess."
            },
            relationalAttachmentPattern = when {
                venus != null && venus.house in listOf(1, 5, 7) -> "Attaches through visible warmth, reciprocity, and responsiveness; closeness grows when affection is actively demonstrated."
                moon != null && moon.house == 8 -> "Attaches intensely and reads subtext quickly; emotional safety matters more than surface compatibility."
                else -> "Attachment is selective and trust-based; bonds deepen through consistency, practical loyalty, and room to breathe."
            },
            ambitionStyle = when {
                mars != null && mars.house in listOf(10, 11) -> "Ambition is execution-driven: prefers targets, pressure, measurable wins, and challenge-rich environments."
                saturn != null && saturn.house in listOf(10, 11) -> "Ambition is institutional: prefers durable status, mastery, and authority earned through repetition and credibility."
                else -> "Ambition is adaptive: success comes from combining timing, skill growth, and strategic positioning rather than brute force alone."
            },
            spiritualOrientation = when {
                ketu != null && ketu.house in listOf(9, 12) -> "Spiritual growth happens through subtraction, retreat, and seeing through patterns that no longer carry soul weight."
                lagnaAvastha != null && lagnaAvastha.effectiveStrength >= 70 -> "Spirituality matures through conscious self-discipline and alignment between conduct, purpose, and inner witness."
                else -> "Spiritual growth is practical before mystical; insight develops when life experience is metabolized into values, service, and discernment."
            }
        )
    }

    private fun buildContradictions(report: CanonicalInferenceReport): List<ContradictionTheme> {
        val contradictions = mutableListOf<ContradictionTheme>()
        report.judgments.areas.forEach { area ->
            if (area.promiseScore >= 2.7 && area.resistanceScore >= 2.2) {
                contradictions += ContradictionTheme(
                    title = when (area.area) {
                        LifeArea.CAREER -> "Success with cost"
                        LifeArea.RELATIONSHIPS -> "Connection with delay"
                        LifeArea.FINANCE -> "Wealth with instability"
                        LifeArea.SPIRITUAL -> "Growth through loss"
                        else -> "Support mixed with friction"
                    },
                    description = "${area.area.name.lowercase().replaceFirstChar { it.uppercase() }} shows real promise, but the chart demands maturity, pacing, or sacrifice before results stabilize.",
                    strength = mapNetStrength(area.netScore)
                )
            }
        }
        if (contradictions.isEmpty()) {
            report.judgments.areas.maxByOrNull { it.resistanceScore }?.let { hardest ->
                contradictions += ContradictionTheme(
                    title = "Pressure point",
                    description = "${hardest.area.name.lowercase().replaceFirstChar { it.uppercase() }} is where growth currently asks for more realism than optimism.",
                    strength = mapNetStrength(hardest.netScore)
                )
            }
        }
        return contradictions.take(4)
    }

    private fun buildPatternEchoes(report: CanonicalInferenceReport): List<PatternEcho> {
        val echoes = mutableListOf<PatternEcho>()
        val activeArea = report.judgments.areas.maxByOrNull { it.activationScore }
        activeArea?.let { area ->
            val repeatingWindows = report.judgments.timing.favorableWindows.filter { area.area in it.focusAreas }.take(2)
            val repeatedIn = buildList {
                add("current dasha")
                if (report.judgments.currentPeriod.transitActivations.isNotEmpty()) add("live transits")
                repeatingWindows.forEach { add("timing window ${it.startDate} to ${it.endDate}") }
            }
            echoes += PatternEcho(
                theme = "${area.area.name.lowercase().replaceFirstChar { it.uppercase() }} keeps repeating as a live karmic theme",
                repeatedIn = repeatedIn,
                interpretation = "This area is not random background noise; it is being reinforced across timing, activation, and corroborating signals."
            )
        }
        report.judgments.karmicPatterns.take(2).forEach { pattern ->
            echoes += PatternEcho(
                theme = pattern.name,
                repeatedIn = listOf("overview", "karmic pattern layer", "area narratives"),
                interpretation = pattern.summary
            )
        }
        return echoes.distinctBy { it.theme }.take(4)
    }

    private fun buildLifeRoadmap(
        report: CanonicalInferenceReport,
        contradictions: List<ContradictionTheme>,
        echoes: List<PatternEcho>
    ): LifeRoadmap {
        val bestArea = report.judgments.areas.maxByOrNull { it.netScore }
        val hardestArea = report.judgments.areas.maxByOrNull { it.resistanceScore }
        val nextRipening = report.judgments.timing.favorableWindows.firstOrNull()
        return LifeRoadmap(
            corePattern = report.narratives.overview.lifeTheme,
            recurringObstacle = contradictions.firstOrNull()?.description ?: hardestArea?.let { "${it.area.name.lowercase().replaceFirstChar { ch -> ch.uppercase() }} repeats as a training ground for patience and clearer structure." } ?: "Timing and consistency matter more than force.",
            growthMechanism = report.narratives.overview.spiritualPath,
            currentTiming = report.narratives.currentPeriod.dashaEffect,
            leanInto = bestArea?.let { area ->
                report.narratives.areas.firstOrNull { it.area == area.area }?.advice
            } ?: "Lean into what is already showing repeated support rather than chasing every possibility at once.",
            stopRepeating = hardestArea?.let { "Stop repeating the shadow pattern of ${it.area.name.lowercase()} by reacting before structure, boundaries, or clarity are in place." }
                ?: "Stop rehearsing old fear loops when the chart is asking for a better process instead.",
            ripeningNext = nextRipening?.let { "${it.summary} (${it.startDate} to ${it.endDate})" }
                ?: echoes.firstOrNull()?.interpretation
                ?: "The next ripening phase depends on the current dasha becoming more coherent through conscious alignment."
        )
    }

    private fun buildPrecisionRemedyPlan(
        chart: VedicChart,
        report: CanonicalInferenceReport
    ): PrecisionRemedyPlan {
        val analyses = report.remedies.planetaryAnalyses
        val weakest = analyses.sortedByDescending { it.strengthScore }.takeLast(3)
        val focus = mutableListOf<RemedyMechanismInsight>()

        if (weakest.any { it.planet == Planet.MOON || it.housePosition in listOf(4, 8) }) {
            focus += RemedyMechanismInsight(
                mechanism = RemedyMechanism.STABILIZE_MIND,
                focus = "Moon / emotional body",
                recommendations = report.remedies.prioritizedRemedies
                    .filter { it.planet == Planet.MOON || it.category.name in setOf("MANTRA", "LIFESTYLE") }
                    .take(3)
                    .map { it.title }
            )
        }
        if (weakest.any { it.planet == Planet.SATURN || it.housePosition in listOf(6, 10) }) {
            focus += RemedyMechanismInsight(
                mechanism = RemedyMechanism.IMPROVE_DISCIPLINE,
                focus = "Saturn / consistency / nervous load",
                recommendations = report.remedies.prioritizedRemedies
                    .filter { it.planet == Planet.SATURN || it.priority == RemedyPriority.ESSENTIAL }
                    .take(3)
                    .map { it.title }
            )
        }
        if (weakest.any { VedicAstrologyUtils.isNaturalBenefic(it.planet) && it.needsRemedy }) {
            focus += RemedyMechanismInsight(
                mechanism = RemedyMechanism.STRENGTHEN_WEAK_BENEFIC,
                focus = "Weak benefic support",
                recommendations = report.remedies.prioritizedRemedies
                    .filter { it.planet in listOf(Planet.MOON, Planet.MERCURY, Planet.JUPITER, Planet.VENUS) }
                    .take(3)
                    .map { it.title }
            )
        }
        if (weakest.any { VedicAstrologyUtils.isNaturalMalefic(it.planet) && it.needsRemedy }) {
            focus += RemedyMechanismInsight(
                mechanism = RemedyMechanism.PACIFY_AFFLICTION,
                focus = "Hot or obstructive affliction",
                recommendations = report.remedies.prioritizedRemedies
                    .filter { it.planet in listOf(Planet.SUN, Planet.MARS, Planet.SATURN, Planet.RAHU, Planet.KETU) }
                    .take(3)
                    .map { it.title }
            )
        }

        val dominantElement = calculateDominantElement(chart)
        focus += RemedyMechanismInsight(
            mechanism = RemedyMechanism.REGULATE_ELEMENTAL_EXCESS,
            focus = when (dominantElement) {
                Element.FIRE -> "Reduce overheating, haste, and depletion"
                Element.AIR -> "Reduce scattering and nervous overactivity"
                Element.EARTH -> "Reduce rigidity and inertia"
                Element.WATER -> "Reduce emotional flooding and passivity"
            },
            recommendations = report.remedies.generalRecommendations.take(2)
        )
        focus += RemedyMechanismInsight(
            mechanism = RemedyMechanism.INCREASE_SATTVA,
            focus = "Raise clarity and coherence across all areas",
            recommendations = report.remedies.generalRecommendations.drop(2).take(2)
        )

        val normalized = focus
            .filter { it.recommendations.isNotEmpty() }
            .distinctBy { it.mechanism }
            .take(5)

        return PrecisionRemedyPlan(
            focusMechanisms = normalized,
            summary = normalized.joinToString(separator = " ") {
                "${it.mechanism.displayName}: ${it.focus}."
            }
        )
    }

    private fun identifyKeyStrengths(chart: VedicChart, report: CanonicalInferenceReport): List<TraitInfo> {
        val strengths = mutableListOf<TraitInfo>()
        val bestArea = report.judgments.areas.sortedByDescending { it.netScore }
        bestArea.take(3).forEach { area ->
            strengths += when (area.area) {
                LifeArea.CAREER -> TraitInfo(StringKeyNative.TRAIT_LEADERSHIP, mapNetStrength(area.netScore), VedicAstrologyUtils.getHouseLord(chart, 10))
                LifeArea.RELATIONSHIPS -> TraitInfo(StringKeyNative.TRAIT_DIPLOMACY, mapNetStrength(area.netScore), Planet.VENUS)
                LifeArea.FINANCE -> TraitInfo(StringKeyNative.TRAIT_PRACTICALITY, mapNetStrength(area.netScore), VedicAstrologyUtils.getHouseLord(chart, 2))
                LifeArea.EDUCATION -> TraitInfo(StringKeyNative.TRAIT_ANALYTICAL, mapNetStrength(area.netScore), Planet.MERCURY)
                LifeArea.SPIRITUAL -> TraitInfo(StringKeyNative.TRAIT_INTUITION, mapNetStrength(area.netScore), Planet.JUPITER)
                LifeArea.HEALTH -> TraitInfo(StringKeyNative.TRAIT_PATIENCE, mapNetStrength(area.netScore), Planet.SATURN)
                else -> TraitInfo(StringKeyNative.TRAIT_ADAPTABILITY, mapNetStrength(area.netScore), null)
            }
        }
        return strengths.distinctBy { it.trait }.take(5)
    }

    private fun identifyKeyChallenges(chart: VedicChart, report: CanonicalInferenceReport): List<TraitInfo> {
        val challenges = mutableListOf<TraitInfo>()
        report.judgments.areas.sortedByDescending { it.resistanceScore }.take(3).forEach { area ->
            challenges += when (area.area) {
                LifeArea.CAREER -> TraitInfo(StringKeyNative.CHALLENGE_RIGIDITY, mapNetStrength(area.resistanceScore - 1.0), VedicAstrologyUtils.getHouseLord(chart, 10))
                LifeArea.RELATIONSHIPS -> TraitInfo(StringKeyNative.CHALLENGE_OVERSENSITIVITY, mapNetStrength(area.resistanceScore - 1.0), Planet.VENUS)
                LifeArea.FINANCE -> TraitInfo(StringKeyNative.CHALLENGE_ANXIETY, mapNetStrength(area.resistanceScore - 1.0), VedicAstrologyUtils.getHouseLord(chart, 11))
                LifeArea.HEALTH -> TraitInfo(StringKeyNative.CHALLENGE_INTENSITY, mapNetStrength(area.resistanceScore - 1.0), Planet.MARS)
                else -> TraitInfo(StringKeyNative.CHALLENGE_RESTLESSNESS, mapNetStrength(area.resistanceScore - 1.0), null)
            }
        }
        if (challenges.isEmpty()) {
            challenges += TraitInfo(StringKeyNative.CHALLENGE_IMPULSIVENESS, StrengthLevel.MODERATE, null)
        }
        return challenges.distinctBy { it.trait }.take(5)
    }

    private fun buildCareerSubdomains(chart: VedicChart, report: CanonicalInferenceReport): List<String> {
        val list = mutableListOf<String>()
        val lord = VedicAstrologyUtils.getHouseLord(chart, 10)
        val lordPos = chart.planetPositions.find { it.planet == lord }
        val tenthPlanets = VedicAstrologyUtils.getPlanetsInHouse(chart, 10).map { it.planet }
        when (lord) {
            Planet.SUN -> list += listOf("institutional leadership", "public visibility", "administrative command")
            Planet.MOON -> list += listOf("public-facing support", "care ecosystems", "community work")
            Planet.MARS -> list += listOf("technical execution", "operations", "engineering / intervention work")
            Planet.MERCURY -> list += listOf("product / communication", "analysis", "commerce")
            Planet.JUPITER -> list += listOf("teaching / advising", "law / policy", "strategy")
            Planet.VENUS -> list += listOf("creative work", "design / aesthetics", "relationship-driven business")
            Planet.SATURN -> list += listOf("institutional work", "compliance / governance", "long-cycle systems")
            else -> {}
        }
        if (tenthPlanets.contains(Planet.RAHU)) list += "innovation / unconventional scale"
        if (tenthPlanets.contains(Planet.SATURN)) list += "large-organization responsibility"
        if (tenthPlanets.contains(Planet.JUPITER)) list += "teaching / mentoring authority"
        if (lordPos?.house in listOf(1, 5, 9, 10, 11)) list += "leadership with visibility"
        if (report.judgments.currentPeriod.activeLords.any { it == lord }) list += "currently activated through dasha"
        return list.distinct().take(6)
    }

    private fun buildRelationshipSubdomains(chart: VedicChart, report: CanonicalInferenceReport): List<String> {
        val list = mutableListOf<String>()
        val seventhLord = VedicAstrologyUtils.getHouseLord(chart, 7)
        val seventhLordPos = chart.planetPositions.find { it.planet == seventhLord }
        val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }
        if (venusPos?.house in listOf(1, 5, 7)) list += "attraction and visible chemistry"
        if (seventhLordPos?.house in listOf(1, 4, 7, 11)) list += "commitment and companionship"
        if (seventhLordPos?.house in listOf(6, 8, 12)) list += "karmic intensity with delay"
        if (report.judgments.currentPeriod.transitActivations.any { it.houseFromAscendant in listOf(1, 5, 7) }) list += "relationship themes actively triggered now"
        if (chart.planetPositions.any { it.planet == Planet.MOON && it.house in listOf(4, 8, 12) }) list += "emotional safety is central"
        list += when (seventhLord) {
            Planet.MARS -> "direct conflict style"
            Planet.MERCURY -> "verbal / analytical bonding"
            Planet.JUPITER -> "principle-led bonding"
            Planet.VENUS -> "romantic reciprocity"
            Planet.SATURN -> "slow-burn trust building"
            Planet.MOON -> "nurture-led attachment"
            Planet.SUN -> "respect and loyalty dynamics"
            else -> "unusual relational pacing"
        }
        return list.distinct().take(6)
    }

    private fun buildHealthConcerns(chart: VedicChart): List<String> {
        val concerns = mutableListOf<String>()
        val ascSign = VedicAstrologyUtils.getAscendantSign(chart)
        when (ascSign) {
            ZodiacSign.ARIES -> concerns += listOf("head / inflammation", "overexertion")
            ZodiacSign.TAURUS -> concerns += listOf("throat / thyroid", "retention and sluggishness")
            ZodiacSign.GEMINI -> concerns += listOf("nervous load", "respiratory sensitivity")
            ZodiacSign.CANCER -> concerns += listOf("digestion and emotional eating", "fluid imbalance")
            ZodiacSign.LEO -> concerns += listOf("heart vitality", "burnout from pressure")
            ZodiacSign.VIRGO -> concerns += listOf("gut / stress loop", "over-analysis")
            ZodiacSign.LIBRA -> concerns += listOf("kidneys / sugar balance", "relationship stress")
            ZodiacSign.SCORPIO -> concerns += listOf("reproductive elimination", "stored intensity")
            ZodiacSign.SAGITTARIUS -> concerns += listOf("hips / liver excess", "overextension")
            ZodiacSign.CAPRICORN -> concerns += listOf("bones / joints", "chronic depletion")
            ZodiacSign.AQUARIUS -> concerns += listOf("circulation", "irregular routines")
            ZodiacSign.PISCES -> concerns += listOf("sleep / boundaries", "escapist depletion")
        }
        if (chart.planetPositions.any { it.planet == Planet.SATURN && it.house in listOf(1, 6, 8) }) concerns += "slow recovery and stiffness"
        if (chart.planetPositions.any { it.planet == Planet.MARS && it.house in listOf(1, 6, 8) }) concerns += "heat / inflammation"
        return concerns.distinct().take(5)
    }

    private fun getHealthAreasForSign(sign: ZodiacSign): StringKeyNative = when (sign) {
        ZodiacSign.ARIES -> StringKeyNative.HEALTH_ARIES_AREAS
        ZodiacSign.TAURUS -> StringKeyNative.HEALTH_TAURUS_AREAS
        ZodiacSign.GEMINI -> StringKeyNative.HEALTH_GEMINI_AREAS
        ZodiacSign.CANCER -> StringKeyNative.HEALTH_CANCER_AREAS
        ZodiacSign.LEO -> StringKeyNative.HEALTH_LEO_AREAS
        ZodiacSign.VIRGO -> StringKeyNative.HEALTH_VIRGO_AREAS
        ZodiacSign.LIBRA -> StringKeyNative.HEALTH_LIBRA_AREAS
        ZodiacSign.SCORPIO -> StringKeyNative.HEALTH_SCORPIO_AREAS
        ZodiacSign.SAGITTARIUS -> StringKeyNative.HEALTH_SAGITTARIUS_AREAS
        ZodiacSign.CAPRICORN -> StringKeyNative.HEALTH_CAPRICORN_AREAS
        ZodiacSign.AQUARIUS -> StringKeyNative.HEALTH_AQUARIUS_AREAS
        ZodiacSign.PISCES -> StringKeyNative.HEALTH_PISCES_AREAS
    }

    private fun buildWealthSubdomains(chart: VedicChart, report: CanonicalInferenceReport): List<String> {
        val list = mutableListOf<String>()
        val secondLord = VedicAstrologyUtils.getHouseLord(chart, 2)
        val eleventhLord = VedicAstrologyUtils.getHouseLord(chart, 11)
        val secondPos = chart.planetPositions.find { it.planet == secondLord }
        val eleventhPos = chart.planetPositions.find { it.planet == eleventhLord }
        if (secondPos?.house in listOf(2, 10, 11)) list += "steady earnings"
        if (eleventhPos?.house in listOf(2, 9, 10, 11)) list += "network-driven gains"
        if (chart.planetPositions.any { it.planet == Planet.JUPITER && it.house in listOf(2, 5, 9, 11) }) list += "accumulation and advisory value"
        if (chart.planetPositions.any { it.planet == Planet.MERCURY && it.house in listOf(2, 5, 7, 11) }) list += "commercial liquidity"
        if (chart.planetPositions.any { it.planet == Planet.RAHU && it.house in listOf(2, 8, 11) }) list += "speculation / irregular spikes"
        if (report.judgments.areas.firstOrNull { it.area == LifeArea.FINANCE }?.resistanceScore ?: 0.0 > 2.5) list += "debt / cash-flow pressure must be managed"
        return list.distinct().take(6)
    }

    private fun buildEducationSubdomains(chart: VedicChart, report: CanonicalInferenceReport): List<String> {
        val list = mutableListOf<String>()
        val mercury = chart.planetPositions.find { it.planet == Planet.MERCURY }
        val jupiter = chart.planetPositions.find { it.planet == Planet.JUPITER }
        val fifthLord = VedicAstrologyUtils.getHouseLord(chart, 5)
        when {
            mercury?.sign in listOf(ZodiacSign.GEMINI, ZodiacSign.VIRGO, ZodiacSign.AQUARIUS) -> list += listOf("analytics", "languages", "product / systems learning")
            mercury?.house in listOf(3, 5, 10) -> list += listOf("communication", "technical subjects")
        }
        when {
            jupiter?.house in listOf(1, 5, 9) -> list += listOf("law / philosophy", "teaching", "ethics")
            fifthLord in listOf(Planet.VENUS, Planet.MOON) -> list += listOf("arts / psychology", "design or narrative disciplines")
            fifthLord == Planet.MARS -> list += listOf("engineering", "surgery / intervention logic")
            fifthLord == Planet.SATURN -> list += listOf("research", "statistics / structure-heavy fields")
        }
        if (report.judgments.currentPeriod.activeLords.any { it == Planet.MERCURY || it == Planet.JUPITER }) list += "currently favorable for skill consolidation"
        return list.distinct().take(6)
    }

    private fun buildSpiritualPractices(chart: VedicChart, report: CanonicalInferenceReport): List<String> {
        val list = mutableListOf<String>()
        val ninthLord = VedicAstrologyUtils.getHouseLord(chart, 9)
        val twelfthLord = VedicAstrologyUtils.getHouseLord(chart, 12)
        when (ninthLord) {
            Planet.JUPITER -> list += listOf("scriptural study", "mentor-based learning")
            Planet.MOON -> list += listOf("devotional practice", "pilgrimage and rhythm")
            Planet.SATURN -> list += listOf("disciplined austerity", "service and vow-based practice")
            Planet.MERCURY -> list += listOf("reflection / journaling", "mantra with study")
            else -> list += listOf("daily steady sadhana")
        }
        when (twelfthLord) {
            Planet.KETU, Planet.SATURN -> list += "silence / retreat"
            Planet.VENUS -> list += "bhakti / sacred beauty"
            Planet.MARS -> list += "heat-generating disciplined tapas"
            else -> {}
        }
        if (report.judgments.currentPeriod.activeLords.any { it == Planet.JUPITER || it == Planet.KETU }) list += "currently ripening through timing"
        return list.distinct().take(6)
    }

    private fun temperamentFragment(element: Element, modality: Modality, lagnaLord: Planet): String {
        return "${element.displayName.lowercase()} emphasis, ${modality.displayName.lowercase()}, and ${lagnaLord.displayName.lowercase()}-led self expression"
    }

    private fun mapNetStrength(score: Double): StrengthLevel = when {
        score >= 4.0 -> StrengthLevel.EXCELLENT
        score >= 1.5 -> StrengthLevel.STRONG
        score >= -1.0 -> StrengthLevel.MODERATE
        score >= -4.0 -> StrengthLevel.WEAK
        else -> StrengthLevel.AFFLICTED
    }

    private fun areaTimingState(area: AreaJudgment): String {
        return when {
            area.activationScore >= 2.5 && area.resistanceScore <= 1.5 -> "active and supported"
            area.activationScore >= 2.0 && area.resistanceScore >= 2.0 -> "active but blocked"
            area.promiseScore >= 2.5 && area.activationScore < 1.5 -> "promising but dormant"
            area.netScore > 0 -> "maturing through gradual activation"
            else -> "under correction and requiring patience"
        }
    }

    private fun requireArea(report: CanonicalInferenceReport, area: LifeArea): AreaJudgment {
        return report.judgments.areas.firstOrNull { it.area == area }
            ?: report.judgments.areas.first()
    }

    private fun requireNarrative(report: CanonicalInferenceReport, area: LifeArea): AreaNarrative {
        return report.narratives.areas.firstOrNull { it.area == area }
            ?: report.narratives.areas.first()
    }

    private fun getRelativeHouseLord(ascendantSign: ZodiacSign, house: Int): Planet {
        val signNumber = ((ascendantSign.number + house - 2) % 12) + 1
        return ZodiacSign.entries.first { it.number == signNumber }.ruler
    }
}
