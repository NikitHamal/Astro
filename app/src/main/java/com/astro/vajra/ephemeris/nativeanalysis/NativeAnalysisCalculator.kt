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
import com.astro.vajra.ephemeris.DivisionalChartType
import com.astro.vajra.ephemeris.VedicAstrologyUtils
import com.astro.vajra.ephemeris.inference.CanonicalInferenceEngine
import com.astro.vajra.ephemeris.inference.CanonicalInferenceReport
import com.astro.vajra.ephemeris.nativeanalysis.NativeAnalysisHelpers.dignityToStrength
import com.astro.vajra.ephemeris.nativeanalysis.NativeAnalysisHelpers.getDignity
import com.astro.vajra.ephemeris.nativeanalysis.NativeAnalysisHelpers.getSignElement
import com.astro.vajra.ephemeris.nativeanalysis.NativeAnalysisHelpers.getSignModality
import com.astro.vajra.ephemeris.yoga.Yoga
import com.astro.vajra.ephemeris.yoga.YogaCategory
import java.util.Locale
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

object NativeAnalysisCalculator {

    fun analyzeNative(
        chart: VedicChart,
        context: Context? = null,
        language: Language = Language.ENGLISH
    ): NativeAnalysisResult {
        val avasthas = AvasthaCalculator.analyzeAvasthas(chart, language)
        val avasthaByPlanet = avasthas.planetaryAvasthas.associateBy { it.planet }
        val ashtakavarga = AshtakavargaCalculator.calculateAshtakavarga(chart)
        val sav = ashtakavarga.sarvashtakavarga.binduMatrix
        val yogas = com.astro.vajra.ephemeris.YogaCalculator.calculateYogas(chart).allYogas
        val dashaTimeline = DashaCalculator.calculateDashaTimeline(chart)
        val inferenceReport = context?.let {
            runCatching { CanonicalInferenceEngine.analyze(it, chart, language) }.getOrNull()
        }
        val positionsByPlanet = chart.planetPositions.associateBy { it.planet }
        val styleProfile = buildNarrativeStyleProfile(chart, avasthaByPlanet, inferenceReport)

        val character = analyzeCharacter(chart, avasthaByPlanet, sav, yogas, styleProfile, inferenceReport)
        val career = analyzeCareer(chart, avasthaByPlanet, sav, yogas, styleProfile, inferenceReport, dashaTimeline)
        val marriage = analyzeMarriage(chart, avasthaByPlanet, sav, yogas, styleProfile, inferenceReport, dashaTimeline)
        val health = analyzeHealth(chart, avasthaByPlanet, sav, yogas, styleProfile, inferenceReport)
        val wealth = analyzeWealth(chart, avasthaByPlanet, sav, yogas, styleProfile, inferenceReport, dashaTimeline)
        val education = analyzeEducation(chart, avasthaByPlanet, sav, yogas, styleProfile, inferenceReport)
        val spiritual = analyzeSpirituality(chart, avasthaByPlanet, sav, yogas, styleProfile, inferenceReport)

        val contradictions = buildContradictions(career, marriage, wealth, spiritual, inferenceReport)
        val temporalPatterns = buildTemporalPatterns(chart, dashaTimeline, inferenceReport)
        val karmicDebt = buildKarmicDebtProfile(chart, positionsByPlanet, avasthaByPlanet)
        val planetRegulation = buildPlanetRegulation(chart, avasthaByPlanet)
        val remedyPlan = buildRemedyPlan(chart, character, health, wealth, karmicDebt, planetRegulation)
        val evidenceHighlights = buildEvidenceHighlights(inferenceReport, temporalPatterns)
        val whatNotToForceNow = buildWhatNotToForceNow(inferenceReport, contradictions, planetRegulation)
        val roadmap = buildRoadmap(
            styleProfile = styleProfile,
            character = character,
            career = career,
            marriage = marriage,
            wealth = wealth,
            spiritual = spiritual,
            temporalPatterns = temporalPatterns,
            contradictions = contradictions,
            inferenceReport = inferenceReport,
            whatNotToForceNow = whatNotToForceNow
        )
        val houseLordAgendaMatrix = buildHouseLordAgendaMatrix(inferenceReport)
        val careerFitProfile = buildCareerFitProfile(career, styleProfile)

        val keyStrengths = identifyKeyStrengths(chart, character, career, wealth, spiritual)
        val keyChallenges = identifyKeyChallenges(chart, contradictions, karmicDebt, planetRegulation)
        val areaStrengths = listOf(
            character.personalityStrength.value,
            career.careerStrength.value,
            marriage.relationshipStrength.value,
            health.ascendantStrength.value,
            wealth.wealthPotential.value,
            education.academicPotential.value,
            spiritual.spiritualInclination.value
        )
        val reportBias = inferenceReport?.judgments?.overview?.overallPathScore?.let { ((it + 6.0) / 12.0) * 100.0 } ?: 0.0
        val overallScore = ((areaStrengths.average() * 18.0) + (reportBias * 0.1) + temporalPatterns.take(3).sumOf { it.strength } * 0.1)
            .coerceIn(0.0, 100.0)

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
            temporalPatterns = temporalPatterns,
            evidenceHighlights = evidenceHighlights,
            contradictions = contradictions,
            styleProfile = styleProfile,
            karmicDebt = karmicDebt,
            planetRegulation = planetRegulation,
            roadmap = roadmap,
            remedyPlan = remedyPlan,
            whatNotToForceNow = whatNotToForceNow,
            houseLordAgendaMatrix = houseLordAgendaMatrix,
            careerFitProfile = careerFitProfile
        )
    }

    private fun analyzeCharacter(
        chart: VedicChart,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>,
        sav: Map<ZodiacSign, Int>,
        yogas: List<Yoga>,
        styleProfile: NarrativeStyleProfile,
        inferenceReport: CanonicalInferenceReport?
    ): CharacterAnalysis {
        val asc = VedicAstrologyUtils.getAscendantSign(chart)
        val moon = chart.planetPositions.firstOrNull { it.planet == Planet.MOON }
        val sun = chart.planetPositions.firstOrNull { it.planet == Planet.SUN }
        val lagnaLord = asc.ruler
        val lagnaLordPos = chart.planetPositions.firstOrNull { it.planet == lagnaLord }
        val lagnaLordAvastha = avasthaByPlanet[lagnaLord]
        val lagnaBindus = sav[VedicAstrologyUtils.getHouseSign(chart, 1)] ?: 0
        val personalityYogas = yogas
            .filter { yoga ->
                yoga.category in setOf(YogaCategory.RAJA_YOGA, YogaCategory.CHANDRA_YOGA, YogaCategory.NABHASA_YOGA, YogaCategory.SPECIAL_YOGA)
            }
            .sortedByDescending { it.strengthPercentage }
            .take(6)

        val lagnaLordStrength = lagnaLordPos?.let { planetScore(it, avasthaByPlanet[it.planet]) } ?: 50
        val moonStrength = moon?.let { planetScore(it, avasthaByPlanet[it.planet]) } ?: 50
        val sunStrength = sun?.let { planetScore(it, avasthaByPlanet[it.planet]) } ?: 50
        val personalityScore = ((lagnaLordStrength * 0.45) + (moonStrength * 0.35) + (sunStrength * 0.20) + lagnaBindus)
            .coerceIn(0.0, 100.0)
            .roundToInt()

        val temperamentProfile = buildTemperamentProfile(chart, styleProfile, avasthaByPlanet)
        val lifeTheme = inferenceReport?.narratives?.overview?.lifeTheme ?: styleProfile.toneDescription
        val summaryEn = dedupeNarrative(
            buildString {
                append(styleOpening(styleProfile))
                append("Identity is filtered through ${asc.displayName.lowercase(Locale.US)} lagna, so life is approached through ${signApproachPhrase(asc)}. ")
                moon?.let {
                    append("Emotionally, the Moon in ${it.sign.displayName} shows ${temperamentProfile.emotionalRegulation.lowercase(Locale.US)}. ")
                }
                lagnaLordPos?.let {
                    append("The lagna lord ${lagnaLord.displayName} in house ${it.house} makes self-development depend on ${houseTheme(it.house).lowercase(Locale.US)}. ")
                }
                append("The deeper pattern is ${lifeTheme.lowercase(Locale.US)}")
            }
        )
        val summaryNe = "लग्न, चन्द्र र सूर्यको संयोजनले तपाईंको व्यक्तित्वलाई स्पष्ट बनाउँछ। जीवनको मुख्य ढाँचा: $lifeTheme"

        return CharacterAnalysis(
            ascendantSign = asc,
            moonSign = moon?.sign ?: asc,
            sunSign = sun?.sign ?: asc,
            ascendantTrait = ascendantTraitKey(asc),
            moonTrait = moonTraitKey(moon?.sign ?: asc),
            nakshatraInfluence = buildNakshatraInfluence(moon, styleProfile),
            nakshatraInfluenceNe = "चन्द्र नक्षत्रले भावनात्मक ढाँचा, प्रतिक्रिया तरिका र जीवनप्रतिको अर्थ-बुझाइमा गहिरो प्रभाव दिन्छ।",
            lagnaLordAvastha = lagnaLordAvastha,
            lagnaBindus = lagnaBindus,
            personalityYogas = personalityYogas,
            personalityStrength = strengthFromScore(personalityScore),
            dominantElement = calculateDominantElement(chart),
            dominantModality = calculateDominantModality(chart),
            summaryEn = summaryEn,
            summaryNe = summaryNe,
            temperamentProfile = temperamentProfile
        )
    }

    private fun analyzeCareer(
        chart: VedicChart,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>,
        sav: Map<ZodiacSign, Int>,
        yogas: List<Yoga>,
        styleProfile: NarrativeStyleProfile,
        inferenceReport: CanonicalInferenceReport?,
        dashaTimeline: DashaCalculator.DashaTimeline
    ): CareerAnalysis {
        val areaScore = areaScore(inferenceReport, LifeArea.CAREER)
        val tenthLord = VedicAstrologyUtils.getHouseLord(chart, 10)
        val tenthLordPos = chart.planetPositions.firstOrNull { it.planet == tenthLord }
        val tenthHousePlanets = chart.planetPositions.filter { it.house == 10 }.map { it.planet }
        val d10 = DivisionalChartCalculator.calculateDasamsa(chart)
        val tenthHouseBindus = sav[VedicAstrologyUtils.getHouseSign(chart, 10)] ?: 0
        val careerYogas = yogas
            .filter { it.category in setOf(YogaCategory.RAJA_YOGA, YogaCategory.DHANA_YOGA, YogaCategory.SPECIAL_YOGA) }
            .sortedByDescending { it.strengthPercentage }
            .take(8)

        val subdomains = listOf(
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Institutional ladder", "संस्थागत उन्नति", listOf(10, 6), listOf(Planet.SATURN, Planet.SUN, tenthLord), "Stable ascent through hierarchy, compliance, and credibility."),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Entrepreneurship", "उद्यमशीलता", listOf(7, 3, 11), listOf(Planet.MARS, Planet.MERCURY, Planet.RAHU), "Independent momentum grows when initiative, risk appetite, and market responsiveness align."),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Technical systems", "प्राविधिक प्रणाली", listOf(6, 10), listOf(Planet.MERCURY, Planet.SATURN, Planet.RAHU), "Precision, debugging, engineering, data, and systems stewardship stand out."),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Teaching / advisory", "शिक्षण / परामर्श", listOf(5, 9, 10), listOf(Planet.JUPITER, Planet.MERCURY, Planet.SUN), "Knowledge transmission, mentoring, strategy, and interpretation are activated."),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Creative public work", "रचनात्मक सार्वजनिक कार्य", listOf(5, 10, 11), listOf(Planet.VENUS, Planet.MOON, Planet.SUN), "Visibility increases through aesthetics, storytelling, and audience resonance."),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Leadership", "नेतृत्व", listOf(10, 1, 9), listOf(Planet.SUN, Planet.MARS, Planet.JUPITER), "Authority grows when direction, conviction, and example-setting are owned cleanly."),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Invisible back-end work", "पर्दापछाडिको काम", listOf(6, 8, 12), listOf(Planet.SATURN, Planet.KETU, Planet.MERCURY), "Back-end execution, repair work, operational depth, and quiet mastery are strong themes.")
        ).sortedByDescending { it.score }

        val favorableFields = subdomains.take(4).map { it.nameEn }
        val favorableFieldsNe = subdomains.take(4).map { it.nameNe }
        val indicators = buildCareerIndicators(subdomains)
        val currentTiming = inferenceReport?.narratives?.currentPeriod?.dashaEffect ?: "Career results depend on whether 10th-house significators are active, blocked, or waiting for maturity."
        val summaryEn = dedupeNarrative(
            buildString {
                append(styleOpening(styleProfile))
                append("Career delivery depends on ${tenthLord.displayName} in house ${tenthLordPos?.house ?: 10}. ")
                append("The strongest lanes are ${subdomains.take(3).joinToString { it.nameEn.lowercase(Locale.US) }}. ")
                append("D10 reinforces ${d10.ascendantSign.displayName.lowercase(Locale.US)} themes, so work expression is not generic. ")
                append(currentTiming)
            }
        )
        val summaryNe = "क्यारियरको शक्ति दशमेश, दशम भाव, D10, र सक्रिय दशा/गोचरबाट आउँछ। अहिले सबैभन्दा बलियो मार्गहरू: ${favorableFieldsNe.joinToString()}।"

        return CareerAnalysis(
            tenthLord = tenthLord,
            tenthLordHouse = tenthLordPos?.house ?: 10,
            tenthLordDignity = tenthLordPos?.let { getDignity(it) } ?: PlanetaryDignity.NEUTRAL_SIGN,
            tenthHousePlanets = tenthHousePlanets,
            tenthLordAvastha = avasthaByPlanet[tenthLord],
            d10Ascendant = d10.ascendantSign,
            d10TenthLord = divisionalHouseLord(d10.ascendantSign, 10),
            tenthHouseBindus = tenthHouseBindus,
            careerYogas = careerYogas,
            careerIndicators = indicators,
            favorableFields = favorableFields,
            favorableFieldsNe = favorableFieldsNe,
            careerStrength = strengthFromScore(((areaScore * 0.7) + (tenthHouseBindus * 1.2)).roundToInt()),
            summaryEn = summaryEn,
            summaryNe = summaryNe,
            subdomains = subdomains
        )
    }

    private fun analyzeMarriage(
        chart: VedicChart,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>,
        sav: Map<ZodiacSign, Int>,
        yogas: List<Yoga>,
        styleProfile: NarrativeStyleProfile,
        inferenceReport: CanonicalInferenceReport?,
        dashaTimeline: DashaCalculator.DashaTimeline
    ): MarriageAnalysis {
        val areaScore = areaScore(inferenceReport, LifeArea.RELATIONSHIPS)
        val seventhLord = VedicAstrologyUtils.getHouseLord(chart, 7)
        val seventhLordPos = chart.planetPositions.firstOrNull { it.planet == seventhLord }
        val venusPosition = chart.planetPositions.firstOrNull { it.planet == Planet.VENUS }
        val d9 = DivisionalChartCalculator.calculateNavamsa(chart)
        val seventhHouseBindus = sav[VedicAstrologyUtils.getHouseSign(chart, 7)] ?: 0
        val subdomains = listOf(
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Attraction style", "आकर्षण शैली", listOf(5, 7), listOf(Planet.VENUS, Planet.MARS), "Attraction forms through chemistry, magnetism, and visible relational signals."),
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Pair-bonding style", "जोडी-बन्धन शैली", listOf(7, 2), listOf(seventhLord, Planet.MOON, Planet.VENUS), "Bonding quality depends on consistency, emotional attunement, and partnership duty."),
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Conflict style", "द्वन्द्व शैली", listOf(6, 7), listOf(Planet.MARS, Planet.SATURN, Planet.RAHU), "Conflict pattern shows how heat, delay, and provocation enter relationships."),
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Emotional safety", "भावनात्मक सुरक्षा", listOf(4, 7), listOf(Planet.MOON, Planet.VENUS), "Safety grows from responsiveness, containment, and emotional reliability."),
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Karmic pull", "कर्मिक तान", listOf(7, 8, 12), listOf(Planet.RAHU, Planet.KETU, Planet.SATURN), "Karmic pull measures compulsion, unfinished bonds, and transformative intensity."),
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Long-term viability", "दीर्घकालीन सम्भाव्यता", listOf(7, 2, 11), listOf(seventhLord, Planet.VENUS, Planet.JUPITER), "Viability depends on durability, values, and whether the chart can keep maturing love stable.")
        ).sortedByDescending { it.score }
        val marriageYogas = yogas
            .filter { it.category in setOf(YogaCategory.CHANDRA_YOGA, YogaCategory.SPECIAL_YOGA, YogaCategory.RAJA_YOGA) }
            .sortedByDescending { it.strengthPercentage }
            .take(6)
        val timing = determineMarriageTiming(chart, seventhLordPos, avasthaByPlanet, seventhHouseBindus)
        val spouseNature = buildSpouseNature(chart, seventhLordPos, venusPosition)
        val spouseNatureNe = "जीवनसाथीको स्वभाव ७औं भाव, शुक्र, र नवांशको पुष्टिबाट बनेको हुन्छ।"
        val summaryEn = dedupeNarrative(
            buildString {
                append(styleOpening(styleProfile))
                append("Relationship promise is not read in isolation: ${subdomains.first().summaryEn} ")
                append("The main tension axis is ${subdomains.firstOrNull { it.nameEn == "Conflict style" }?.summaryEn ?: "how heat and delay are managed"}. ")
                append("D9 shows whether attraction matures into dharmic partnership, and current timing ${if (areaScore >= 60) "supports ripening" else "asks for cleaner pacing"}. ")
            }
        )
        val summaryNe = "सम्बन्धको अर्थ ७औं भाव, शुक्र, नवांश, र सक्रिय दशाबाट बदलिन्छ। अहिले सम्बन्धलाई समय, धैर्य र स्पष्टता चाहिन्छ।"

        return MarriageAnalysis(
            seventhLord = seventhLord,
            seventhLordHouse = seventhLordPos?.house ?: 7,
            seventhLordDignity = seventhLordPos?.let { getDignity(it) } ?: PlanetaryDignity.NEUTRAL_SIGN,
            venusPosition = venusPosition,
            venusStrength = strengthFromScore(venusPosition?.let { planetScore(it, avasthaByPlanet[it.planet]) } ?: 50),
            venusAvastha = avasthaByPlanet[Planet.VENUS],
            d9Ascendant = d9.ascendantSign,
            d9SeventhLord = divisionalHouseLord(d9.ascendantSign, 7),
            seventhHouseBindus = seventhHouseBindus,
            marriageYogas = marriageYogas,
            marriageTiming = timing,
            spouseNature = spouseNature,
            spouseNatureNe = spouseNatureNe,
            relationshipStrength = strengthFromScore(((areaScore * 0.7) + (seventhHouseBindus * 1.1)).roundToInt()),
            summaryEn = summaryEn,
            summaryNe = summaryNe,
            subdomains = subdomains
        )
    }

    private fun analyzeHealth(
        chart: VedicChart,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>,
        sav: Map<ZodiacSign, Int>,
        yogas: List<Yoga>,
        styleProfile: NarrativeStyleProfile,
        inferenceReport: CanonicalInferenceReport?
    ): HealthAnalysis {
        val asc = VedicAstrologyUtils.getAscendantSign(chart)
        val lagnaLord = asc.ruler
        val lagnaLordPos = chart.planetPositions.firstOrNull { it.planet == lagnaLord }
        val sixthLord = VedicAstrologyUtils.getHouseLord(chart, 6)
        val eighthLord = VedicAstrologyUtils.getHouseLord(chart, 8)
        val sixthHouseBindus = sav[VedicAstrologyUtils.getHouseSign(chart, 6)] ?: 0
        val eighthHouseBindus = sav[VedicAstrologyUtils.getHouseSign(chart, 8)] ?: 0
        val healthAreaScore = areaScore(inferenceReport, LifeArea.HEALTH)
        val ascStrength = strengthFromScore(((lagnaLordPos?.let { planetScore(it, avasthaByPlanet[it.planet]) } ?: 50) + healthAreaScore.toInt()) / 2)
        val concerns = identifyHealthConcerns(chart, asc)
        val summaryEn = dedupeNarrative(
            buildString {
                append(styleOpening(styleProfile))
                append("Health resilience follows the lagna lord and the pressure on the 6th and 8th houses. ")
                append("The main body management theme is ${concerns.firstOrNull() ?: "regular regulation"}. ")
                append("This chart does better with rhythm, preventive discipline, and early correction than with pushing through strain.")
            }
        )
        val summaryNe = "स्वास्थ्यको आधार लग्न, षष्ठ, अष्टम, र लग्नेशको अवस्था हो। नियमित दिनचर्या, निवारक हेरचाह, र शरीरको संकेत समयमै बुझ्नु आवश्यक छ।"
        return HealthAnalysis(
            ascendantStrength = ascStrength,
            sixthLord = sixthLord,
            eighthLord = eighthLord,
            lagnaLordAvastha = avasthaByPlanet[lagnaLord],
            sixthHouseBindus = sixthHouseBindus,
            eighthHouseBindus = eighthHouseBindus,
            healthYogas = yogas.filter { it.category == YogaCategory.NEGATIVE_YOGA }.take(5),
            constitution = when (ascStrength) {
                StrengthLevel.EXCELLENT, StrengthLevel.STRONG -> ConstitutionType.STRONG
                StrengthLevel.MODERATE -> ConstitutionType.MODERATE
                else -> ConstitutionType.SENSITIVE
            },
            vulnerableAreas = getHealthAreasForSign(asc),
            longevityIndicator = when {
                ascStrength.value >= 4 && eighthHouseBindus >= 28 -> LongevityIndicator.LONG
                ascStrength.value <= 2 || eighthHouseBindus <= 22 -> LongevityIndicator.REQUIRES_CARE
                else -> LongevityIndicator.MEDIUM
            },
            healthConcerns = concerns,
            healthConcernsNe = concerns.map { "स्वास्थ्य ध्यान: $it" },
            summaryEn = summaryEn,
            summaryNe = summaryNe
        )
    }

    private fun analyzeWealth(
        chart: VedicChart,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>,
        sav: Map<ZodiacSign, Int>,
        yogas: List<Yoga>,
        styleProfile: NarrativeStyleProfile,
        inferenceReport: CanonicalInferenceReport?,
        dashaTimeline: DashaCalculator.DashaTimeline
    ): WealthAnalysis {
        val areaScore = areaScore(inferenceReport, LifeArea.FINANCE)
        val secondLord = VedicAstrologyUtils.getHouseLord(chart, 2)
        val eleventhLord = VedicAstrologyUtils.getHouseLord(chart, 11)
        val secondHouseBindus = sav[VedicAstrologyUtils.getHouseSign(chart, 2)] ?: 0
        val eleventhHouseBindus = sav[VedicAstrologyUtils.getHouseSign(chart, 11)] ?: 0
        val wealthYogas = yogas.filter { it.category == YogaCategory.DHANA_YOGA }.sortedByDescending { it.strengthPercentage }.take(8)
        val subdomains = listOf(
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Income generation", "आय सृजन", listOf(2, 11, 10), listOf(secondLord, eleventhLord, Planet.MERCURY), "Income depends on whether value creation and gains channels are active at the same time."),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Accumulation", "सञ्चय", listOf(2, 4, 11), listOf(Planet.JUPITER, Planet.SATURN, secondLord), "Accumulation reflects how much of what is earned can actually be retained."),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Liquidity", "तरलता", listOf(2, 3, 11), listOf(Planet.MOON, Planet.MERCURY), "Liquidity shows how quickly money can move and stabilize under pressure."),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Assets", "सम्पत्ति", listOf(4, 11), listOf(Planet.VENUS, Planet.MARS, Planet.JUPITER), "Assets grow through property, durable holdings, and value-preserving structures."),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Leverage / debt", "ऋण / लीभरेज", listOf(6, 8, 12), listOf(Planet.RAHU, Planet.SATURN, Planet.MARS), "Debt pressure is measured by how much force is being used to accelerate gain."),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Speculation", "सट्टा", listOf(5, 8, 11), listOf(Planet.MERCURY, Planet.RAHU, Planet.JUPITER), "Speculation requires timing precision and clean risk discipline, not appetite alone."),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Family-resource karma", "पारिवारिक स्रोत कर्म", listOf(2, 4, 8), listOf(Planet.MOON, secondLord, Planet.SATURN), "Inherited resource pattern shows whether wealth is supported, burdened, or redistributed through family lines.")
        ).sortedByDescending { it.score }
        val currentTiming = inferenceReport?.judgments?.currentPeriod?.summary ?: "Wealth delivery is conditioned by dasha activation and transit triggers."
        val summaryEn = dedupeNarrative(
            buildString {
                append(styleOpening(styleProfile))
                append("Wealth is split here into earnings, retention, liquidity, assets, and debt pressure rather than flattened into one promise. ")
                append("The strongest channels are ${subdomains.take(3).joinToString { it.nameEn.lowercase(Locale.US) }}. ")
                append(currentTiming)
            }
        )
        val summaryNe = "धनलाई यहाँ एउटै स्कोरमा होइन, आय, सञ्चय, तरलता, सम्पत्ति, ऋण दबाब, र पारिवारिक स्रोतकर्ममा छुट्याएर हेर्ने गरिएको छ।"
        return WealthAnalysis(
            secondLord = secondLord,
            secondLordStrength = strengthFromScore(chart.planetPositions.firstOrNull { it.planet == secondLord }?.let { planetScore(it, avasthaByPlanet[it.planet]) } ?: 50),
            eleventhLord = eleventhLord,
            eleventhLordStrength = strengthFromScore(chart.planetPositions.firstOrNull { it.planet == eleventhLord }?.let { planetScore(it, avasthaByPlanet[it.planet]) } ?: 50),
            jupiterStrength = strengthFromScore(chart.planetPositions.firstOrNull { it.planet == Planet.JUPITER }?.let { planetScore(it, avasthaByPlanet[it.planet]) } ?: 50),
            jupiterAvastha = avasthaByPlanet[Planet.JUPITER],
            secondHouseBindus = secondHouseBindus,
            eleventhHouseBindus = eleventhHouseBindus,
            dhanaYogaPresent = wealthYogas.isNotEmpty(),
            wealthYogas = wealthYogas,
            primarySources = subdomains.take(4).map { it.nameEn },
            primarySourcesNe = subdomains.take(4).map { it.nameNe },
            wealthPotential = strengthFromScore(((areaScore * 0.6) + (secondHouseBindus + eleventhHouseBindus) * 1.0).roundToInt()),
            summaryEn = summaryEn,
            summaryNe = summaryNe,
            subdomains = subdomains
        )
    }

    private fun analyzeEducation(
        chart: VedicChart,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>,
        sav: Map<ZodiacSign, Int>,
        yogas: List<Yoga>,
        styleProfile: NarrativeStyleProfile,
        inferenceReport: CanonicalInferenceReport?
    ): EducationAnalysis {
        val fourthLord = VedicAstrologyUtils.getHouseLord(chart, 4)
        val fifthLord = VedicAstrologyUtils.getHouseLord(chart, 5)
        val d24 = DivisionalChartCalculator.calculateChaturvimsamsa(chart)
        val mercuryPos = chart.planetPositions.firstOrNull { it.planet == Planet.MERCURY }
        val mercuryStrengthScore = mercuryPos?.let { planetScore(it, avasthaByPlanet[it.planet]) } ?: 50
        val fourthBindus = sav[VedicAstrologyUtils.getHouseSign(chart, 4)] ?: 0
        val fifthBindus = sav[VedicAstrologyUtils.getHouseSign(chart, 5)] ?: 0
        val summaryEn = dedupeNarrative(
            buildString {
                append(styleOpening(styleProfile))
                append("Learning style depends on Mercury, the 4th and 5th lords, and D24 confirmation. ")
                append("This chart learns best through ${educationMode(chart)} rather than passive intake. ")
                append("When Mercury is active, knowledge becomes more usable and transmissible.")
            }
        )
        val summaryNe = "शिक्षाको शक्ति बुध, ४औं/५औं भाव, र D24 बाट पुष्ट हुन्छ। यो कुण्डलीले सक्रिय अभ्यास, संरचित अध्ययन, र प्रयोगात्मक सिकाइबाट धेरै लाभ लिन्छ।"
        return EducationAnalysis(
            fourthLord = fourthLord,
            fifthLord = fifthLord,
            mercuryStrength = strengthFromScore(mercuryStrengthScore),
            mercuryAvastha = avasthaByPlanet[Planet.MERCURY],
            fourthHouseBindus = fourthBindus,
            fifthHouseBindus = fifthBindus,
            d24Ascendant = d24.ascendantSign,
            educationYogas = yogas.filter { it.category in setOf(YogaCategory.CHANDRA_YOGA, YogaCategory.SPECIAL_YOGA) }.take(5),
            jupiterAspectOnEducation = chart.planetPositions.any { it.planet == Planet.JUPITER && VedicAstrologyUtils.aspectsHouse(it.planet, it.house, 5) },
            favorableSubjects = favorableSubjects(chart),
            favorableSubjectsNe = favorableSubjects(chart).map { "अनुकूल विषय: $it" },
            academicPotential = strengthFromScore(((mercuryStrengthScore + fourthBindus + fifthBindus) / 3.0).roundToInt()),
            summaryEn = summaryEn,
            summaryNe = summaryNe
        )
    }

    private fun analyzeSpirituality(
        chart: VedicChart,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>,
        sav: Map<ZodiacSign, Int>,
        yogas: List<Yoga>,
        styleProfile: NarrativeStyleProfile,
        inferenceReport: CanonicalInferenceReport?
    ): SpiritualAnalysis {
        val ninthLord = VedicAstrologyUtils.getHouseLord(chart, 9)
        val twelfthLord = VedicAstrologyUtils.getHouseLord(chart, 12)
        val ninthBindus = sav[VedicAstrologyUtils.getHouseSign(chart, 9)] ?: 0
        val ketuPosition = chart.planetPositions.firstOrNull { it.planet == Planet.KETU }
        val jupiterScore = chart.planetPositions.firstOrNull { it.planet == Planet.JUPITER }?.let { planetScore(it, avasthaByPlanet[it.planet]) } ?: 50
        val summaryEn = dedupeNarrative(
            buildString {
                append(styleOpening(styleProfile))
                append("Spirituality here is not escapist by default; it grows through ${houseTheme(chart.planetPositions.firstOrNull { it.planet == ninthLord }?.house ?: 9).lowercase(Locale.US)}. ")
                append("The stronger movement is toward ${if (jupiterScore >= 60) "meaning, guidance, and refinement" else "inner honesty, simplification, and karmic clearing"}. ")
                inferenceReport?.narratives?.overview?.spiritualPath?.let { append(it) }
            }
        )
        val summaryNe = "आध्यात्मिक मार्ग ९औं र १२औं भाव, बृहस्पति, र केतुबाट प्रकट हुन्छ। यो कुण्डलीमा आध्यात्मिक प्रगति अनुभव, शुद्धीकरण, र अर्थको खोजमार्फत आउँछ।"
        return SpiritualAnalysis(
            ninthLord = ninthLord,
            twelfthLord = twelfthLord,
            ketuPosition = ketuPosition,
            jupiterStrength = strengthFromScore(jupiterScore),
            ninthHouseBindus = ninthBindus,
            spiritualYogas = yogas.filter { it.category == YogaCategory.SPECIAL_YOGA }.take(6),
            spiritualInclination = strengthFromScore(((jupiterScore + ninthBindus + areaScore(inferenceReport, LifeArea.SPIRITUAL).toInt()) / 3.0).roundToInt()),
            recommendedPractices = spiritualPractices(chart, styleProfile),
            recommendedPracticesNe = spiritualPractices(chart, styleProfile).map { "अभ्यास: $it" },
            summaryEn = summaryEn,
            summaryNe = summaryNe
        )
    }

    private fun buildNarrativeStyleProfile(
        chart: VedicChart,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>,
        inferenceReport: CanonicalInferenceReport?
    ): NarrativeStyleProfile {
        val weighted = listOf(Planet.SATURN, Planet.VENUS, Planet.MERCURY, Planet.JUPITER, Planet.MARS, Planet.MOON)
            .associateWith { planet ->
                chart.planetPositions.firstOrNull { it.planet == planet }?.let { planetScore(it, avasthaByPlanet[planet]) } ?: 0
            }
        val dominant = weighted.maxByOrNull { it.value }?.key
        val (label, description) = when (dominant) {
            Planet.SATURN -> "Saturnine" to "Interpretation should sound sober, earned, precise, and consequence-aware."
            Planet.VENUS -> "Venusian" to "Interpretation should sound relational, aesthetic, value-aware, and emotionally resonant."
            Planet.MERCURY -> "Mercurial" to "Interpretation should sound analytical, adaptive, articulate, and pattern-seeking."
            Planet.JUPITER -> "Jovian" to "Interpretation should sound meaning-rich, integrative, principled, and guidance-oriented."
            Planet.MARS -> "Martian" to "Interpretation should sound direct, force-aware, candid, and action-oriented."
            Planet.MOON -> "Lunar" to "Interpretation should sound reflective, personal, emotionally tuned, and cyclical."
            else -> ("Balanced" to (inferenceReport?.narratives?.overview?.overallPath ?: "Interpretation stays practical and evidence-linked."))
        }
        return NarrativeStyleProfile(dominantPlanet = dominant, toneLabel = label, toneDescription = description)
    }

    private fun buildTemperamentProfile(
        chart: VedicChart,
        styleProfile: NarrativeStyleProfile,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>
    ): TemperamentProfile {
        val mercury = chart.planetPositions.firstOrNull { it.planet == Planet.MERCURY }
        val moon = chart.planetPositions.firstOrNull { it.planet == Planet.MOON }
        val saturn = chart.planetPositions.firstOrNull { it.planet == Planet.SATURN }
        val venus = chart.planetPositions.firstOrNull { it.planet == Planet.VENUS }
        val mars = chart.planetPositions.firstOrNull { it.planet == Planet.MARS }
        val jupiter = chart.planetPositions.firstOrNull { it.planet == Planet.JUPITER }

        return TemperamentProfile(
            cognitiveStyle = when {
                mercury == null -> "Meaning is formed more through lived pattern than analysis."
                mercury.sign in listOf(ZodiacSign.GEMINI, ZodiacSign.VIRGO, ZodiacSign.AQUARIUS) -> "Cognitive style is analytical, comparative, and systems-oriented."
                mercury.sign in listOf(ZodiacSign.CANCER, ZodiacSign.SCORPIO, ZodiacSign.PISCES) -> "Cognitive style is intuitive, layered, and emotionally contextual."
                else -> "Cognitive style blends practical reasoning with symbolic pattern recognition."
            },
            emotionalRegulation = when {
                moon == null -> "Emotional regulation is chart-dependent and situational."
                moon.sign in listOf(ZodiacSign.CANCER, ZodiacSign.TAURUS, ZodiacSign.PISCES) -> "Emotional regulation improves through softness, continuity, and trusted bonds."
                saturn != null && VedicAstrologyUtils.aspectsHouse(saturn.planet, saturn.house, moon.house) -> "Emotion is often held back, processed slowly, and released only after inner control is regained."
                mars != null && VedicAstrologyUtils.aspectsHouse(mars.planet, mars.house, moon.house) -> "Emotion tends to heat quickly and needs movement, naming, and decompression."
                else -> "Emotion is best regulated through rhythm, pacing, and clean boundaries."
            },
            dutyVsDesireConflict = when {
                saturn != null && venus != null && VedicAstrologyUtils.areNaturalEnemies(saturn.planet, venus.planet) -> "Duty and desire repeatedly negotiate with each other; pleasure cannot stay healthy without structure."
                saturn != null && mars != null -> "There is tension between urgency and obligation, so forced acceleration often creates fatigue or backlash."
                else -> "Duty and desire can cooperate when values are clarified before commitment."
            },
            relationalAttachmentPattern = when {
                moon?.sign in listOf(ZodiacSign.CANCER, ZodiacSign.PISCES) -> "Attachment seeks merging, reassurance, and emotional continuity."
                venus?.sign in listOf(ZodiacSign.LIBRA, ZodiacSign.TAURUS) -> "Attachment seeks steadiness, shared values, and reliable affection."
                saturn != null -> "Attachment matures slowly and tests trust through time, consistency, and responsibility."
                else -> "Attachment needs both autonomy and dependable emotional return."
            },
            ambitionStyle = when (styleProfile.dominantPlanet) {
                Planet.SATURN -> "Ambition is long-range, sober, and willing to build patiently through friction."
                Planet.VENUS -> "Ambition seeks beauty, quality, social ease, and human resonance."
                Planet.MERCURY -> "Ambition seeks relevance, agility, and intelligent positioning."
                Planet.MARS -> "Ambition seeks challenge, measurable progress, and direct conquest of obstacles."
                else -> "Ambition rises when work feels aligned with meaning and identity."
            },
            spiritualOrientation = when {
                jupiter != null && jupiter.house in listOf(9, 12) -> "Spiritual orientation is meaning-centered and grows through teachers, philosophy, and ethical expansion."
                chart.planetPositions.any { it.planet == Planet.KETU && it.house in listOf(8, 12) } -> "Spiritual orientation grows through detachment, karmic release, and inner simplification."
                else -> "Spiritual orientation grows through lived reflection rather than doctrine alone."
            },
            shadowExpression = shadowByStyle(styleProfile.dominantPlanet),
            integratedExpression = integratedByStyle(styleProfile.dominantPlanet)
        )
    }

    private fun buildTemporalPatterns(
        chart: VedicChart,
        dashaTimeline: DashaCalculator.DashaTimeline,
        inferenceReport: CanonicalInferenceReport?
    ): List<TemporalPattern> {
        val motifs = linkedMapOf<String, MutableList<String>>()
        val activeLords = dashaTimeline.getActiveDashaLords().take(3)
        activeLords.forEach { (level, planet) ->
            val pos = chart.planetPositions.firstOrNull { it.planet == planet }
            val motif = temporalMotifForPlanet(planet, pos?.house ?: 1)
            motifs.getOrPut(motif) { mutableListOf() } += level.name.lowercase(Locale.US)
                .replace('_', ' ')
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
        }
        inferenceReport?.judgments?.currentPeriod?.transitActivations?.take(4)?.forEach { activation ->
            val motif = temporalMotifForPlanet(activation.planet, activation.houseFromAscendant)
            motifs.getOrPut(motif) { mutableListOf() } += "Transit: house ${activation.houseFromAscendant}"
        }

        return motifs.entries
            .map { (motif, windows) ->
                TemporalPattern(
                    motif = motif,
                    supportingWindows = windows.distinct(),
                    strength = (windows.size * 22).coerceAtMost(95),
                    summary = "$motif repeats across ${windows.distinct().joinToString()} and is therefore not a one-off symbolic note."
                )
            }
            .sortedByDescending { it.strength }
            .take(8)
    }

    private fun buildContradictions(
        career: CareerAnalysis,
        marriage: MarriageAnalysis,
        wealth: WealthAnalysis,
        spiritual: SpiritualAnalysis,
        inferenceReport: CanonicalInferenceReport?
    ): List<ContradictionInsight> {
        val items = mutableListOf<ContradictionInsight>()
        if (career.careerStrength.value >= 4 && career.subdomains.any { it.nameEn == "Invisible back-end work" && it.score >= 65 } && career.subdomains.any { it.nameEn == "Leadership" && it.score >= 60 }) {
            items += ContradictionInsight(
                tension = "Success comes through visibility, but the engine of that success is quiet mastery and back-end burden.",
                growthPath = "Lead from earned substance; do not trade depth for optics.",
                severity = StrengthLevel.STRONG
            )
        }
        if (marriage.relationshipStrength.value >= 3 && marriage.subdomains.any { it.nameEn == "Karmic pull" && it.score >= 70 } && marriage.subdomains.any { it.nameEn == "Emotional safety" && it.score < 55 }) {
            items += ContradictionInsight(
                tension = "Attraction may be strong while safety and calm bonding lag behind.",
                growthPath = "Do not mistake karmic intensity for long-term suitability.",
                severity = StrengthLevel.STRONG
            )
        }
        if (wealth.wealthPotential.value >= 3 && wealth.subdomains.any { it.nameEn == "Income generation" && it.score >= 65 } && wealth.subdomains.any { it.nameEn == "Leverage / debt" && it.score >= 60 }) {
            items += ContradictionInsight(
                tension = "Wealth potential exists, but growth can come with debt pressure or unstable expansion.",
                growthPath = "Prefer durable gain over forced scale.",
                severity = StrengthLevel.MODERATE
            )
        }
        if (spiritual.spiritualInclination.value >= 4 && wealth.wealthPotential.value >= 3) {
            items += ContradictionInsight(
                tension = "Material growth and spiritual deepening both appear, but often through phases of loss, simplification, or revaluation.",
                growthPath = "Let meaning refine ambition rather than reject it.",
                severity = StrengthLevel.MODERATE
            )
        }
        inferenceReport?.judgments?.areas
            ?.filter { it.supportingEvidenceIds.isNotEmpty() && it.opposingEvidenceIds.isNotEmpty() }
            ?.take(3)
            ?.forEach { area ->
                items += ContradictionInsight(
                    tension = "${area.area.name.lowercase(Locale.US).replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }} shows both support and resistance in the current synthesis.",
                    growthPath = "Results improve when the chart's support is used without denying its cost structure.",
                    severity = if (area.resistanceScore > area.promiseScore) StrengthLevel.STRONG else StrengthLevel.MODERATE
                )
            }
        return items.distinctBy { it.tension }.take(6)
    }

    private fun buildKarmicDebtProfile(
        chart: VedicChart,
        positionsByPlanet: Map<Planet, PlanetPosition>,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>
    ): KarmicDebtProfile {
        val signatures = mutableListOf<String>()
        var index = 0
        chart.planetPositions.filter { it.planet in Planet.MAIN_PLANETS && it.house in listOf(6, 8, 12) }.forEach {
            signatures += "${it.planet.displayName} in house ${it.house}"
            index += 8
        }
        listOf(6, 8, 12).forEach { house ->
            val lord = VedicAstrologyUtils.getHouseLord(chart, house)
            val lordPos = positionsByPlanet[lord]
            if (lordPos != null && planetScore(lordPos, avasthaByPlanet[lord]) < 45) {
                signatures += "$house lord ${lord.displayName} is strained"
                index += 12
            }
        }
        val saturn = positionsByPlanet[Planet.SATURN]
        val moon = positionsByPlanet[Planet.MOON]
        if (saturn != null && moon != null && VedicAstrologyUtils.aspectsHouse(saturn.planet, saturn.house, moon.house)) {
            signatures += "Saturn pressures the Moon"
            index += 14
        }
        val rahu = positionsByPlanet[Planet.RAHU]
        val ketu = positionsByPlanet[Planet.KETU]
        if (rahu != null && rahu.house in listOf(1, 7, 8, 10)) {
            signatures += "Rahu in high-impact house ${rahu.house}"
            index += 10
        }
        if (ketu != null && ketu.house in listOf(8, 12)) {
            signatures += "Ketu in karmic release house ${ketu.house}"
            index += 8
        }
        val severity = strengthFromScore((index / 1.2).roundToInt())
        return KarmicDebtProfile(
            index = index.coerceIn(0, 100),
            severity = severity,
            signatures = signatures.distinct().take(8),
            summary = if (index >= 65) {
                "Repeated 6/8/12, nodal, Saturnian, or afflicted-lord signatures show a strong karmic debt pattern that asks for conscious repair rather than sensational fear."
            } else if (index >= 40) {
                "There are moderate karmic debt signatures: recurring friction, delay, or cleanup work becomes part of growth."
            } else {
                "Karmic debt signatures are present but not dominant; lessons are real, though not the whole story of the chart."
            }
        )
    }

    private fun buildPlanetRegulation(
        chart: VedicChart,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>
    ): List<PlanetRegulation> {
        return chart.planetPositions
            .filter { it.planet in Planet.MAIN_PLANETS }
            .map { pos ->
                val score = planetScore(pos, avasthaByPlanet[pos.planet])
                val overexpressed = score >= 72 && (VedicAstrologyUtils.isNaturalMalefic(pos.planet) || pos.house in listOf(1, 7, 10))
                PlanetRegulation(
                    planet = pos.planet,
                    score = score,
                    isOverexpressed = overexpressed,
                    risk = overexpressionRisk(pos.planet),
                    corrective = integratedByStyle(pos.planet)
                )
            }
            .filter { it.isOverexpressed }
            .sortedByDescending { it.score }
            .take(5)
    }

    private fun buildRemedyPlan(
        chart: VedicChart,
        character: CharacterAnalysis,
        health: HealthAnalysis,
        wealth: WealthAnalysis,
        karmicDebt: KarmicDebtProfile,
        planetRegulation: List<PlanetRegulation>
    ): List<RemedyMechanismPlan> {
        val plans = mutableListOf<RemedyMechanismPlan>()
        if (karmicDebt.index >= 50) {
            plans += RemedyMechanismPlan(
                intent = RemedyIntent.PACIFY_AFFLICTION,
                target = "6/8/12 and nodal pressure",
                reason = karmicDebt.summary,
                recommendations = listOf(
                    "Choose one repeated life leak and reduce it practically for 40 days.",
                    "Offer service, cleanup, or repayment where the chart shows backlog instead of chasing symbolic relief alone.",
                    "Keep remedies tied to the afflicted lord or house theme rather than using one-size-fits-all prescriptions."
                )
            )
        }
        if (character.temperamentProfile.emotionalRegulation.contains("held back") || health.ascendantStrength.value <= 2) {
            plans += RemedyMechanismPlan(
                intent = RemedyIntent.STABILIZE_MIND,
                target = "Moon / nervous regulation",
                reason = "The chart needs steadier emotional containment for timing and judgment to work cleanly.",
                recommendations = listOf(
                    "Use fixed sleep, food, and reflection rhythms before adding stronger ritual layers.",
                    "Favor cooling, repetitive, stabilizing practices over extreme intensity.",
                    "Reduce overstimulation during difficult Moon, Saturn, or Rahu periods."
                )
            )
        }
        if (planetRegulation.any { it.planet == Planet.SATURN }) {
            plans += RemedyMechanismPlan(
                intent = RemedyIntent.IMPROVE_DISCIPLINE,
                target = "Saturn overexpression",
                reason = "Strong Saturn works best when disciplined structure does not collapse into rigidity or despair.",
                recommendations = listOf(
                    "Turn duty into repeatable structure, not self-punishment.",
                    "Choose long-horizon commitments with measurable milestones.",
                    "Repair neglected responsibilities before adding new ambition."
                )
            )
        }
        if (wealth.subdomains.any { it.nameEn == "Leverage / debt" && it.score >= 60 }) {
            plans += RemedyMechanismPlan(
                intent = RemedyIntent.REGULATE_ELEMENTAL_EXCESS,
                target = "Rahu / Mars financial heat",
                reason = "The wealth pattern shows pressure from escalation, leverage, or over-forcing gain.",
                recommendations = listOf(
                    "Slow down speculation during stressed Rahu, Mars, or 8th-house periods.",
                    "Prefer liquidity buffers and debt clarity over impressive but brittle expansion.",
                    "Do not strengthen already overheating grahas without first regulating their expression."
                )
            )
        }
        plans += RemedyMechanismPlan(
            intent = RemedyIntent.INCREASE_SATTVA,
            target = "Overall chart coherence",
            reason = "Higher resonance comes when the chart's best qualities are lived consistently, not just interpreted.",
            recommendations = listOf(
                "Use truthfulness, clean routine, and purposeful restraint as baseline remedies.",
                "Anchor remedies to the actual mechanism: affliction, weakness, excess, mental instability, or ethical drift.",
                "Review what the active dasha wants matured this period before changing multiple practices at once."
            )
        )
        return plans.take(5)
    }

    private fun buildEvidenceHighlights(
        inferenceReport: CanonicalInferenceReport?,
        temporalPatterns: List<TemporalPattern>
    ): List<String> {
        val reportHighlights = inferenceReport?.evidenceGraph?.nodes
            ?.sortedByDescending { it.score.absoluteValue }
            ?.map { it.summary.trim() }
            ?.filter { it.isNotBlank() }
            ?.take(5)
            ?: emptyList()
        return (reportHighlights + temporalPatterns.take(3).map { it.summary })
            .map { it.replace("  ", " ").trim() }
            .distinct()
            .take(8)
    }

    private fun buildRoadmap(
        styleProfile: NarrativeStyleProfile,
        character: CharacterAnalysis,
        career: CareerAnalysis,
        marriage: MarriageAnalysis,
        wealth: WealthAnalysis,
        spiritual: SpiritualAnalysis,
        temporalPatterns: List<TemporalPattern>,
        contradictions: List<ContradictionInsight>,
        inferenceReport: CanonicalInferenceReport?,
        whatNotToForceNow: List<String>
    ): LifeRoadmap {
        return LifeRoadmap(
            corePattern = inferenceReport?.judgments?.overview?.lifeTheme
                ?: "The core pattern is ${styleProfile.toneLabel.lowercase(Locale.US)} growth through ${character.temperamentProfile.integratedExpression.lowercase(Locale.US)}.",
            recurringObstacles = contradictions.map { it.tension }.take(4),
            growthMechanism = character.temperamentProfile.integratedExpression,
            currentTiming = inferenceReport?.judgments?.currentPeriod?.summary
                ?: "Current timing depends on whether the active dasha is energizing promise or exposing backlog.",
            leanInto = listOfNotNull(
                career.subdomains.maxByOrNull { it.score }?.let { "Lean into ${it.nameEn.lowercase(Locale.US)} work when timing supports it." },
                marriage.subdomains.firstOrNull { it.nameEn == "Emotional safety" }?.takeIf { it.score >= 55 }?.let { "Lean into steadier emotional safety instead of just intensity." },
                wealth.subdomains.firstOrNull()?.let { "Lean into durable value through ${it.nameEn.lowercase(Locale.US)}." }
            ).take(4),
            stopRepeating = (whatNotToForceNow + contradictions.map { it.growthPath }).distinct().take(4),
            ripeningNext = (inferenceReport?.judgments?.timing?.favorableWindows?.take(3)?.map { it.summary }
                ?: temporalPatterns.take(3).map { it.summary })
        )
    }

    private fun buildWhatNotToForceNow(
        inferenceReport: CanonicalInferenceReport?,
        contradictions: List<ContradictionInsight>,
        planetRegulation: List<PlanetRegulation>
    ): List<String> {
        val items = mutableListOf<String>()
        val activeLords = inferenceReport?.judgments?.currentPeriod?.activeLords ?: emptyList()
        if (activeLords.any { it in listOf(Planet.SATURN, Planet.MARS, Planet.RAHU) }) {
            items += "Do not force speed simply because pressure is high; Saturn/Mars/Rahu periods can charge outcomes with hidden cost."
        }
        if (contradictions.any { it.tension.contains("safety", ignoreCase = true) }) {
            items += "Do not force relationship certainty before emotional safety and conflict regulation catch up."
        }
        if (planetRegulation.any { it.planet == Planet.SATURN }) {
            items += "Do not confuse discipline with self-hardening or lifeless persistence."
        }
        if (planetRegulation.any { it.planet == Planet.MARS || it.planet == Planet.RAHU }) {
            items += "Do not escalate conflict, speculation, or career gambles just because momentum exists."
        }
        if (inferenceReport?.judgments?.areas?.any { it.area == LifeArea.FINANCE && it.resistanceScore > it.promiseScore } == true) {
            items += "Do not force large debt-backed expansion while the chart is still asking for liquidity and cleanup."
        }
        return items.distinct().take(5)
    }

    private fun buildHouseLordAgendaMatrix(inferenceReport: CanonicalInferenceReport?): List<NativeAreaAgenda> {
        if (inferenceReport == null) return emptyList()
        return inferenceReport.judgments.areas.map { area ->
            val promise = area.houseLordAgendas.maxByOrNull { it.supportScore - it.resistanceScore }
            val resistance = area.houseLordAgendas.maxByOrNull { it.resistanceScore }
            val delivery = area.houseLordAgendas.maxByOrNull { (it.supportScore - it.resistanceScore) + if (it.delivery.name.contains("STRONG")) 1.0 else 0.0 }
            NativeAreaAgenda(
                areaName = area.area.getLocalizedName(Language.ENGLISH),
                promiseLord = promise?.lord?.displayName ?: "—",
                resistanceLord = resistance?.lord?.displayName ?: "—",
                deliveryLord = delivery?.lord?.displayName ?: "—",
                summary = listOfNotNull(promise?.summary, resistance?.takeIf { it.resistanceScore > 0.0 }?.summary, delivery?.summary)
                    .distinct()
                    .joinToString(" ")
                    .take(240)
            )
        }
    }

    private fun buildCareerFitProfile(career: CareerAnalysis, styleProfile: NarrativeStyleProfile): CareerFitProfile {
        val names = career.subdomains.associateBy { it.nameEn }
        fun score(name: String, fallback: Int = 50): Int = names[name]?.score ?: fallback
        val bureaucracy = ((score("Institutional ladder") * 0.7) + (score("Leadership") * 0.3)).roundToInt().coerceIn(1, 100)
        val autonomy = ((score("Entrepreneurship") * 0.65) + (score("Invisible back-end work") * 0.15) + (score("Leadership") * 0.20)).roundToInt().coerceIn(1, 100)
        val ambiguity = ((score("Entrepreneurship") * 0.55) + (score("Creative public work") * 0.45)).roundToInt().coerceIn(1, 100)
        val speed = ((score("Leadership") * 0.35) + (score("Entrepreneurship") * 0.35) + (score("Technical systems") * 0.30)).roundToInt().coerceIn(1, 100)
        val teaching = score("Teaching / advisory")
        val deepWork = ((score("Technical systems") * 0.55) + (score("Invisible back-end work") * 0.45)).roundToInt().coerceIn(1, 100)
        val prestigeSystems = ((score("Institutional ladder") * 0.5) + (score("Leadership") * 0.3) + (score("Creative public work") * 0.2)).roundToInt().coerceIn(1, 100)
        val serviceSystems = ((score("Invisible back-end work") * 0.45) + (score("Teaching / advisory") * 0.25) + (score("Institutional ladder") * 0.30)).roundToInt().coerceIn(1, 100)
        val summary = when (styleProfile.dominantPlanet) {
            Planet.SATURN -> "Work ecology favors systems with structure, accountability, long-cycle mastery, and clear consequence chains."
            Planet.MERCURY -> "Work ecology favors adaptive systems, analysis, communication loops, and roles where learning speed matters."
            Planet.VENUS -> "Work ecology favors relational or aesthetic systems where quality, resonance, and presentation affect outcomes."
            Planet.MARS -> "Work ecology favors decisive environments with visible execution pressure and measurable throughput."
            else -> "Work ecology is mixed; fit improves when role design matches both timing and temperament rather than title alone."
        }
        return CareerFitProfile(
            bureaucracy = bureaucracy,
            autonomy = autonomy,
            ambiguity = ambiguity,
            speed = speed,
            teaching = teaching,
            deepWork = deepWork,
            prestigeSystems = prestigeSystems,
            serviceSystems = serviceSystems,
            summary = summary
        )
    }

    private fun identifyKeyStrengths(
        chart: VedicChart,
        character: CharacterAnalysis,
        career: CareerAnalysis,
        wealth: WealthAnalysis,
        spiritual: SpiritualAnalysis
    ): List<TraitInfo> {
        val strengths = mutableListOf<TraitInfo>()
        strengths += when (character.dominantElement) {
            Element.FIRE -> TraitInfo(StringKeyNative.TRAIT_LEADERSHIP, character.personalityStrength, Planet.SUN)
            Element.EARTH -> TraitInfo(StringKeyNative.TRAIT_PRACTICALITY, character.personalityStrength, Planet.SATURN)
            Element.AIR -> TraitInfo(StringKeyNative.TRAIT_COMMUNICATION, character.personalityStrength, Planet.MERCURY)
            Element.WATER -> TraitInfo(StringKeyNative.TRAIT_INTUITION, character.personalityStrength, Planet.MOON)
        }
        if (career.subdomains.any { it.nameEn == "Technical systems" && it.score >= 65 }) {
            strengths += TraitInfo(StringKeyNative.TRAIT_ANALYTICAL, career.careerStrength, Planet.MERCURY)
        }
        if (wealth.wealthPotential.value >= 4) {
            strengths += TraitInfo(StringKeyNative.TRAIT_DETERMINATION, wealth.wealthPotential, Planet.JUPITER)
        }
        if (spiritual.spiritualInclination.value >= 4) {
            strengths += TraitInfo(StringKeyNative.TRAIT_COMPASSION, spiritual.spiritualInclination, Planet.JUPITER)
        }
        return strengths.distinctBy { it.trait }.take(5)
    }

    private fun identifyKeyChallenges(
        chart: VedicChart,
        contradictions: List<ContradictionInsight>,
        karmicDebt: KarmicDebtProfile,
        planetRegulation: List<PlanetRegulation>
    ): List<TraitInfo> {
        val challenges = mutableListOf<TraitInfo>()
        if (karmicDebt.index >= 60) challenges += TraitInfo(StringKeyNative.CHALLENGE_RIGIDITY, karmicDebt.severity, Planet.SATURN)
        if (planetRegulation.any { it.planet == Planet.MARS }) challenges += TraitInfo(StringKeyNative.CHALLENGE_IMPULSIVENESS, StrengthLevel.MODERATE, Planet.MARS)
        if (planetRegulation.any { it.planet == Planet.MERCURY }) challenges += TraitInfo(StringKeyNative.CHALLENGE_RESTLESSNESS, StrengthLevel.MODERATE, Planet.MERCURY)
        if (contradictions.any { it.tension.contains("safety", ignoreCase = true) }) challenges += TraitInfo(StringKeyNative.CHALLENGE_OVERSENSITIVITY, StrengthLevel.MODERATE, Planet.MOON)
        if (contradictions.any { it.tension.contains("visibility", ignoreCase = true) }) challenges += TraitInfo(StringKeyNative.CHALLENGE_PRIDE, StrengthLevel.MODERATE, Planet.SUN)
        return challenges.distinctBy { it.trait }.take(5)
    }

    private fun scoreCareerSubdomain(
        chart: VedicChart,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>,
        inferenceReport: CanonicalInferenceReport?,
        dashaTimeline: DashaCalculator.DashaTimeline,
        nameEn: String,
        nameNe: String,
        houses: List<Int>,
        planets: List<Planet>,
        baseSummary: String
    ): SubdomainScore {
        val houseScore = houses.map { houseCompositeScore(chart, it) }.average()
        val planetScore = planets.distinct().mapNotNull { planet -> chart.planetPositions.firstOrNull { it.planet == planet }?.let { planetScore(it, avasthaByPlanet[planet]).toDouble() } }.averageOrDefault(52.0)
        val activeBoost = dashaTimeline.getActiveDashaLords().count { it.second in planets }.let { it * 5 }
        val net = ((houseScore * 0.45) + (planetScore * 0.45) + activeBoost + (areaScore(inferenceReport, LifeArea.CAREER) * 0.10)).roundToInt().coerceIn(0, 100)
        return SubdomainScore(
            nameEn = nameEn,
            nameNe = nameNe,
            score = net,
            summaryEn = "$baseSummary Evidence: houses ${houses.joinToString()} and ${planets.joinToString { it.displayName }} contribute ${strengthWord(net)} support.",
            summaryNe = "$nameNe क्षेत्रमा ${strengthWordNe(net)} संकेत देखिन्छ।"
        )
    }

    private fun scoreRelationshipSubdomain(
        chart: VedicChart,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>,
        inferenceReport: CanonicalInferenceReport?,
        dashaTimeline: DashaCalculator.DashaTimeline,
        nameEn: String,
        nameNe: String,
        houses: List<Int>,
        planets: List<Planet>,
        baseSummary: String
    ): SubdomainScore {
        val houseScore = houses.map { houseCompositeScore(chart, it) }.average()
        val pScore = planets.distinct().mapNotNull { p -> chart.planetPositions.firstOrNull { it.planet == p }?.let { planetScore(it, avasthaByPlanet[p]).toDouble() } }.averageOrDefault(50.0)
        val activeBoost = dashaTimeline.getActiveDashaLords().count { it.second in planets }.let { it * 4 }
        var net = ((houseScore * 0.45) + (pScore * 0.45) + activeBoost + (areaScore(inferenceReport, LifeArea.RELATIONSHIPS) * 0.10)).roundToInt()
        if (nameEn == "Conflict style") {
            net = (100 - net).coerceIn(0, 100)
        }
        return SubdomainScore(
            nameEn = nameEn,
            nameNe = nameNe,
            score = net.coerceIn(0, 100),
            summaryEn = "$baseSummary Evidence: houses ${houses.joinToString()} and ${planets.joinToString { it.displayName }} show ${strengthWord(net)} delivery.",
            summaryNe = "$nameNe सम्बन्धी ढाँचा ${strengthWordNe(net)} रूपमा प्रकट हुन्छ।"
        )
    }

    private fun scoreMoneySubdomain(
        chart: VedicChart,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>,
        inferenceReport: CanonicalInferenceReport?,
        dashaTimeline: DashaCalculator.DashaTimeline,
        nameEn: String,
        nameNe: String,
        houses: List<Int>,
        planets: List<Planet>,
        baseSummary: String
    ): SubdomainScore {
        val houseScore = houses.map { houseCompositeScore(chart, it) }.average()
        val pScore = planets.distinct().mapNotNull { p -> chart.planetPositions.firstOrNull { it.planet == p }?.let { planetScore(it, avasthaByPlanet[p]).toDouble() } }.averageOrDefault(50.0)
        val activeBoost = dashaTimeline.getActiveDashaLords().count { it.second in planets }.let { it * 4 }
        var net = ((houseScore * 0.45) + (pScore * 0.45) + activeBoost + (areaScore(inferenceReport, LifeArea.FINANCE) * 0.10)).roundToInt()
        if (nameEn == "Leverage / debt") {
            net = (100 - net).coerceIn(0, 100)
        }
        return SubdomainScore(
            nameEn = nameEn,
            nameNe = nameNe,
            score = net.coerceIn(0, 100),
            summaryEn = "$baseSummary Evidence: houses ${houses.joinToString()} and ${planets.joinToString { it.displayName }} indicate ${strengthWord(net)} support.",
            summaryNe = "$nameNe पक्ष ${strengthWordNe(net)} रूपमा देखिन्छ।"
        )
    }

    private fun buildCareerIndicators(subdomains: List<SubdomainScore>): List<StringKeyNative> {
        val indicators = mutableListOf<StringKeyNative>()
        if (subdomains.any { it.nameEn == "Leadership" && it.score >= 65 }) indicators += StringKeyNative.CAREER_SUN_STRONG
        if (subdomains.any { it.nameEn == "Technical systems" && it.score >= 65 }) indicators += StringKeyNative.CAREER_MERCURY_STRONG
        if (subdomains.any { it.nameEn == "Teaching / advisory" && it.score >= 65 }) indicators += StringKeyNative.CAREER_JUPITER_STRONG
        if (subdomains.any { it.nameEn == "Creative public work" && it.score >= 65 }) indicators += StringKeyNative.CAREER_VENUS_STRONG
        if (subdomains.any { it.nameEn == "Invisible back-end work" && it.score >= 60 }) indicators += StringKeyNative.CAREER_SATURN_STRONG
        if (subdomains.any { it.nameEn == "Entrepreneurship" && it.score >= 60 }) indicators += StringKeyNative.CAREER_RAHU_INFLUENCE
        return indicators.distinct().take(5)
    }

    private fun determineMarriageTiming(
        chart: VedicChart,
        seventhLordPos: PlanetPosition?,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>,
        seventhHouseBindus: Int
    ): MarriageTiming {
        val seventhLordScore = seventhLordPos?.let { planetScore(it, avasthaByPlanet[it.planet]) } ?: 50
        val saturn = chart.planetPositions.firstOrNull { it.planet == Planet.SATURN }
        val delay = (if (saturn != null && VedicAstrologyUtils.aspectsHouse(saturn.planet, saturn.house, 7)) 18 else 0) + if (seventhHouseBindus <= 24) 10 else 0
        return when {
            seventhLordScore - delay >= 72 -> MarriageTiming.EARLY
            seventhLordScore - delay >= 52 -> MarriageTiming.NORMAL
            else -> MarriageTiming.DELAYED
        }
    }

    private fun buildSpouseNature(chart: VedicChart, seventhLordPos: PlanetPosition?, venusPosition: PlanetPosition?): String {
        val sign = VedicAstrologyUtils.getHouseSign(chart, 7)
        val style = when (sign) {
            ZodiacSign.ARIES, ZodiacSign.LEO, ZodiacSign.SAGITTARIUS -> "direct, expressive, and ideal-driven"
            ZodiacSign.TAURUS, ZodiacSign.VIRGO, ZodiacSign.CAPRICORN -> "grounded, practical, and reliability-oriented"
            ZodiacSign.GEMINI, ZodiacSign.LIBRA, ZodiacSign.AQUARIUS -> "communicative, relational, and mentally engaging"
            ZodiacSign.CANCER, ZodiacSign.SCORPIO, ZodiacSign.PISCES -> "emotionally perceptive, private, and intensity-aware"
        }
        val modifier = when (seventhLordPos?.house ?: 7) {
            1, 7, 10 -> "with a strong visible presence"
            4, 5, 9 -> "with supportive inner values"
            6, 8, 12 -> "but carrying karmic complexity or private burdens"
            else -> "with adaptable life circumstances"
        }
        val venusText = venusPosition?.sign?.displayName?.lowercase(Locale.US)?.let { "Venus further adds $it tonal coloring." } ?: ""
        return "$style $modifier. $venusText".trim()
    }

    private fun identifyHealthConcerns(chart: VedicChart, ascSign: ZodiacSign): List<String> {
        val concerns = mutableListOf<String>()
        val sixthHousePlanets = chart.planetPositions.filter { it.house == 6 }
        val eighthHousePlanets = chart.planetPositions.filter { it.house == 8 }
        if (sixthHousePlanets.any { it.planet == Planet.SATURN }) concerns += "chronic fatigue, delay in recovery, or structural issues"
        if (sixthHousePlanets.any { it.planet == Planet.MARS }) concerns += "inflammation, heat, sharp episodes, or overexertion"
        if (eighthHousePlanets.any { it.planet == Planet.RAHU || it.planet == Planet.KETU }) concerns += "unusual or hard-to-classify stress patterns"
        concerns += when (ascSign) {
            ZodiacSign.ARIES -> "head, heat, and impulsive overstrain"
            ZodiacSign.TAURUS -> "throat, sugar balance, and comfort inertia"
            ZodiacSign.GEMINI -> "respiration, nerves, and scattered routine"
            ZodiacSign.CANCER -> "stomach, mood-linked digestion, and retention"
            ZodiacSign.LEO -> "heart, spine, and pride-driven overpush"
            ZodiacSign.VIRGO -> "gut, anxiety loops, and overprocessing"
            ZodiacSign.LIBRA -> "kidneys, skin, and decision-stress"
            ZodiacSign.SCORPIO -> "reproductive intensity, detox, and hidden strain"
            ZodiacSign.SAGITTARIUS -> "liver, hips, and excess swinging"
            ZodiacSign.CAPRICORN -> "bones, joints, and depletion from duty"
            ZodiacSign.AQUARIUS -> "circulation, nerves, and detachment from body needs"
            ZodiacSign.PISCES -> "immunity, fluid balance, and escape habits"
        }
        return concerns.distinct().take(4)
    }

    private fun educationMode(chart: VedicChart): String {
        val mercury = chart.planetPositions.firstOrNull { it.planet == Planet.MERCURY }
        return when (mercury?.sign) {
            ZodiacSign.GEMINI, ZodiacSign.VIRGO -> "analysis, writing, discussion, and iterative refinement"
            ZodiacSign.SAGITTARIUS, ZodiacSign.PISCES -> "synthesis, philosophy, and pattern integration"
            ZodiacSign.TAURUS, ZodiacSign.CAPRICORN -> "steady structure, repetition, and practical application"
            else -> "active engagement, testing, and real-world feedback"
        }
    }

    private fun favorableSubjects(chart: VedicChart): List<String> {
        val mercury = chart.planetPositions.firstOrNull { it.planet == Planet.MERCURY }
        val jupiter = chart.planetPositions.firstOrNull { it.planet == Planet.JUPITER }
        val venus = chart.planetPositions.firstOrNull { it.planet == Planet.VENUS }
        val items = mutableListOf<String>()
        if (mercury?.sign in listOf(ZodiacSign.GEMINI, ZodiacSign.VIRGO, ZodiacSign.AQUARIUS)) items += listOf("analytics", "language", "technology", "systems")
        if (jupiter?.sign in listOf(ZodiacSign.SAGITTARIUS, ZodiacSign.PISCES, ZodiacSign.CANCER)) items += listOf("philosophy", "law", "teaching", "ethics")
        if (venus?.sign in listOf(ZodiacSign.TAURUS, ZodiacSign.LIBRA, ZodiacSign.PISCES)) items += listOf("design", "arts", "aesthetics", "relationship studies")
        if (items.isEmpty()) items += listOf("general studies", "practical knowledge", "communication")
        return items.distinct().take(5)
    }

    private fun spiritualPractices(chart: VedicChart, styleProfile: NarrativeStyleProfile): List<String> {
        val practices = mutableListOf<String>()
        when (styleProfile.dominantPlanet) {
            Planet.SATURN -> practices += listOf("discipline-based meditation", "service", "silence and repetition")
            Planet.VENUS -> practices += listOf("devotional art", "beauty in ritual", "heart-centered mantra")
            Planet.MERCURY -> practices += listOf("scriptural study", "journaling", "pattern contemplation")
            Planet.JUPITER -> practices += listOf("teacher-guided study", "prayer", "ethics in action")
            Planet.MARS -> practices += listOf("tapas with restraint", "breath discipline", "courage training")
            else -> practices += listOf("quiet reflection", "mantra", "simplification")
        }
        if (chart.planetPositions.any { it.planet == Planet.KETU && it.house in listOf(8, 12) }) {
            practices += "withdrawal and karmic cleanup"
        }
        return practices.distinct().take(4)
    }

    private fun buildNakshatraInfluence(moon: PlanetPosition?, styleProfile: NarrativeStyleProfile): String {
        if (moon == null) return "The emotional field is read from broader chart patterns because the Moon data is incomplete."
        return "Moon in ${moon.nakshatra.displayName} pada ${moon.nakshatraPada} colors perception with ${styleProfile.toneLabel.lowercase(Locale.US)} patterning: the native notices repetition, reacts through that filter, and then builds meaning from it."
    }

    private fun houseCompositeScore(chart: VedicChart, house: Int): Double {
        val houseSign = VedicAstrologyUtils.getHouseSign(chart, house)
        val bindusBase = if (house in listOf(1, 2, 4, 5, 7, 9, 10, 11)) 58.0 else 48.0
        val occupants = chart.planetPositions.filter { it.house == house }
        var score = bindusBase
        occupants.forEach { pos ->
            score += when {
                VedicAstrologyUtils.isNaturalBenefic(pos.planet) -> 6
                VedicAstrologyUtils.isNaturalMalefic(pos.planet) -> -5
                else -> 0
            }
        }
        val lord = houseSign.ruler
        val lordPos = chart.planetPositions.firstOrNull { it.planet == lord }
        if (lordPos != null) {
            score += when (getDignity(lordPos)) {
                PlanetaryDignity.EXALTED -> 16
                PlanetaryDignity.MOOLATRIKONA, PlanetaryDignity.OWN_SIGN -> 12
                PlanetaryDignity.FRIEND_SIGN -> 6
                PlanetaryDignity.NEUTRAL_SIGN -> 0
                PlanetaryDignity.ENEMY_SIGN -> -8
                PlanetaryDignity.DEBILITATED -> -15
            }
        }
        return score.coerceIn(15.0, 95.0)
    }

    private fun planetScore(pos: PlanetPosition, avastha: AvasthaCalculator.PlanetaryAvastha?): Int {
        var score = 50.0
        score += when (getDignity(pos)) {
            PlanetaryDignity.EXALTED -> 22
            PlanetaryDignity.MOOLATRIKONA -> 18
            PlanetaryDignity.OWN_SIGN -> 15
            PlanetaryDignity.FRIEND_SIGN -> 8
            PlanetaryDignity.NEUTRAL_SIGN -> 0
            PlanetaryDignity.ENEMY_SIGN -> -8
            PlanetaryDignity.DEBILITATED -> -18
        }
        score += when (pos.house) {
            1, 4, 5, 7, 9, 10 -> 8
            2, 3, 11 -> 4
            6, 8, 12 -> -8
            else -> 0
        }
        if (pos.isRetrograde && pos.planet in setOf(Planet.MARS, Planet.JUPITER, Planet.SATURN)) score += 3
        if (VedicAstrologyUtils.isNaturalBenefic(pos.planet)) score += 3
        score += ((avastha?.effectiveStrength ?: 50) - 50) * 0.25
        return score.roundToInt().coerceIn(0, 100)
    }

    private fun areaScore(report: CanonicalInferenceReport?, area: LifeArea): Double {
        val judgment = report?.judgments?.areas?.firstOrNull { it.area == area } ?: return 50.0
        return (((judgment.netScore + 6.0) / 12.0) * 100.0).coerceIn(0.0, 100.0)
    }

    private fun styleOpening(styleProfile: NarrativeStyleProfile): String = when (styleProfile.dominantPlanet) {
        Planet.SATURN -> "This chart speaks in earned, consequence-aware terms. "
        Planet.VENUS -> "This chart reads through value, harmony, and resonance. "
        Planet.MERCURY -> "This chart reads through pattern, distinction, and intelligent adaptation. "
        Planet.JUPITER -> "This chart reads through meaning, principle, and higher integration. "
        Planet.MARS -> "This chart reads through force, risk, and direct confrontation with reality. "
        Planet.MOON -> "This chart reads through feeling, memory, and cyclical patterning. "
        else -> "This chart is read through evidence, context, and lived pattern. "
    }

    private fun signApproachPhrase(sign: ZodiacSign): String = when (sign) {
        ZodiacSign.ARIES -> "initiative, direct response, and fast ignition"
        ZodiacSign.TAURUS -> "stability, value retention, and slow consolidation"
        ZodiacSign.GEMINI -> "comparison, communication, and flexible interpretation"
        ZodiacSign.CANCER -> "protection, emotional intelligence, and memory"
        ZodiacSign.LEO -> "self-expression, radiance, and coherent authorship"
        ZodiacSign.VIRGO -> "refinement, correction, and practical analysis"
        ZodiacSign.LIBRA -> "balance, mutuality, and negotiation"
        ZodiacSign.SCORPIO -> "intensity, truth-testing, and deep transformation"
        ZodiacSign.SAGITTARIUS -> "vision, meaning, and exploratory growth"
        ZodiacSign.CAPRICORN -> "structure, endurance, and earned authority"
        ZodiacSign.AQUARIUS -> "systems, detachment, and future-facing perspective"
        ZodiacSign.PISCES -> "sensitivity, synthesis, and porous meaning-making"
    }

    private fun houseTheme(house: Int): String = when (house) {
        1 -> "identity and embodied selfhood"
        2 -> "resources, speech, and value retention"
        3 -> "effort, skill, and communication initiative"
        4 -> "foundation, emotional base, and inner security"
        5 -> "creativity, intelligence, and authorship"
        6 -> "service, friction, and adaptive problem-solving"
        7 -> "partnership, mirroring, and negotiation"
        8 -> "transformation, debt, and hidden pressure"
        9 -> "meaning, blessing, and higher guidance"
        10 -> "work, responsibility, and visible output"
        11 -> "gains, networks, and future aims"
        12 -> "release, retreat, and invisible expenditure"
        else -> "life process"
    }

    private fun temporalMotifForPlanet(planet: Planet, house: Int): String {
        val planetPhrase = when (planet) {
            Planet.SATURN -> "discipline through responsibility"
            Planet.JUPITER -> "growth through meaning and guidance"
            Planet.MARS -> "results through pressure and decisive action"
            Planet.VENUS -> "relating through value and harmony"
            Planet.MERCURY -> "adaptation through thought and systems"
            Planet.MOON -> "felt patterning and emotional responsiveness"
            Planet.SUN -> "identity, visibility, and authority"
            Planet.RAHU -> "amplification, appetite, and unconventional acceleration"
            Planet.KETU -> "detachment, karmic release, and simplification"
            else -> "symbolic influence"
        }
        return "$planetPhrase focused on ${houseTheme(house)}"
    }

    private fun strengthFromScore(score: Int): StrengthLevel = when {
        score >= 80 -> StrengthLevel.EXCELLENT
        score >= 65 -> StrengthLevel.STRONG
        score >= 50 -> StrengthLevel.MODERATE
        score >= 35 -> StrengthLevel.WEAK
        else -> StrengthLevel.AFFLICTED
    }

    private fun strengthWord(score: Int): String = when {
        score >= 80 -> "very strong"
        score >= 65 -> "strong"
        score >= 50 -> "moderate"
        score >= 35 -> "strained"
        else -> "weak"
    }

    private fun strengthWordNe(score: Int): String = when {
        score >= 80 -> "अत्यन्त बलियो"
        score >= 65 -> "बलियो"
        score >= 50 -> "मध्यम"
        score >= 35 -> "तनावयुक्त"
        else -> "कमजोर"
    }

    private fun shadowByStyle(planet: Planet?): String = when (planet) {
        Planet.SATURN -> "Shadow expression is rigidity, self-hardening, delay fixation, or loyalty to burden over growth."
        Planet.VENUS -> "Shadow expression is comfort-seeking, appeasement, aesthetic bypass, or attachment to harmony over truth."
        Planet.MERCURY -> "Shadow expression is over-analysis, fragmentation, nervous dispersion, or cleverness without depth."
        Planet.JUPITER -> "Shadow expression is inflation, over-promising, moral certainty, or guidance without grounded reality."
        Planet.MARS -> "Shadow expression is over-force, conflict escalation, and acting before meaning settles."
        Planet.MOON -> "Shadow expression is over-absorption, mood-led judgment, and difficulty separating self from atmosphere."
        else -> "Shadow expression shows up when insight is not integrated into conduct."
    }

    private fun integratedByStyle(planet: Planet?): String = when (planet) {
        Planet.SATURN -> "Integrated expression is mature discipline, steadiness under pressure, and honest long-horizon building."
        Planet.VENUS -> "Integrated expression is refined relating, beauty with boundaries, and value-led connection."
        Planet.MERCURY -> "Integrated expression is clear reasoning, useful distinction, and language that actually improves life."
        Planet.JUPITER -> "Integrated expression is wise expansion, principled growth, and generosity with discernment."
        Planet.MARS -> "Integrated expression is clean courage, decisive action, and strength without unnecessary violence."
        Planet.MOON -> "Integrated expression is emotional intelligence, felt presence, and responsive but bounded care."
        else -> "Integrated expression is using awareness to choose better repetition."
    }

    private fun overexpressionRisk(planet: Planet): String = when (planet) {
        Planet.SATURN -> "rigidity, fear-based delay, isolation, or duty becoming self-erasure"
        Planet.MARS -> "overforce, impatience, conflict, injury, or needless escalation"
        Planet.RAHU -> "overreach, compulsion, volatility, or chasing growth without containment"
        Planet.SUN -> "pride, burnout, over-centrality, or identity inflation"
        Planet.VENUS -> "comfort drift, appeasement, or value dilution"
        Planet.MERCURY -> "overthinking, nervous scattering, or endless revision"
        Planet.MOON -> "emotional flooding, subjective distortion, or dependency on atmosphere"
        Planet.JUPITER -> "overpromising, inflated trust, or excess optimism"
        Planet.KETU -> "withdrawal beyond usefulness, disconnection, or sterile detachment"
        else -> "unpredictable expression"
    }

    private fun dedupeNarrative(text: String): String {
        val seen = linkedSetOf<String>()
        val sentences = text.split(Regex("(?<=[.!?])\\s+"))
        return sentences.filter { sentence ->
            val key = sentence.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9 ]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            key.isNotBlank() && seen.add(key)
        }.joinToString(" ").trim()
    }

    private fun calculateDominantElement(chart: VedicChart): Element {
        val counts = chart.planetPositions
            .filter { it.planet in Planet.MAIN_PLANETS }
            .groupingBy { getSignElement(it.sign) }
            .eachCount()
        return counts.maxByOrNull { it.value }?.key ?: Element.FIRE
    }

    private fun calculateDominantModality(chart: VedicChart): Modality {
        val counts = chart.planetPositions
            .filter { it.planet in Planet.MAIN_PLANETS }
            .groupingBy { getSignModality(it.sign) }
            .eachCount()
        return counts.maxByOrNull { it.value }?.key ?: Modality.CARDINAL
    }

    private fun ascendantTraitKey(sign: ZodiacSign): StringKeyNative = when (sign) {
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

    private fun moonTraitKey(sign: ZodiacSign): StringKeyNative = when (sign) {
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

    private fun divisionalHouseLord(ascendantSign: ZodiacSign, house: Int): Planet {
        val sign = ZodiacSign.entries[(ascendantSign.ordinal + house - 1) % 12]
        return sign.ruler
    }

    private fun Iterable<Double>.averageOrDefault(defaultValue: Double): Double {
        val list = this.toList()
        return if (list.isEmpty()) defaultValue else list.average()
    }
}
