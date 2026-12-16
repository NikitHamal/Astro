package com.jyotish.sakha.ephemeris.nativeanalysis

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.ephemeris.platform.EphemerisAssetSource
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
        assetSource: EphemerisAssetSource? = null,
        language: Language = Language.ENGLISH
    ): NativeAnalysisResult {
        val avasthas = AvasthaCalculator.analyzeAvasthas(chart, language)
        val avasthaByPlanet = avasthas.planetaryAvasthas.associateBy { it.planet }
        val ashtakavarga = AshtakavargaCalculator.calculateAshtakavarga(chart)
        val sav = ashtakavarga.sarvashtakavarga.binduMatrix
        val yogas = com.jyotish.sakha.ephemeris.YogaCalculator.calculateYogas(chart).allYogas
        val dashaTimeline = DashaCalculator.calculateDashaTimeline(chart)
        val inferenceReport = assetSource?.let {
            runCatching { CanonicalInferenceEngine.analyze(it, chart, language) }.getOrNull()
        }
        val positionsByPlanet = chart.planetPositions.associateBy { it.planet }
        val styleProfile = buildNarrativeStyleProfile(chart, avasthaByPlanet, inferenceReport, language)

        val character = analyzeCharacter(chart, avasthaByPlanet, sav, yogas, styleProfile, inferenceReport, language)
        val career = analyzeCareer(chart, avasthaByPlanet, sav, yogas, styleProfile, inferenceReport, dashaTimeline)
        val marriage = analyzeMarriage(chart, avasthaByPlanet, sav, yogas, styleProfile, inferenceReport, dashaTimeline)
        val health = analyzeHealth(chart, avasthaByPlanet, sav, yogas, styleProfile, inferenceReport)
        val wealth = analyzeWealth(chart, avasthaByPlanet, sav, yogas, styleProfile, inferenceReport, dashaTimeline)
        val education = analyzeEducation(chart, avasthaByPlanet, sav, yogas, styleProfile, inferenceReport)
        val spiritual = analyzeSpirituality(chart, avasthaByPlanet, sav, yogas, styleProfile, inferenceReport)

        val contradictions = buildContradictions(career, marriage, wealth, spiritual, inferenceReport, language)
        val temporalPatterns = buildTemporalPatterns(chart, dashaTimeline, inferenceReport)
        val karmicDebt = buildKarmicDebtProfile(chart, positionsByPlanet, avasthaByPlanet, language)
        val planetRegulation = buildPlanetRegulation(chart, avasthaByPlanet, language)
        val whatNotToForceNow = buildWhatNotToForceNow(inferenceReport, marriage, planetRegulation, language)
        val roadmap = buildRoadmap(
            styleProfile = styleProfile,
            character = character,
            career = career,
            marriage = marriage,
            wealth = wealth,
            spiritual = spiritual,
            inferenceReport = inferenceReport,
            language = language
        )

        val keyStrengths = identifyKeyStrengths(chart, character, career, wealth, spiritual)
        val keyChallenges = identifyKeyChallenges(marriage, career, karmicDebt, planetRegulation)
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
            contradictions = contradictions,
            styleProfile = styleProfile,
            karmicDebt = karmicDebt,
            planetRegulation = planetRegulation,
            roadmap = roadmap,
            whatNotToForceNow = whatNotToForceNow
        )
    }

    private fun analyzeCharacter(
        chart: VedicChart,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>,
        sav: Map<ZodiacSign, Int>,
        yogas: List<Yoga>,
        styleProfile: NarrativeStyleProfile,
        inferenceReport: CanonicalInferenceReport?,
        language: Language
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

        val kinds = temperamentKinds(chart)
        val temperamentProfile = buildTemperamentProfile(kinds, styleProfile, language)
        val lifeTheme = inferenceReport?.narratives?.overview?.lifeTheme ?: styleProfile.toneDescription
        val summaryEn = dedupeNarrative(
            buildString {
                append(NativeVoice.styleOpening(styleProfile.dominantPlanet, Language.ENGLISH))
                append("You meet the world through ${asc.displayName} rising: ${NativeVoice.signApproach(asc, Language.ENGLISH)}. ")
                moon?.let {
                    append("With the Moon in ${it.sign.displayName}: ${NativeVoice.emotion(kinds.emotion, Language.ENGLISH).replaceFirstChar { c -> c.lowercase(Locale.US) }} ")
                }
                lagnaLordPos?.let {
                    append("You grow by way of ${houseTheme(it.house)}, which is where your ascendant lord ${lagnaLord.displayName} sits. ")
                }
                append("Underneath all of it: ${lifeTheme.lowercase(Locale.US)}")
            }
        )
        val lifeThemeNe = inferenceReport?.narratives?.overview?.lifeTheme
            ?: NativeVoice.toneDescription(styleProfile.dominantPlanet, Language.NEPALI)
        val summaryNe = dedupeNarrative(
            buildString {
                append(NativeVoice.styleOpening(styleProfile.dominantPlanet, Language.NEPALI))
                append("तपाईं ${asc.getLocalizedName(Language.NEPALI)} लग्न बोकेर संसारसँग भेट्नुहुन्छ: ${NativeVoice.signApproach(asc, Language.NEPALI)}। ")
                moon?.let {
                    append("${it.sign.getLocalizedName(Language.NEPALI)} को चन्द्रमासहित — ${NativeVoice.emotion(kinds.emotion, Language.NEPALI)} ")
                }
                lagnaLordPos?.let {
                    append("तपाईंको वृद्धि ${houseThemeNe(it.house)}बाट हुन्छ, जहाँ लग्नेश ${lagnaLord.getLocalizedName(Language.NEPALI)} बसेको छ। ")
                }
                append("यी सबैको मुनि रहेको कुरा: $lifeThemeNe")
            }
        )

        return CharacterAnalysis(
            ascendantSign = asc,
            moonSign = moon?.sign ?: asc,
            sunSign = sun?.sign ?: asc,
            ascendantTrait = ascendantTraitKey(asc),
            moonTrait = moonTraitKey(moon?.sign ?: asc),
            nakshatraInfluence = buildNakshatraInfluence(moon, styleProfile, Language.ENGLISH),
            nakshatraInfluenceNe = buildNakshatraInfluence(moon, styleProfile, Language.NEPALI),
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
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Institutional ladder", "संस्थागत उन्नति", listOf(10, 6), listOf(Planet.SATURN, Planet.SUN, tenthLord), "You rise by staying inside a structure long enough to be trusted with it.", "कुनै संरचनाभित्र पर्याप्त समय टिकेपछि त्यसको जिम्मा पाउने गरी तपाईं माथि उठ्नुहुन्छ।"),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Entrepreneurship", "उद्यमशीलता", listOf(7, 3, 11), listOf(Planet.MARS, Planet.MERCURY, Planet.RAHU), "Working for yourself pays when nerve, timing and a real market line up at once.", "आफ्नै काम गर्दा त्यही बेला फल दिन्छ जब आँट, समय र साँचो बजार एकैपटक मिल्छन्।"),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Technical systems", "प्राविधिक प्रणाली", listOf(6, 10), listOf(Planet.MERCURY, Planet.SATURN, Planet.RAHU), "You are built for exact work: engineering, data, debugging, anything with a system to keep running.", "तपाईं ठ्याक्कै मिलाउनुपर्ने कामका लागि बनेको हुनुहुन्छ — इन्जिनियरिङ, डेटा, त्रुटि खोज्ने काम, वा चलिरहनुपर्ने कुनै पनि प्रणाली।"),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Teaching / advisory", "शिक्षण / परामर्श", listOf(5, 9, 10), listOf(Planet.JUPITER, Planet.MERCURY, Planet.SUN), "Teaching and explaining are live here, and you are better at it than you think.", "पढाउने र बुझाउने काम यहाँ जीवित छ, र तपाईं आफूले सोचेभन्दा यसमा राम्रो हुनुहुन्छ।"),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Creative public work", "रचनात्मक सार्वजनिक कार्य", listOf(5, 10, 11), listOf(Planet.VENUS, Planet.MOON, Planet.SUN), "You get seen through taste and storytelling, when there is an audience to feel it.", "रुचि र कथा भन्ने कलाबाट तपाईं देखिनुहुन्छ, जब त्यसलाई महसुस गर्ने दर्शक हुन्छन्।"),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Leadership", "नेतृत्व", listOf(10, 1, 9), listOf(Planet.SUN, Planet.MARS, Planet.JUPITER), "You lead when you are willing to say where you are going and then go there first.", "कहाँ जाँदै छु भनेर भन्न र त्यही बाटो पहिले आफैं हिँड्न तयार हुँदा तपाईं नेतृत्व गर्नुहुन्छ।"),
            scoreCareerSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Invisible back-end work", "पर्दापछाडिको काम", listOf(6, 8, 12), listOf(Planet.SATURN, Planet.KETU, Planet.MERCURY), "The work that suits you happens out of sight: repair, operations, mastery nobody applauds.", "तपाईंलाई सुहाउने काम आँखा नपर्ने ठाउँमा हुन्छ — मर्मत, सञ्चालन, र कसैले ताली नबजाउने दक्षता।")
        ).sortedByDescending { it.score }

        val favorableFields = subdomains.take(4).map { it.nameEn }
        val favorableFieldsNe = subdomains.take(4).map { it.nameNe }
        val indicators = buildCareerIndicators(subdomains)
        val reportTiming = inferenceReport?.narratives?.currentPeriod?.dashaEffect
        val currentTiming = reportTiming ?: "Whether your career moves now depends on whether the tenth-house planets are actually running."
        val currentTimingNe = reportTiming ?: "अहिले क्यारियर चल्छ कि चल्दैन भन्ने कुरा दशम भावका ग्रह साँच्चै चलिरहेका छन् कि छैनन् भन्नेमा भर पर्छ।"
        val summaryEn = dedupeNarrative(
            buildString {
                append(NativeVoice.styleOpening(styleProfile.dominantPlanet, Language.ENGLISH))
                append("Your work follows ${tenthLord.displayName}, which sits in house ${tenthLordPos?.house ?: 10}. ")
                append("The lines that actually open are ${subdomains.take(3).joinToString { it.nameEn.lowercase(Locale.US) }}. ")
                append("The career chart backs that with ${d10.ascendantSign.displayName} themes, so this is specific to you and not a generic reading. ")
                append(currentTiming)
            }
        )
        val summaryNe = dedupeNarrative(
            buildString {
                append(NativeVoice.styleOpening(styleProfile.dominantPlanet, Language.NEPALI))
                append("तपाईंको काम ${tenthLord.getLocalizedName(Language.NEPALI)} ले डोऱ्याउँछ, जुन ${NativeVoice.digits(tenthLordPos?.house ?: 10, Language.NEPALI)} भावमा बसेको छ। ")
                append("साँच्चै खुल्ने बाटाहरू ${joinReadableNe(subdomains.take(3).map { it.nameNe })} हुन्। ")
                append("दशमांश कुण्डलीले ${d10.ascendantSign.getLocalizedName(Language.NEPALI)} का विषयबाट त्यसलाई पुष्टि गर्छ, त्यसैले यो कसैलाई पनि मिल्ने सामान्य पढाइ होइन। ")
                append(currentTimingNe)
            }
        )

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
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Attraction style", "आकर्षण शैली", listOf(5, 7), listOf(Planet.VENUS, Planet.MARS), "What pulls you in is chemistry: you know within minutes, and you are usually right about the pull and wrong about the fit.", "तपाईंलाई तान्ने कुरा रसायन हो — केही मिनेटमै थाहा हुन्छ, र तानबारे तपाईं प्रायः ठीक हुनुहुन्छ भने मेलबारे प्रायः बेठीक।"),
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Pair-bonding style", "जोडी-बन्धन शैली", listOf(7, 2), listOf(seventhLord, Planet.MOON, Planet.VENUS), "What makes a bond hold for you is being read accurately, repeatedly, by someone who stays.", "टिक्ने बन्धन त्यतिबेला बन्छ जब टिकेर बस्ने कसैले तपाईंलाई बारम्बार ठीक गरी बुझ्छ।"),
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Conflict style", "द्वन्द्व शैली", listOf(6, 7), listOf(Planet.MARS, Planet.SATURN, Planet.RAHU), "This is how a fight goes here: how fast it heats, how long it is left sitting, and who provokes.", "यहाँ झगडा कसरी चल्छ भन्ने कुरा हो — कति छिटो तात्छ, कति लामो समय थन्किएर बस्छ, र उकास्ने को हुन्छ।"),
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Emotional safety", "भावनात्मक सुरक्षा", listOf(4, 7), listOf(Planet.MOON, Planet.VENUS), "You feel safe when someone answers, keeps their shape, and does not make you guess.", "कसैले जवाफ दिन्छ, आफ्नै रूप कायम राख्छ, र तपाईंलाई अनुमान लगाउन बाध्य पार्दैन भने तपाईं सुरक्षित महसुस गर्नुहुन्छ।"),
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Karmic pull", "कर्मिक तान", listOf(7, 8, 12), listOf(Planet.RAHU, Planet.KETU, Planet.SATURN), "This is the part that feels fated: compulsion, unfinished business, and intensity that changes you.", "यो भाग नियतिजस्तो लाग्छ — बाध्यता, अधुरो लेनदेन, र तपाईंलाई बदलिदिने तीव्रता।"),
            scoreRelationshipSubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Long-term viability", "दीर्घकालीन सम्भाव्यता", listOf(7, 2, 11), listOf(seventhLord, Planet.VENUS, Planet.JUPITER), "Whether it lasts comes down to shared values and whether the love is allowed to grow up.", "टिक्छ कि टिक्दैन भन्ने कुरा साझा मूल्य र मायालाई हुर्कन दिइन्छ कि दिइँदैन भन्नेमा आएर अडिन्छ।")
        ).sortedByDescending { it.score }
        val marriageYogas = yogas
            .filter { it.category in setOf(YogaCategory.CHANDRA_YOGA, YogaCategory.SPECIAL_YOGA, YogaCategory.RAJA_YOGA) }
            .sortedByDescending { it.strengthPercentage }
            .take(6)
        val timing = determineMarriageTiming(chart, seventhLordPos, avasthaByPlanet, seventhHouseBindus)
        val spouseNature = buildSpouseNature(chart, seventhLordPos, venusPosition, Language.ENGLISH)
        val spouseNatureNe = buildSpouseNature(chart, seventhLordPos, venusPosition, Language.NEPALI)
        val summaryEn = dedupeNarrative(
            buildString {
                append(NativeVoice.styleOpening(styleProfile.dominantPlanet, Language.ENGLISH))
                append("Start with what is strongest. ${subdomains.first().summaryEn} ")
                append("Where it strains: ${subdomains.firstOrNull { it.nameEn == "Conflict style" }?.summaryEn ?: "how heat and delay get handled"} ")
                append("Whether attraction turns into something that holds shows in the navamsha, and the timing right now ${if (areaScore >= 60) "supports it ripening" else "asks you to slow the pace"}. ")
            }
        )
        val summaryNe = dedupeNarrative(
            buildString {
                append(NativeVoice.styleOpening(styleProfile.dominantPlanet, Language.NEPALI))
                append("सबैभन्दा बलियो कुराबाट सुरु गरौं। ${subdomains.first().summaryNe} ")
                append("तनाव कहाँ छ भने: ${subdomains.firstOrNull { it.nameEn == "Conflict style" }?.summaryNe ?: "रिस र ढिलाइ कसरी सम्हालिन्छ भन्नेमा।"} ")
                append("आकर्षण टिक्ने कुरामा बदलिन्छ कि बदलिँदैन भन्ने नवांशमा देखिन्छ, र अहिलेको समयले ${if (areaScore >= 60) "त्यसलाई पाक्न साथ दिन्छ" else "गति सुस्त पार्न भन्छ"}। ")
            }
        )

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
        val concerns = identifyHealthConcerns(chart, asc, Language.ENGLISH)
        val concernsNe = identifyHealthConcerns(chart, asc, Language.NEPALI)
        val summaryEn = dedupeNarrative(
            buildString {
                append(NativeVoice.styleOpening(styleProfile.dominantPlanet, Language.ENGLISH))
                append("Your constitution follows your ascendant lord, and what wears it down shows in the sixth and eighth houses. ")
                append("The thing to actually watch is ${concerns.firstOrNull() ?: "keeping a regular rhythm"}. ")
                append("You do better with rhythm and early correction than with pushing through strain — pushing costs you more than it costs other people.")
            }
        )
        val summaryNe = dedupeNarrative(
            buildString {
                append(NativeVoice.styleOpening(styleProfile.dominantPlanet, Language.NEPALI))
                append("तपाईंको शारीरिक गठन लग्नेशको पछि लाग्छ, र त्यसलाई के कुराले खियाउँछ भन्ने षष्ठ र अष्टम भावमा देखिन्छ। ")
                append("साँच्चै ध्यान दिनुपर्ने कुरा ${concernsNe.firstOrNull() ?: "नियमित लय कायम राख्नु"} हो। ")
                append("जोर लगाएर धकेल्नुभन्दा लय मिलाउनु र समयमै सच्याउनुले तपाईंलाई बढी फाइदा गर्छ — धकेल्दा अरूलाई भन्दा तपाईंलाई बढी मोल पर्छ।")
            }
        )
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
            healthConcernsNe = concernsNe,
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
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Income generation", "आय सृजन", listOf(2, 11, 10), listOf(secondLord, eleventhLord, Planet.MERCURY), "You earn when what you make and where the money comes from are live at the same time.", "तपाईंले बनाउने कुरा र पैसा आउने ठाउँ एकैपटक जीवित हुँदा तपाईं कमाउनुहुन्छ।"),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Accumulation", "सञ्चय", listOf(2, 4, 11), listOf(Planet.JUPITER, Planet.SATURN, secondLord), "This is how much of what you earn you actually keep.", "कमाएकोमध्ये कति साँच्चै तपाईंसँग बाँकी रहन्छ, कुरा यति हो।"),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Liquidity", "तरलता", listOf(2, 3, 11), listOf(Planet.MOON, Planet.MERCURY), "This is how fast you can reach money when something goes wrong.", "केही बिग्रिँदा तपाईं कति छिटो पैसासम्म पुग्न सक्नुहुन्छ, यो त्यही हो।"),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Assets", "सम्पत्ति", listOf(4, 11), listOf(Planet.VENUS, Planet.MARS, Planet.JUPITER), "What you own grows through property and things that hold value, rather than through income.", "तपाईंको स्वामित्व आम्दानीबाट होइन, घरजग्गा र मूल्य टिकाउने वस्तुबाट बढ्छ।"),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Leverage / debt", "ऋण / लीभरेज", listOf(6, 8, 12), listOf(Planet.RAHU, Planet.SATURN, Planet.MARS), "This is how much of your growth is borrowed, and what that costs when the pace drops.", "तपाईंको वृद्धिमध्ये कति सापटीको हो, र गति घट्दा त्यसको मोल कति पर्छ भन्ने यही हो।"),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Speculation", "सट्टा", listOf(5, 8, 11), listOf(Planet.MERCURY, Planet.RAHU, Planet.JUPITER), "Speculation needs timing and a rule you keep. The appetite you already have.", "सट्टाका लागि समय र आफूले पालना गर्ने नियम चाहिन्छ। चाह त तपाईंसँग पहिल्यै छ।"),
            scoreMoneySubdomain(chart, avasthaByPlanet, inferenceReport, dashaTimeline, "Family-resource karma", "पारिवारिक स्रोत कर्म", listOf(2, 4, 8), listOf(Planet.MOON, secondLord, Planet.SATURN), "This is what family does to your money: funds it, drains it, or moves it around you.", "परिवारले तपाईंको पैसालाई के गर्छ भन्ने यही हो — जुटाइदिन्छ, सिध्याइदिन्छ, वा तपाईंको वरिपरि सारिदिन्छ।")
        ).sortedByDescending { it.score }
        val reportTiming = inferenceReport?.judgments?.currentPeriod?.summary
        val currentTiming = reportTiming ?: "Money arrives when the dasha and the transits agree. The promise on its own does not pay."
        val currentTimingNe = reportTiming ?: "दशा र गोचर दुवै मिलेपछि मात्र पैसा आउँछ। सम्भावना आफैंले भने तिर्दैन।"
        val summaryEn = dedupeNarrative(
            buildString {
                append(NativeVoice.styleOpening(styleProfile.dominantPlanet, Language.ENGLISH))
                append("Money is not one number here. Earning it, keeping it, reaching it, owning things and carrying debt are separate questions, and your chart answers them differently. ")
                append("The strongest of them are ${subdomains.take(3).joinToString { it.nameEn.lowercase(Locale.US) }}. ")
                append(currentTiming)
            }
        )
        val summaryNe = dedupeNarrative(
            buildString {
                append(NativeVoice.styleOpening(styleProfile.dominantPlanet, Language.NEPALI))
                append("धन यहाँ एउटै अंक होइन। कमाउनु, जोगाउनु, हात पार्नु, सम्पत्ति राख्नु र ऋण बोक्नु छुट्टाछुट्टै प्रश्न हुन्, र तपाईंको कुण्डलीले ती प्रश्नको फरक-फरक उत्तर दिन्छ। ")
                append("तीमध्ये बलियाहरू ${joinReadableNe(subdomains.take(3).map { it.nameNe })} हुन्। ")
                append(currentTimingNe)
            }
        )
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
                append(NativeVoice.styleOpening(styleProfile.dominantPlanet, Language.ENGLISH))
                append("How you learn follows Mercury and the fourth and fifth lords. ")
                append("You learn through ${NativeVoice.educationMode(mercuryPos?.sign, Language.ENGLISH)} — not by sitting still and taking it in. ")
                append("In Mercury's periods what you know turns usable, and you can hand it to someone else.")
            }
        )
        val summaryNe = dedupeNarrative(
            buildString {
                append(NativeVoice.styleOpening(styleProfile.dominantPlanet, Language.NEPALI))
                append("तपाईं कसरी सिक्नुहुन्छ भन्ने कुरा बुध र चौथो-पाँचौं भावका स्वामीले देखाउँछन्। ")
                append("तपाईं ${NativeVoice.educationMode(mercuryPos?.sign, Language.NEPALI)}बाट सिक्नुहुन्छ — चुपचाप बसेर ग्रहण गरेर होइन। ")
                append("बुधका दशामा तपाईंले जानेको कुरा काम लाग्ने बन्छ, र अर्कालाई सुम्पन सकिने हुन्छ।")
            }
        )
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
            favorableSubjects = favorableSubjects(chart, Language.ENGLISH),
            favorableSubjectsNe = favorableSubjects(chart, Language.NEPALI),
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
                append(NativeVoice.styleOpening(styleProfile.dominantPlanet, Language.ENGLISH))
                append("This is not escapism. It grows through ${houseTheme(chart.planetPositions.firstOrNull { it.planet == ninthLord }?.house ?: 9)}. ")
                append("The stronger pull is toward ${if (jupiterScore >= 60) "meaning, teachers and refinement" else "plain honesty, cutting back, and finishing what was left unfinished"}. ")
                inferenceReport?.narratives?.overview?.spiritualPath?.let { append(it) }
            }
        )
        val summaryNe = dedupeNarrative(
            buildString {
                append(NativeVoice.styleOpening(styleProfile.dominantPlanet, Language.NEPALI))
                append("यो भाग्ने बाटो होइन। यो ${houseThemeNe(chart.planetPositions.firstOrNull { it.planet == ninthLord }?.house ?: 9)}बाट हुर्कन्छ। ")
                append("बलियो तान ${if (jupiterScore >= 60) "अर्थ, गुरु र परिष्कारतिर" else "सादा इमानदारी, घटाउँदै जाने बानी र अधुरो छाडेको काम सक्नेतिर"} छ। ")
                inferenceReport?.narratives?.overview?.spiritualPath?.let { append(it) }
            }
        )
        return SpiritualAnalysis(
            ninthLord = ninthLord,
            twelfthLord = twelfthLord,
            ketuPosition = ketuPosition,
            jupiterStrength = strengthFromScore(jupiterScore),
            ninthHouseBindus = ninthBindus,
            spiritualYogas = yogas.filter { it.category == YogaCategory.SPECIAL_YOGA }.take(6),
            spiritualInclination = strengthFromScore(((jupiterScore + ninthBindus + areaScore(inferenceReport, LifeArea.SPIRITUAL).toInt()) / 3.0).roundToInt()),
            recommendedPractices = spiritualPractices(chart, styleProfile, Language.ENGLISH),
            recommendedPracticesNe = spiritualPractices(chart, styleProfile, Language.NEPALI),
            summaryEn = summaryEn,
            summaryNe = summaryNe
        )
    }

    private fun buildNarrativeStyleProfile(
        chart: VedicChart,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>,
        inferenceReport: CanonicalInferenceReport?,
        language: Language
    ): NarrativeStyleProfile {
        val weighted = listOf(Planet.SATURN, Planet.VENUS, Planet.MERCURY, Planet.JUPITER, Planet.MARS, Planet.MOON)
            .associateWith { planet ->
                chart.planetPositions.firstOrNull { it.planet == planet }?.let { planetScore(it, avasthaByPlanet[planet]) } ?: 0
            }
        val dominant = weighted.maxByOrNull { it.value }?.key
        val description = if (dominant == null) {
            inferenceReport?.narratives?.overview?.overallPath?.takeIf { it.isNotBlank() }
                ?: NativeVoice.toneDescription(null, language)
        } else {
            NativeVoice.toneDescription(dominant, language)
        }
        return NarrativeStyleProfile(
            dominantPlanet = dominant,
            toneLabel = NativeVoice.toneLabel(dominant, language),
            toneDescription = description
        )
    }

    /**
     * Which temperament each of the six axes falls on, with no words attached.
     *
     * The words live in NativeVoice, so the same chart can be described in
     * either language without the conditions being written out twice.
     */
    private data class TemperamentKinds(
        val cognition: NativeVoice.Cognition,
        val emotion: NativeVoice.Emotion,
        val dutyDesire: NativeVoice.DutyDesire,
        val attachment: NativeVoice.Attachment,
        val spirit: NativeVoice.Spirit
    )

    private fun temperamentKinds(chart: VedicChart): TemperamentKinds {
        val mercury = chart.planetPositions.firstOrNull { it.planet == Planet.MERCURY }
        val moon = chart.planetPositions.firstOrNull { it.planet == Planet.MOON }
        val saturn = chart.planetPositions.firstOrNull { it.planet == Planet.SATURN }
        val venus = chart.planetPositions.firstOrNull { it.planet == Planet.VENUS }
        val mars = chart.planetPositions.firstOrNull { it.planet == Planet.MARS }
        val jupiter = chart.planetPositions.firstOrNull { it.planet == Planet.JUPITER }

        return TemperamentKinds(
            cognition = when {
                mercury == null -> NativeVoice.Cognition.LIVED
                mercury.sign in listOf(ZodiacSign.GEMINI, ZodiacSign.VIRGO, ZodiacSign.AQUARIUS) -> NativeVoice.Cognition.SYSTEMS
                mercury.sign in listOf(ZodiacSign.CANCER, ZodiacSign.SCORPIO, ZodiacSign.PISCES) -> NativeVoice.Cognition.LAYERS
                else -> NativeVoice.Cognition.PRACTICAL
            },
            emotion = when {
                moon == null -> NativeVoice.Emotion.SITUATIONAL
                moon.sign in listOf(ZodiacSign.CANCER, ZodiacSign.TAURUS, ZodiacSign.PISCES) -> NativeVoice.Emotion.SOFT
                saturn != null && VedicAstrologyUtils.aspectsHouse(saturn.planet, saturn.house, moon.house) -> NativeVoice.Emotion.HELD
                mars != null && VedicAstrologyUtils.aspectsHouse(mars.planet, mars.house, moon.house) -> NativeVoice.Emotion.FAST
                else -> NativeVoice.Emotion.RHYTHM
            },
            dutyDesire = when {
                saturn != null && venus != null && VedicAstrologyUtils.areNaturalEnemies(saturn.planet, venus.planet) -> NativeVoice.DutyDesire.NEGOTIATED
                saturn != null && mars != null -> NativeVoice.DutyDesire.URGENCY
                else -> NativeVoice.DutyDesire.ALIGNED
            },
            attachment = when {
                moon?.sign in listOf(ZodiacSign.CANCER, ZodiacSign.PISCES) -> NativeVoice.Attachment.MERGING
                venus?.sign in listOf(ZodiacSign.LIBRA, ZodiacSign.TAURUS) -> NativeVoice.Attachment.STEADY
                saturn != null -> NativeVoice.Attachment.SLOW
                else -> NativeVoice.Attachment.ROOM
            },
            spirit = when {
                jupiter != null && jupiter.house in listOf(9, 12) -> NativeVoice.Spirit.MEANING
                chart.planetPositions.any { it.planet == Planet.KETU && it.house in listOf(8, 12) } -> NativeVoice.Spirit.RELEASE
                else -> NativeVoice.Spirit.REFLECTION
            }
        )
    }

    private fun buildTemperamentProfile(
        kinds: TemperamentKinds,
        styleProfile: NarrativeStyleProfile,
        language: Language
    ): TemperamentProfile = TemperamentProfile(
        cognitiveStyle = NativeVoice.cognition(kinds.cognition, language),
        emotionalRegulation = NativeVoice.emotion(kinds.emotion, language),
        dutyVsDesireConflict = NativeVoice.dutyDesire(kinds.dutyDesire, language),
        relationalAttachmentPattern = NativeVoice.attachment(kinds.attachment, language),
        ambitionStyle = NativeVoice.ambition(styleProfile.dominantPlanet, language),
        spiritualOrientation = NativeVoice.spirit(kinds.spirit, language),
        shadowExpression = NativeVoice.shadow(styleProfile.dominantPlanet, language),
        integratedExpression = NativeVoice.integrated(styleProfile.dominantPlanet, language)
    )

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

    /**
     * Attraction is running ahead of safety.
     *
     * Asked in two places, so it is asked once here. It used to be asked the
     * second time by searching the contradiction text for the word "safety",
     * which found nothing at all once that text could be Nepali.
     */
    private fun hasEmotionalSafetyGap(marriage: MarriageAnalysis): Boolean =
        marriage.relationshipStrength.value >= 3 &&
            marriage.subdomains.any { it.nameEn == "Karmic pull" && it.score >= 70 } &&
            marriage.subdomains.any { it.nameEn == "Emotional safety" && it.score < 55 }

    private fun buildContradictions(
        career: CareerAnalysis,
        marriage: MarriageAnalysis,
        wealth: WealthAnalysis,
        spiritual: SpiritualAnalysis,
        inferenceReport: CanonicalInferenceReport?,
        language: Language
    ): List<ContradictionInsight> {
        val items = mutableListOf<ContradictionInsight>()
        if (career.careerStrength.value >= 4 && career.subdomains.any { it.nameEn == "Invisible back-end work" && it.score >= 65 } && career.subdomains.any { it.nameEn == "Leadership" && it.score >= 60 }) {
            items += ContradictionInsight(
                tension = NativeVoice.tension(NativeVoice.Tension.QUIET_ENGINE, language),
                growthPath = NativeVoice.growthPath(NativeVoice.Tension.QUIET_ENGINE, language),
                severity = StrengthLevel.STRONG
            )
        }
        if (hasEmotionalSafetyGap(marriage)) {
            items += ContradictionInsight(
                tension = NativeVoice.tension(NativeVoice.Tension.KARMIC_PULL, language),
                growthPath = NativeVoice.growthPath(NativeVoice.Tension.KARMIC_PULL, language),
                severity = StrengthLevel.STRONG
            )
        }
        if (wealth.wealthPotential.value >= 3 && wealth.subdomains.any { it.nameEn == "Income generation" && it.score >= 65 } && wealth.subdomains.any { it.nameEn == "Leverage / debt" && it.score >= 60 }) {
            items += ContradictionInsight(
                tension = NativeVoice.tension(NativeVoice.Tension.LEVERAGED_GAIN, language),
                growthPath = NativeVoice.growthPath(NativeVoice.Tension.LEVERAGED_GAIN, language),
                severity = StrengthLevel.MODERATE
            )
        }
        if (spiritual.spiritualInclination.value >= 4 && wealth.wealthPotential.value >= 3) {
            items += ContradictionInsight(
                tension = NativeVoice.tension(NativeVoice.Tension.MEANING_AND_MONEY, language),
                growthPath = NativeVoice.growthPath(NativeVoice.Tension.MEANING_AND_MONEY, language),
                severity = StrengthLevel.MODERATE
            )
        }
        inferenceReport?.judgments?.areas
            ?.filter { it.supportingEvidenceIds.isNotEmpty() && it.opposingEvidenceIds.isNotEmpty() }
            ?.take(3)
            ?.forEach { area ->
                items += ContradictionInsight(
                    tension = NativeVoice.mixedAreaTension(area.area, language),
                    growthPath = NativeVoice.mixedAreaPath(language),
                    severity = if (area.resistanceScore > area.promiseScore) StrengthLevel.STRONG else StrengthLevel.MODERATE
                )
            }
        return items.distinctBy { it.tension }.take(6)
    }

    private fun buildKarmicDebtProfile(
        chart: VedicChart,
        positionsByPlanet: Map<Planet, PlanetPosition>,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>,
        language: Language
    ): KarmicDebtProfile {
        val signatures = mutableListOf<String>()
        var index = 0
        chart.planetPositions.filter { it.planet in Planet.MAIN_PLANETS && it.house in listOf(6, 8, 12) }.forEach {
            signatures += NativeVoice.signaturePlanetInHouse(it.planet, it.house, language)
            index += 8
        }
        listOf(6, 8, 12).forEach { house ->
            val lord = VedicAstrologyUtils.getHouseLord(chart, house)
            val lordPos = positionsByPlanet[lord]
            if (lordPos != null && planetScore(lordPos, avasthaByPlanet[lord]) < 45) {
                signatures += NativeVoice.signatureStrainedLord(house, lord, language)
                index += 12
            }
        }
        val saturn = positionsByPlanet[Planet.SATURN]
        val moon = positionsByPlanet[Planet.MOON]
        if (saturn != null && moon != null && VedicAstrologyUtils.aspectsHouse(saturn.planet, saturn.house, moon.house)) {
            signatures += NativeVoice.signatureSaturnOnMoon(language)
            index += 14
        }
        val rahu = positionsByPlanet[Planet.RAHU]
        val ketu = positionsByPlanet[Planet.KETU]
        if (rahu != null && rahu.house in listOf(1, 7, 8, 10)) {
            signatures += NativeVoice.signatureRahu(rahu.house, language)
            index += 10
        }
        if (ketu != null && ketu.house in listOf(8, 12)) {
            signatures += NativeVoice.signatureKetu(ketu.house, language)
            index += 8
        }
        val severity = strengthFromScore((index / 1.2).roundToInt())
        return KarmicDebtProfile(
            index = index.coerceIn(0, 100),
            severity = severity,
            signatures = signatures.distinct().take(8),
            summary = NativeVoice.karmicSummary(index, language)
        )
    }

    private fun buildPlanetRegulation(
        chart: VedicChart,
        avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>,
        language: Language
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
                    risk = NativeVoice.overexpressionRisk(pos.planet, language),
                    corrective = NativeVoice.integrated(pos.planet, language)
                )
            }
            .filter { it.isOverexpressed }
            .sortedByDescending { it.score }
            .take(5)
    }

    private fun buildRoadmap(
        styleProfile: NarrativeStyleProfile,
        character: CharacterAnalysis,
        career: CareerAnalysis,
        marriage: MarriageAnalysis,
        wealth: WealthAnalysis,
        spiritual: SpiritualAnalysis,
        inferenceReport: CanonicalInferenceReport?,
        language: Language
    ): LifeRoadmap {
        fun name(subdomain: SubdomainScore) =
            if (language == Language.NEPALI && subdomain.nameNe.isNotBlank()) subdomain.nameNe else subdomain.nameEn
        return LifeRoadmap(
            corePattern = inferenceReport?.judgments?.overview?.lifeTheme
                ?: NativeVoice.corePattern(styleProfile.toneLabel, character.temperamentProfile.integratedExpression, language),
            growthMechanism = character.temperamentProfile.integratedExpression,
            currentTiming = inferenceReport?.judgments?.currentPeriod?.summary
                ?: NativeVoice.currentTimingFallback(language),
            leanInto = listOfNotNull(
                career.subdomains.maxByOrNull { it.score }?.let { NativeVoice.leanIntoStrength(name(it), language) },
                marriage.subdomains.firstOrNull { it.nameEn == "Emotional safety" }?.takeIf { it.score >= 55 }?.let { NativeVoice.leanIntoSafety(language) },
                wealth.subdomains.firstOrNull()?.let { NativeVoice.buildDurableValue(name(it), language) }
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
        marriage: MarriageAnalysis,
        planetRegulation: List<PlanetRegulation>,
        language: Language
    ): List<String> {
        val items = mutableListOf<String>()
        val activeLords = inferenceReport?.judgments?.currentPeriod?.activeLords ?: emptyList()
        if (activeLords.any { it in listOf(Planet.SATURN, Planet.MARS, Planet.RAHU) }) {
            items += NativeVoice.doNotForce(NativeVoice.DoNotForce.SPEED, language)
        }
        if (hasEmotionalSafetyGap(marriage)) {
            items += NativeVoice.doNotForce(NativeVoice.DoNotForce.RELATIONSHIP_CERTAINTY, language)
        }
        if (planetRegulation.any { it.planet == Planet.SATURN }) {
            items += NativeVoice.doNotForce(NativeVoice.DoNotForce.SELF_HARDENING, language)
        }
        if (planetRegulation.any { it.planet == Planet.MARS || it.planet == Planet.RAHU }) {
            items += NativeVoice.doNotForce(NativeVoice.DoNotForce.ESCALATION, language)
        }
        if (inferenceReport?.judgments?.areas?.any { it.area == LifeArea.FINANCE && it.resistanceScore > it.promiseScore } == true) {
            items += NativeVoice.doNotForce(NativeVoice.DoNotForce.DEBT_EXPANSION, language)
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
        marriage: MarriageAnalysis,
        career: CareerAnalysis,
        karmicDebt: KarmicDebtProfile,
        planetRegulation: List<PlanetRegulation>
    ): List<TraitInfo> {
        val challenges = mutableListOf<TraitInfo>()
        if (karmicDebt.index >= 60) challenges += TraitInfo(StringKeyNative.CHALLENGE_RIGIDITY, karmicDebt.severity, Planet.SATURN)
        if (planetRegulation.any { it.planet == Planet.MARS }) challenges += TraitInfo(StringKeyNative.CHALLENGE_IMPULSIVENESS, StrengthLevel.MODERATE, Planet.MARS)
        if (planetRegulation.any { it.planet == Planet.MERCURY }) challenges += TraitInfo(StringKeyNative.CHALLENGE_RESTLESSNESS, StrengthLevel.MODERATE, Planet.MERCURY)
        // These two used to be found by searching the contradiction text for
        // the words "safety" and "visibility". The first stopped matching the
        // moment that text could be Nepali; the second never matched at all,
        // because no tension ever contained the word. Both now ask the chart.
        if (hasEmotionalSafetyGap(marriage)) {
            challenges += TraitInfo(StringKeyNative.CHALLENGE_OVERSENSITIVITY, StrengthLevel.MODERATE, Planet.MOON)
        }
        if (career.subdomains.any { it.nameEn == "Leadership" && it.score >= 60 } &&
            career.subdomains.any { it.nameEn == "Invisible back-end work" && it.score >= 65 }
        ) {
            challenges += TraitInfo(StringKeyNative.CHALLENGE_PRIDE, StrengthLevel.MODERATE, Planet.SUN)
        }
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
        baseSummary: String,
        baseSummaryNe: String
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
            summaryNe = "$baseSummaryNe यो पढाइ ${houses.joinToString { NativeVoice.digits(it, Language.NEPALI) }} भाव र ${planets.joinToString { it.getLocalizedName(Language.NEPALI) }} मा अडेको छ, जसले यसलाई ${strengthWordNe(net)} आधार दिन्छ।"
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
        baseSummary: String,
        baseSummaryNe: String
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
            summaryNe = "$baseSummaryNe यो पुऱ्याउने काम ${houses.joinToString { NativeVoice.digits(it, Language.NEPALI) }} भाव र ${planets.joinToString { it.getLocalizedName(Language.NEPALI) }} को हो, र तिनको साथ ${strengthWordNe(net)} छ।"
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
        baseSummary: String,
        baseSummaryNe: String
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
            summaryNe = "$baseSummaryNe यसको पछाडि ${houses.joinToString { NativeVoice.digits(it, Language.NEPALI) }} भाव र ${planets.joinToString { it.getLocalizedName(Language.NEPALI) }} छन्, जसको साथ ${strengthWordNe(net)} छ।"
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

    private fun buildSpouseNature(
        chart: VedicChart,
        seventhLordPos: PlanetPosition?,
        venusPosition: PlanetPosition?,
        language: Language
    ): String = NativeVoice.spouseNature(
        seventhSign = VedicAstrologyUtils.getHouseSign(chart, 7),
        seventhLordHouse = seventhLordPos?.house ?: 7,
        venusSign = venusPosition?.sign,
        language = language
    )

    private fun identifyHealthConcerns(chart: VedicChart, ascSign: ZodiacSign, language: Language): List<String> {
        val concerns = mutableListOf<String>()
        val sixthHousePlanets = chart.planetPositions.filter { it.house == 6 }
        val eighthHousePlanets = chart.planetPositions.filter { it.house == 8 }
        if (sixthHousePlanets.any { it.planet == Planet.SATURN }) concerns += NativeVoice.healthFlag(NativeVoice.HealthFlag.SATURN_SIXTH, language)
        if (sixthHousePlanets.any { it.planet == Planet.MARS }) concerns += NativeVoice.healthFlag(NativeVoice.HealthFlag.MARS_SIXTH, language)
        if (eighthHousePlanets.any { it.planet == Planet.RAHU || it.planet == Planet.KETU }) concerns += NativeVoice.healthFlag(NativeVoice.HealthFlag.NODE_EIGHTH, language)
        concerns += NativeVoice.healthForSign(ascSign, language)
        return concerns.distinct().take(4)
    }

    private fun favorableSubjects(chart: VedicChart, language: Language): List<String> {
        val mercury = chart.planetPositions.firstOrNull { it.planet == Planet.MERCURY }
        val jupiter = chart.planetPositions.firstOrNull { it.planet == Planet.JUPITER }
        val venus = chart.planetPositions.firstOrNull { it.planet == Planet.VENUS }
        val items = mutableListOf<String>()
        if (mercury?.sign in listOf(ZodiacSign.GEMINI, ZodiacSign.VIRGO, ZodiacSign.AQUARIUS)) items += NativeVoice.subjects(language, NativeVoice.SubjectGroup.ANALYTIC)
        if (jupiter?.sign in listOf(ZodiacSign.SAGITTARIUS, ZodiacSign.PISCES, ZodiacSign.CANCER)) items += NativeVoice.subjects(language, NativeVoice.SubjectGroup.PHILOSOPHIC)
        if (venus?.sign in listOf(ZodiacSign.TAURUS, ZodiacSign.LIBRA, ZodiacSign.PISCES)) items += NativeVoice.subjects(language, NativeVoice.SubjectGroup.AESTHETIC)
        if (items.isEmpty()) items += NativeVoice.subjects(language, NativeVoice.SubjectGroup.GENERAL)
        return items.distinct().take(5)
    }

    private fun spiritualPractices(chart: VedicChart, styleProfile: NarrativeStyleProfile, language: Language): List<String> {
        val practices = NativeVoice.practices(styleProfile.dominantPlanet, language).toMutableList()
        if (chart.planetPositions.any { it.planet == Planet.KETU && it.house in listOf(8, 12) }) {
            practices += NativeVoice.karmicCleanupPractice(language)
        }
        return practices.distinct().take(4)
    }

    private fun buildNakshatraInfluence(
        moon: PlanetPosition?,
        styleProfile: NarrativeStyleProfile,
        language: Language
    ): String = NativeVoice.nakshatraInfluence(
        nakshatra = moon?.nakshatra,
        pada = moon?.nakshatraPada ?: 0,
        toneLabel = NativeVoice.toneLabel(styleProfile.dominantPlanet, language),
        language = language
    )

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

    private fun dedupeNarrative(text: String): String {
        val seen = linkedSetOf<String>()
        // A danda ends a Nepali sentence, and stripping everything outside
        // [a-z0-9] reduced every Devanagari sentence to the same empty key --
        // which made the whole Nepali summary collapse to its first sentence.
        val sentences = text.split(Regex("(?<=[.!?\u0964])\\s+"))
        return sentences.filter { sentence ->
            val key = sentence.lowercase(Locale.US)
                .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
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
