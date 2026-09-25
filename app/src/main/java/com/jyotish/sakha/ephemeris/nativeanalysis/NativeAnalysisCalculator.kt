package com.jyotish.sakha.ephemeris.nativeanalysis

import android.content.Context
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKeyNative
import com.jyotish.sakha.core.model.LifeArea
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.AshtakavargaCalculator
import com.jyotish.sakha.ephemeris.AvasthaCalculator
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ephemeris.DivisionalChartCalculator
import com.jyotish.sakha.ephemeris.DivisionalChartType
import com.jyotish.sakha.ephemeris.VedicAstrologyUtils
import com.jyotish.sakha.ephemeris.inference.CanonicalInferenceEngine
import com.jyotish.sakha.ephemeris.inference.CanonicalInferenceReport
import com.jyotish.sakha.ephemeris.nativeanalysis.NativeAnalysisHelpers.dignityToStrength
import com.jyotish.sakha.ephemeris.nativeanalysis.NativeAnalysisHelpers.getDignity
import com.jyotish.sakha.ephemeris.nativeanalysis.NativeAnalysisHelpers.getSignElement
import com.jyotish.sakha.ephemeris.nativeanalysis.NativeAnalysisHelpers.getSignModality
import com.jyotish.sakha.ephemeris.yoga.Yoga
import com.jyotish.sakha.ephemeris.yoga.YogaCategory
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
        val yogas = com.jyotish.sakha.ephemeris.YogaCalculator.calculateYogas(chart).allYogas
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
            inferenceReport = inferenceReport
        )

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
            whatNotToForceNow = whatNotToForceNow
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
                append("You meet the world through ${asc.displayName} rising: ${signApproachPhrase(asc)}. ")
                moon?.let {
                    append("With the Moon in ${it.sign.displayName}: ${temperamentProfile.emotionalRegulation.replaceFirstChar { c -> c.lowercase(Locale.US) }} ")
                }
                lagnaLordPos?.let {
                    append("You grow by way of ${houseTheme(it.house)}, which is where your ascendant lord ${lagnaLord.displayName} sits. ")
                }
                append("Underneath all of it: ${lifeTheme.lowercase(Locale.US)}")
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
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Institutional ladder", "संस्थागत उन्नति", listOf(10, 6), listOf(Planet.SATURN, Planet.SUN, tenthLord), "You rise by staying inside a structure long enough to be trusted with it."),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Entrepreneurship", "उद्यमशीलता", listOf(7, 3, 11), listOf(Planet.MARS, Planet.MERCURY, Planet.RAHU), "Working for yourself pays when nerve, timing and a real market line up at once."),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Technical systems", "प्राविधिक प्रणाली", listOf(6, 10), listOf(Planet.MERCURY, Planet.SATURN, Planet.RAHU), "You are built for exact work: engineering, data, debugging, anything with a system to keep running."),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Teaching / advisory", "शिक्षण / परामर्श", listOf(5, 9, 10), listOf(Planet.JUPITER, Planet.MERCURY, Planet.SUN), "Teaching and explaining are live here, and you are better at it than you think."),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Creative public work", "रचनात्मक सार्वजनिक कार्य", listOf(5, 10, 11), listOf(Planet.VENUS, Planet.MOON, Planet.SUN), "You get seen through taste and storytelling, when there is an audience to feel it."),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Leadership", "नेतृत्व", listOf(10, 1, 9), listOf(Planet.SUN, Planet.MARS, Planet.JUPITER), "You lead when you are willing to say where you are going and then go there first."),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Invisible back-end work", "पर्दापछाडिको काम", listOf(6, 8, 12), listOf(Planet.SATURN, Planet.KETU, Planet.MERCURY), "The work that suits you happens out of sight: repair, operations, mastery nobody applauds.")
        ).sortedByDescending { it.score }

        val favorableFields = subdomains.take(4).map { it.nameEn }
        val favorableFieldsNe = subdomains.take(4).map { it.nameNe }
        val indicators = buildCareerIndicators(subdomains)
        val currentTiming = inferenceReport?.narratives?.currentPeriod?.dashaEffect ?: "Whether your career moves now depends on whether the tenth-house planets are actually running."
        val summaryEn = dedupeNarrative(
            buildString {
                append(styleOpening(styleProfile))
                append("Your work follows ${tenthLord.displayName}, which sits in house ${tenthLordPos?.house ?: 10}. ")
                append("The lines that actually open are ${subdomains.take(3).joinToString { it.nameEn.lowercase(Locale.US) }}. ")
                append("The career chart backs that with ${d10.ascendantSign.displayName} themes, so this is specific to you and not a generic reading. ")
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
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Attraction style", "आकर्षण शैली", listOf(5, 7), listOf(Planet.VENUS, Planet.MARS), "What pulls you in is chemistry: you know within minutes, and you are usually right about the pull and wrong about the fit."),
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Pair-bonding style", "जोडी-बन्धन शैली", listOf(7, 2), listOf(seventhLord, Planet.MOON, Planet.VENUS), "What makes a bond hold for you is being read accurately, repeatedly, by someone who stays."),
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Conflict style", "द्वन्द्व शैली", listOf(6, 7), listOf(Planet.MARS, Planet.SATURN, Planet.RAHU), "This is how a fight goes here: how fast it heats, how long it is left sitting, and who provokes."),
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Emotional safety", "भावनात्मक सुरक्षा", listOf(4, 7), listOf(Planet.MOON, Planet.VENUS), "You feel safe when someone answers, keeps their shape, and does not make you guess."),
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Karmic pull", "कर्मिक तान", listOf(7, 8, 12), listOf(Planet.RAHU, Planet.KETU, Planet.SATURN), "This is the part that feels fated: compulsion, unfinished business, and intensity that changes you."),
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Long-term viability", "दीर्घकालीन सम्भाव्यता", listOf(7, 2, 11), listOf(seventhLord, Planet.VENUS, Planet.JUPITER), "Whether it lasts comes down to shared values and whether the love is allowed to grow up.")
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
                append("Start with what is strongest. ${subdomains.first().summaryEn} ")
                append("Where it strains: ${subdomains.firstOrNull { it.nameEn == "Conflict style" }?.summaryEn ?: "how heat and delay get handled"} ")
                append("Whether attraction turns into something that holds shows in the navamsha, and the timing right now ${if (areaScore >= 60) "supports it ripening" else "asks you to slow the pace"}. ")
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
                append("Your constitution follows your ascendant lord, and what wears it down shows in the sixth and eighth houses. ")
                append("The thing to actually watch is ${concerns.firstOrNull() ?: "keeping a regular rhythm"}. ")
                append("You do better with rhythm and early correction than with pushing through strain — pushing costs you more than it costs other people.")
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
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Income generation", "आय सृजन", listOf(2, 11, 10), listOf(secondLord, eleventhLord, Planet.MERCURY), "You earn when what you make and where the money comes from are live at the same time."),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Accumulation", "सञ्चय", listOf(2, 4, 11), listOf(Planet.JUPITER, Planet.SATURN, secondLord), "This is how much of what you earn you actually keep."),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Liquidity", "तरलता", listOf(2, 3, 11), listOf(Planet.MOON, Planet.MERCURY), "This is how fast you can reach money when something goes wrong."),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Assets", "सम्पत्ति", listOf(4, 11), listOf(Planet.VENUS, Planet.MARS, Planet.JUPITER), "What you own grows through property and things that hold value, rather than through income."),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Leverage / debt", "ऋण / लीभरेज", listOf(6, 8, 12), listOf(Planet.RAHU, Planet.SATURN, Planet.MARS), "This is how much of your growth is borrowed, and what that costs when the pace drops."),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Speculation", "सट्टा", listOf(5, 8, 11), listOf(Planet.MERCURY, Planet.RAHU, Planet.JUPITER), "Speculation needs timing and a rule you keep. The appetite you already have."),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Family-resource karma", "पारिवारिक स्रोत कर्म", listOf(2, 4, 8), listOf(Planet.MOON, secondLord, Planet.SATURN), "This is what family does to your money: funds it, drains it, or moves it around you.")
        ).sortedByDescending { it.score }
        val currentTiming = inferenceReport?.judgments?.currentPeriod?.summary ?: "Money arrives when the dasha and the transits agree. The promise on its own does not pay."
        val summaryEn = dedupeNarrative(
            buildString {
                append(styleOpening(styleProfile))
                append("Money is not one number here. Earning it, keeping it, reaching it, owning things and carrying debt are separate questions, and your chart answers them differently. ")
                append("The strongest of them are ${subdomains.take(3).joinToString { it.nameEn.lowercase(Locale.US) }}. ")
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
                append("How you learn follows Mercury and the fourth and fifth lords. ")
                append("You learn through ${educationMode(chart)} — not by sitting still and taking it in. ")
                append("In Mercury's periods what you know turns usable, and you can hand it to someone else.")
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
                append("This is not escapism. It grows through ${houseTheme(chart.planetPositions.firstOrNull { it.planet == ninthLord }?.house ?: 9)}. ")
                append("The stronger pull is toward ${if (jupiterScore >= 60) "meaning, teachers and refinement" else "plain honesty, cutting back, and finishing what was left unfinished"}. ")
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
            Planet.SATURN -> "Saturnine" to "Read this soberly: it is about what gets earned and what it costs."
            Planet.VENUS -> "Venusian" to "Read this through relationship and value: what is worth having, and to whom."
            Planet.MERCURY -> "Mercurial" to "Read this analytically: the distinctions matter more than the sweeping statements."
            Planet.JUPITER -> "Jovian" to "Read this for meaning: the separate parts matter less than what they add up to."
            Planet.MARS -> "Martian" to "Read this directly: force, risk, and what you are prepared to do about it."
            Planet.MOON -> "Lunar" to "Read this personally: feeling, memory, and what keeps coming round again."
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
                mercury == null -> "You work things out by living them rather than by analysing them first."
                mercury.sign in listOf(ZodiacSign.GEMINI, ZodiacSign.VIRGO, ZodiacSign.AQUARIUS) -> "You think in comparisons and systems: you want the mechanism, not the summary."
                mercury.sign in listOf(ZodiacSign.CANCER, ZodiacSign.SCORPIO, ZodiacSign.PISCES) -> "You think in layers and atmospheres — you know the answer before you can justify it."
                else -> "You reason practically but notice patterns other people would dismiss as coincidence."
            },
            emotionalRegulation = when {
                moon == null -> "Emotion here is situational: it follows what is happening rather than a fixed setting."
                moon.sign in listOf(ZodiacSign.CANCER, ZodiacSign.TAURUS, ZodiacSign.PISCES) -> "Emotion settles when things are soft and continuous and held by people you trust."
                saturn != null && VedicAstrologyUtils.aspectsHouse(saturn.planet, saturn.house, moon.house) -> "Emotion gets held back and processed slowly, and is let out only once you have control again."
                mars != null && VedicAstrologyUtils.aspectsHouse(mars.planet, mars.house, moon.house) -> "Emotion heats fast and needs movement, a name, and somewhere to go."
                else -> "Emotion regulates through rhythm and pacing — routine does more for you here than insight does."
            },
            dutyVsDesireConflict = when {
                saturn != null && venus != null && VedicAstrologyUtils.areNaturalEnemies(saturn.planet, venus.planet) -> "Duty and desire negotiate constantly here, and pleasure does not stay healthy without some structure around it."
                saturn != null && mars != null -> "Urgency and obligation pull against each other, so forcing the pace tends to be paid for later in fatigue or backlash."
                else -> "Duty and desire can work together, provided you are clear about what you value before you commit."
            },
            relationalAttachmentPattern = when {
                moon?.sign in listOf(ZodiacSign.CANCER, ZodiacSign.PISCES) -> "You attach by merging: you want reassurance and continuity more than space."
                venus?.sign in listOf(ZodiacSign.LIBRA, ZodiacSign.TAURUS) -> "You attach through steadiness and shared values, and through affection that shows up reliably."
                saturn != null -> "You attach slowly and test trust with time — people have to still be there later."
                else -> "You need both room to move and someone who reliably comes back."
            },
            ambitionStyle = when (styleProfile.dominantPlanet) {
                Planet.SATURN -> "Your ambition is long-range and sober, and willing to build through friction."
                Planet.VENUS -> "Your ambition is for beauty, quality, and ease among people."
                Planet.MERCURY -> "Your ambition is for relevance: being current, quick, and well placed."
                Planet.MARS -> "Your ambition wants a measurable obstacle to go straight through."
                else -> "Your ambition only rises when the work means something to you."
            },
            spiritualOrientation = when {
                jupiter != null && jupiter.house in listOf(9, 12) -> "Your spiritual life runs through meaning: teachers, philosophy, and an ethics you can keep widening."
                chart.planetPositions.any { it.planet == Planet.KETU && it.house in listOf(8, 12) } -> "Your spiritual life runs through letting go: detachment, clearing, and cutting back."
                else -> "Your spiritual life runs through reflecting on what actually happened, not doctrine."
            },
            shadowExpression = shadowByStyle(styleProfile.dominantPlanet),
            integratedExpression = integratedByStyle(styleProfile.dominantPlanet)
        )
    }

    /**
     * The repeated themes, and only the repeated ones.
     *
     * This used to print the card's own title back as its body -- "detachment,
     * and cutting things away focused on what you make and what you know
     * repeats across Pratyantardasha, Transit: house 5, so it is a real
     * pattern rather than a one-off" -- with a lowercase sentence fragment
     * standing in for a title, the engine's own vocabulary standing in for a
     * reason, and a single window being called a repeat.
     *
     * Three changes. A motif needs at least two windows before it is a
     * pattern, because one occurrence is not a repetition of anything. The
     * title is a title. And the windows are named the way a person would name
     * them -- the long period, the sub-period inside it, what is transiting
     * now -- rather than by their Sanskrit level name and a house number.
     */
    private fun buildTemporalPatterns(
        chart: VedicChart,
        dashaTimeline: DashaCalculator.DashaTimeline,
        inferenceReport: CanonicalInferenceReport?
    ): List<TemporalPattern> {
        data class Motif(val planet: Planet, val house: Int)

        val windows = linkedMapOf<Motif, MutableList<Int>>()
        dashaTimeline.getActiveDashaLords().take(3).forEach { (level, planet) ->
            val pos = chart.planetPositions.firstOrNull { it.planet == planet }
            val key = Motif(planet, pos?.house ?: 1)
            windows.getOrPut(key) { mutableListOf() } += when (level) {
                DashaCalculator.DashaLevel.MAHADASHA -> 0
                DashaCalculator.DashaLevel.ANTARDASHA -> 1
                else -> 2
            }
        }
        inferenceReport?.judgments?.currentPeriod?.transitActivations?.take(4)?.forEach { activation ->
            val key = Motif(activation.planet, activation.houseFromAscendant)
            windows.getOrPut(key) { mutableListOf() } += 3
        }

        return windows.entries
            // One window is an influence, not a pattern. Calling it one was the
            // reason this card felt like filler.
            .filter { it.value.distinct().size >= 2 }
            .map { (motif, slots) ->
                val distinct = slots.distinct().sorted()
                TemporalPattern(
                    motif = temporalMotifTitle(motif.planet),
                    motifNe = temporalMotifTitleNe(motif.planet),
                    supportingWindows = distinct.map { temporalWindowName(it) },
                    strength = (distinct.size * 26).coerceAtMost(95),
                    summary = "${temporalMotifBody(motif.planet)} Right now it is landing in ${houseTheme(motif.house)}, and it is running in ${joinReadable(distinct.map { temporalWindowName(it) })} at the same time -- which is usually the difference between a theme of the year and background noise.",
                    summaryNe = "${temporalMotifBodyNe(motif.planet)} अहिले यो ${houseThemeNe(motif.house)}मा आएर बसेको छ, र एकैपटक ${joinReadableNe(distinct.map { temporalWindowNameNe(it) })} मा चलिरहेको छ — वर्षको मुख्य विषय र पछाडिको हल्लाबीचको फरक प्रायः यही हो।"
                )
            }
            .sortedByDescending { it.strength }
            .take(5)
    }

    private fun temporalWindowName(slot: Int): String = when (slot) {
        0 -> "the long period you are in"
        1 -> "the sub-period inside it"
        2 -> "the short window running now"
        else -> "what is transiting overhead"
    }

    private fun temporalWindowNameNe(slot: Int): String = when (slot) {
        0 -> "तपाईं चलिरहनुभएको लामो दशा"
        1 -> "त्यसभित्रको अन्तर्दशा"
        2 -> "अहिले चलिरहेको छोटो अवधि"
        else -> "अहिलेको गोचर"
    }

    private fun joinReadable(items: List<String>): String = when (items.size) {
        0 -> ""
        1 -> items[0]
        2 -> "${items[0]} and ${items[1]}"
        else -> items.dropLast(1).joinToString(", ") + ", and " + items.last()
    }

    private fun joinReadableNe(items: List<String>): String = when (items.size) {
        0 -> ""
        1 -> items[0]
        2 -> "${items[0]} र ${items[1]}"
        else -> items.dropLast(1).joinToString(", ") + " र " + items.last()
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
                tension = "You succeed visibly, but the engine is quiet mastery and work nobody sees.",
                growthPath = "Lead from earned substance; do not trade depth for optics.",
                severity = StrengthLevel.STRONG
            )
        }
        if (marriage.relationshipStrength.value >= 3 && marriage.subdomains.any { it.nameEn == "Karmic pull" && it.score >= 70 } && marriage.subdomains.any { it.nameEn == "Emotional safety" && it.score < 55 }) {
            items += ContradictionInsight(
                tension = "The attraction can be strong while safety and steady bonding lag behind it.",
                growthPath = "Do not mistake karmic intensity for long-term suitability.",
                severity = StrengthLevel.STRONG
            )
        }
        if (wealth.wealthPotential.value >= 3 && wealth.subdomains.any { it.nameEn == "Income generation" && it.score >= 65 } && wealth.subdomains.any { it.nameEn == "Leverage / debt" && it.score >= 60 }) {
            items += ContradictionInsight(
                tension = "The wealth is real, but growth here tends to arrive with debt pressure or unstable expansion.",
                growthPath = "Prefer durable gain over forced scale.",
                severity = StrengthLevel.MODERATE
            )
        }
        if (spiritual.spiritualInclination.value >= 4 && wealth.wealthPotential.value >= 3) {
            items += ContradictionInsight(
                tension = "Material growth and spiritual deepening both show up, usually through phases of loss, simplification or revaluation.",
                growthPath = "Let meaning refine ambition rather than reject it.",
                severity = StrengthLevel.MODERATE
            )
        }
        inferenceReport?.judgments?.areas
            ?.filter { it.supportingEvidenceIds.isNotEmpty() && it.opposingEvidenceIds.isNotEmpty() }
            ?.take(3)
            ?.forEach { area ->
                items += ContradictionInsight(
                    tension = "${area.area.name.lowercase(Locale.US).replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }} shows both support and resistance right now.",
                    growthPath = "It goes better when you use what the chart gives without pretending it is free.",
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
                "The same difficult signatures keep repeating here — dusthana houses, the nodes, Saturn, strained lords. That is a real backlog, and it asks for deliberate repair rather than fear."
            } else if (index >= 40) {
                "There is a moderate backlog: recurring friction, delay and cleanup work that end up being part of how you grow."
            } else {
                "The karmic pressure is present but not the main story here. The lessons are real; they are not everything."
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
                reason = "You need steadier emotional footing before timing and judgement can work properly.",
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
                reason = "A strong Saturn works best when the structure stays a structure and does not harden into rigidity or despair.",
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
                reason = "The money pattern shows pressure from escalation, leverage, or forcing the gain too hard.",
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
            reason = "This lifts when the chart's best qualities are lived consistently rather than merely read.",
            recommendations = listOf(
                "Use truthfulness, clean routine, and purposeful restraint as baseline remedies.",
                "Anchor any remedy to the actual mechanism — affliction, weakness, excess, an unsettled mind, or drift — not to the name of the problem.",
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
        inferenceReport: CanonicalInferenceReport?
    ): LifeRoadmap {
        return LifeRoadmap(
            corePattern = inferenceReport?.judgments?.overview?.lifeTheme
                ?: "The core pattern is ${styleProfile.toneLabel.lowercase(Locale.US)} growth. ${character.temperamentProfile.integratedExpression}",
            growthMechanism = character.temperamentProfile.integratedExpression,
            currentTiming = inferenceReport?.judgments?.currentPeriod?.summary
                ?: "How this period goes depends on whether the running dasha is opening the promise or exposing the backlog.",
            leanInto = listOfNotNull(
                career.subdomains.maxByOrNull { it.score }?.let { "Lean into ${it.nameEn.lowercase(Locale.US)} while the timing supports it." },
                marriage.subdomains.firstOrNull { it.nameEn == "Emotional safety" }?.takeIf { it.score >= 55 }?.let { "Lean into steadier emotional safety instead of just intensity." },
                wealth.subdomains.firstOrNull()?.let { "Build durable value through ${it.nameEn.lowercase(Locale.US)}." }
            ).take(4),
            // No fallback to the temporal patterns: when there is no inference
            // report this list used to echo the Temporal patterns card above it
            // sentence for sentence. An empty list hides the row instead.
            ripeningNext = inferenceReport?.judgments?.timing?.favorableWindows?.take(3)?.map { it.summary }
                ?: emptyList()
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
            summaryEn = "$baseSummary The reading rests on houses ${houses.joinToString()} and on ${planets.joinToString { it.displayName }}, which give it ${strengthWord(net)} backing.",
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
            summaryEn = "$baseSummary Houses ${houses.joinToString()} and ${planets.joinToString { it.displayName }} are what has to deliver it, and their support is ${strengthWord(net)}.",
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
            summaryEn = "$baseSummary Behind it are houses ${houses.joinToString()} and ${planets.joinToString { it.displayName }}, carrying ${strengthWord(net)} support.",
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
            ZodiacSign.ARIES, ZodiacSign.LEO, ZodiacSign.SAGITTARIUS -> "direct, expressive and driven by an ideal"
            ZodiacSign.TAURUS, ZodiacSign.VIRGO, ZodiacSign.CAPRICORN -> "grounded, practical and reliable"
            ZodiacSign.GEMINI, ZodiacSign.LIBRA, ZodiacSign.AQUARIUS -> "talkative, sociable and mentally engaging"
            ZodiacSign.CANCER, ZodiacSign.SCORPIO, ZodiacSign.PISCES -> "perceptive, private and comfortable with intensity"
        }
        val modifier = when (seventhLordPos?.house ?: 7) {
            1, 7, 10 -> "with a presence people notice"
            4, 5, 9 -> "and supportive in a quiet, values-led way"
            6, 8, 12 -> "but carrying private burdens or an unfinished history"
            else -> "and adaptable about how life goes"
        }
        val venusText = venusPosition?.sign?.displayName?.let { "Venus in $it colours that further." } ?: ""
        return "Your partner is likely to be $style, $modifier. $venusText".trim()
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
        if (moon == null) return "The emotional reading here is drawn from the wider chart, because the Moon data is incomplete."
        return "Moon in ${moon.nakshatra.displayName} pada ${moon.nakshatraPada} gives perception a ${styleProfile.toneLabel.lowercase(Locale.US)} cast: you notice the repetition first, react through it, and build the meaning afterwards."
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
        Planet.SATURN -> "You read best in plain terms, with the consequences left in. "
        Planet.VENUS -> "You read through taste, harmony and what feels worth having. "
        Planet.MERCURY -> "You read through pattern and distinction, and you adapt fast. "
        Planet.JUPITER -> "You read through meaning and principle; the details matter less than what they add up to. "
        Planet.MARS -> "You read through force and risk, and you would rather meet a thing head on. "
        Planet.MOON -> "You read through feeling and memory, and you notice things coming round again. "
        else -> "This is read from evidence and from what has actually repeated in your life. "
    }

    private fun signApproachPhrase(sign: ZodiacSign): String = when (sign) {
        ZodiacSign.ARIES -> "you go first and ask afterwards"
        ZodiacSign.TAURUS -> "you hold still until the ground is solid"
        ZodiacSign.GEMINI -> "you talk it through and keep your options open"
        ZodiacSign.CANCER -> "you protect what matters and you forget nothing"
        ZodiacSign.LEO -> "you put your name on it"
        ZodiacSign.VIRGO -> "you fix what is nearly right"
        ZodiacSign.LIBRA -> "you weigh both sides before committing to either"
        ZodiacSign.SCORPIO -> "you test whether it is actually true"
        ZodiacSign.SAGITTARIUS -> "you need it to mean something, then you move toward it"
        ZodiacSign.CAPRICORN -> "you build slowly and expect to earn it"
        ZodiacSign.AQUARIUS -> "you stand slightly outside and see the whole system"
        ZodiacSign.PISCES -> "you absorb everything and sort it later"
    }

    private fun houseTheme(house: Int): String = when (house) {
        1 -> "your own body and presence"
        2 -> "money, family and what you say"
        3 -> "your own effort and the people beside you"
        4 -> "home and the feeling of being settled"
        5 -> "what you make and what you know"
        6 -> "work, conflict and the things you repair"
        7 -> "partnership and the people opposite you"
        8 -> "crisis, debt and what stays hidden"
        9 -> "belief, teachers and distance"
        10 -> "work and public standing"
        11 -> "income, networks and what you want"
        12 -> "solitude, expense and what you let go of"
        else -> "the ordinary business of living"
    }

    /** Ends in a noun so a Nepali postposition can attach directly. */
    private fun houseThemeNe(house: Int): String = when (house) {
        1 -> "तपाईंको आफ्नै शरीर र उपस्थिति"
        2 -> "पैसा, परिवार र तपाईंको बोली"
        3 -> "तपाईंको आफ्नै मेहनत र छेउका मानिस"
        4 -> "घर र बसेको अनुभूति"
        5 -> "तपाईंले बनाउने कुरा र तपाईंले जानेको कुरा"
        6 -> "काम, द्वन्द्व र तपाईंले मिलाउने कुरा"
        7 -> "साझेदारी र सामुन्नेका मानिस"
        8 -> "सङ्कट, ऋण र लुकेर रहने कुरा"
        9 -> "विश्वास, गुरु र दूरी"
        10 -> "काम र सार्वजनिक हैसियत"
        11 -> "आम्दानी, सञ्जाल र तपाईंको चाहना"
        12 -> "एकान्त, खर्च र छाड्ने कुरा"
        else -> "बाँच्ने दैनिक काम"
    }

    private fun temporalMotifTitle(planet: Planet): String = when (planet) {
        Planet.SATURN -> "Responsibility before authority"
        Planet.JUPITER -> "Growth that arrives through meaning"
        Planet.MARS -> "Pressure that forces a decision"
        Planet.VENUS -> "What things are worth to you"
        Planet.MERCURY -> "Working it out by thinking it through"
        Planet.MOON -> "Mood treated as information"
        Planet.SUN -> "Being seen, and being answerable"
        Planet.RAHU -> "Appetite, and the unconventional route"
        Planet.KETU -> "Cutting away what is already finished"
        else -> "A repeating emphasis"
    }

    private fun temporalMotifTitleNe(planet: Planet): String = when (planet) {
        Planet.SATURN -> "अधिकारभन्दा पहिले जिम्मेवारी"
        Planet.JUPITER -> "अर्थमार्फत आउने वृद्धि"
        Planet.MARS -> "निर्णय गर्नैपर्ने बनाउने दबाब"
        Planet.VENUS -> "कुनै कुरा तपाईंका लागि कति मूल्यको छ"
        Planet.MERCURY -> "सोचेर बाटो निकाल्ने बानी"
        Planet.MOON -> "मनको अवस्थालाई सूचना मान्ने बानी"
        Planet.SUN -> "देखिनु, र जवाफदेह हुनु"
        Planet.RAHU -> "भोक, र असामान्य बाटो"
        Planet.KETU -> "सकिइसकेको कुरा काटेर फाल्नु"
        else -> "दोहोरिइरहने एउटा जोड"
    }

    /** What the motif looks like from inside a life. Opens the body. */
    private fun temporalMotifBody(planet: Planet): String = when (planet) {
        Planet.SATURN -> "Things are being handed to you as duty before they are handed to you as permission."
        Planet.JUPITER -> "What opens for you opens because it means something, not because it was convenient."
        Planet.MARS -> "Situations keep reaching the point where waiting stops being an option."
        Planet.VENUS -> "You keep being asked what something is actually worth to you, in money and otherwise."
        Planet.MERCURY -> "The way through keeps turning out to be understanding it rather than forcing it."
        Planet.MOON -> "How you feel about things keeps turning out to be a reading rather than a reaction."
        Planet.SUN -> "You keep ending up the person whose name is on it."
        Planet.RAHU -> "You keep being pulled toward more than you were given, by routes nobody planned."
        Planet.KETU -> "Things keep falling away that you were not going to let go of voluntarily."
        else -> "One emphasis keeps returning."
    }

    private fun temporalMotifBodyNe(planet: Planet): String = when (planet) {
        Planet.SATURN -> "कुराहरू तपाईंलाई अनुमतिका रूपमा भन्दा पहिले कर्तव्यका रूपमा थमाइँदै छन्।"
        Planet.JUPITER -> "तपाईंका लागि जे खुल्छ, त्यो सजिलो भएर होइन, अर्थ भएर खुल्छ।"
        Planet.MARS -> "परिस्थिति बारम्बार त्यस्तो बिन्दुमा पुग्छ जहाँ पर्खनु विकल्प नै रहँदैन।"
        Planet.VENUS -> "यो कुरा तपाईंका लागि साँच्चै कति मूल्यको हो — पैसामा र अरू कुरामा — भनेर बारम्बार सोधिन्छ।"
        Planet.MERCURY -> "बाटो बारम्बार जोरजबरजस्तीले होइन, बुझेर नै निस्कन्छ।"
        Planet.MOON -> "तपाईंलाई कस्तो लाग्छ भन्ने कुरा प्रतिक्रिया होइन, एक किसिमको पढाइ भएर निस्कन्छ।"
        Planet.SUN -> "अन्ततः जसको नाम त्यसमा हुन्छ, त्यो तपाईं नै हुनुहुन्छ।"
        Planet.RAHU -> "पाएभन्दा बढीतर्फ तपाईं तानिनुहुन्छ, र त्यो पनि कसैले नसोचेको बाटोबाट।"
        Planet.KETU -> "आफैँ छाड्न नचाहेका कुराहरू बारम्बार हातबाट खस्दै जान्छन्।"
        else -> "एउटै जोड फर्केर आइरहन्छ।"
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
        Planet.SATURN -> "The shadow is rigidity: hardening yourself, fixating on the delay, staying loyal to a burden past the point where it helps."
        Planet.VENUS -> "The shadow is comfort-seeking: smoothing it over, choosing the pleasant version, keeping the peace instead of telling the truth."
        Planet.MERCURY -> "The shadow is over-analysis: breaking it into pieces, scattering, being clever where depth was what was needed."
        Planet.JUPITER -> "The shadow is inflation: promising more than you can carry, and being certain about things you have not lived."
        Planet.MARS -> "The shadow is over-force: escalating a fight, and acting before you know what it means."
        Planet.MOON -> "The shadow is over-absorption: judging by mood, and not being able to tell your feeling from the room's."
        else -> "The shadow shows up when the insight never reaches your conduct."
    }

    private fun integratedByStyle(planet: Planet?): String = when (planet) {
        Planet.SATURN -> "At its best this is mature discipline: steady under pressure, honest about the long horizon."
        Planet.VENUS -> "At its best this is refined relating: beauty with boundaries, connection led by what you actually value."
        Planet.MERCURY -> "At its best this is clear reasoning and language that makes life easier rather than cleverer."
        Planet.JUPITER -> "At its best this is wise expansion: growth with principle, generosity with discernment."
        Planet.MARS -> "At its best this is clean courage: decisive, strong, and not violent about it."
        Planet.MOON -> "At its best this is emotional intelligence: present, responsive, and still bounded."
        else -> "At its best this is awareness used to choose a better repetition."
    }

    private fun overexpressionRisk(planet: Planet): String = when (planet) {
        Planet.SATURN -> "rigidity, fear dressed up as patience, isolation, and duty that erases you"
        Planet.MARS -> "overforce, impatience, injury, and escalation nobody needed"
        Planet.RAHU -> "overreach, compulsion, volatility, and chasing growth with nothing holding it"
        Planet.SUN -> "pride, burnout, and taking up more room than the situation needs"
        Planet.VENUS -> "drift into comfort, appeasement, and quietly diluted standards"
        Planet.MERCURY -> "overthinking, scattering, and endless revision"
        Planet.MOON -> "emotional flooding, taking your mood for the truth, and depending on the atmosphere"
        Planet.JUPITER -> "overpromising, trusting too fast, and optimism that costs money"
        Planet.KETU -> "withdrawal past the point of use, disconnection, and detachment gone cold"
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
