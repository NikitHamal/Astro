package com.jyotish.sakha.ephemeris.inference

import com.jyotish.sakha.core.model.LifeArea
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.DivisionalChartType
import com.jyotish.sakha.ephemeris.VedicAstrologyUtils
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The Nepali voice of the prediction engine.
 *
 * [AstrologicalNarrativeRenderer] composes sentences rather than looking up
 * keys, and it said so plainly: making it bilingual was "a separate piece of
 * work". Until that work was done a Nepali reader opened Predictions and got
 * English paragraphs with Nepali planet names dropped into them — the worst of
 * both, and the single place in the app where the chosen language was simply
 * ignored.
 *
 * This is that second half. It is not a translation of the English file: an
 * English clause and its Nepali counterpart do not survive being swapped word
 * for word, because the verb moves to the end and the postposition decides how
 * the phrase before it has to be shaped. So the phrase tables here are written
 * for the Nepali sentence, not converted into it:
 *
 * - [houseArena] entries end in a noun, so a postposition ("मा", "बाट", "मार्फत")
 *   attaches without the phrase having to be rebuilt at the call site.
 * - [houseWork] entries end in the absolutive "-एर", so they read into
 *   "… बढ्छ" the way "grows by …" reads in English.
 * - [planetDrive] and [planetBeliefMode] are finite clauses; [planetGift],
 *   [planetPeriodAsk], [signManner] and [moonDecision] are whole sentences.
 *
 * The register is the app's: second person (तपाईं), everyday Nepali over
 * Sanskritised calques, the meaning before the mechanism, and the cost of a
 * strength named alongside it.
 */
internal object NepaliNarrativeRenderer {

    fun buildOverviewNarrative(
        context: AnalysisContext,
        overview: OverviewJudgment,
        karmicPatterns: List<KarmicPatternJudgment>
    ): OverviewNarrative {
        val ascendant = ZodiacSign.fromLongitude(context.chart.ascendant)
        val moon = context.positionsByPlanet[Planet.MOON]
        val lagnaLord = VedicAstrologyUtils.getHouseLord(context.chart, 1)
        val lagnaLordPos = context.positionsByPlanet[lagnaLord]
        val lagnaHouse = lagnaLordPos?.house ?: 1

        val overallPath = buildString {
            append("${signManner(ascendant)} ")
            append("त्यसभित्र, ${planetDrive(lagnaLord)}, र कुरा घुमिफिरी ${houseArena(lagnaHouse)}मै आइपुग्छ — यो तपाईंको लग्नेश ${lagnaLord.getLocalizedName(context.language)} हो, जो ${houseOrdinal(lagnaHouse)} भावमा बसेको छ। ")
            moon?.let { append(moonDecision(it.sign)) }
        }.trim()

        val keyStrengths = overview.dominantPlanets
            .map { planet -> planetGift(planet) }
            .distinct()

        val spiritualPath = buildString {
            val ninthLord = VedicAstrologyUtils.getHouseLord(context.chart, 9)
            val ninthPos = context.positionsByPlanet[ninthLord]
            append("तपाईंको विश्वास उत्तराधिकारमा पाइने कुरा होइन, आफैँ पुगेर बनाउने कुरा हो। ")
            append("${planetBeliefMode(ninthLord)}, र मन बदल्ने पाठहरू प्रायः ${houseArena(ninthPos?.house ?: 9)}बाट आइपुग्छन्। ")
            context.vargas[DivisionalChartType.D20_VIMSAMSA]?.let { d20 ->
                val d20NinthLord = divisionalHouseLord(d20.ascendantSign, 9)
                val d20Pos = d20.planetPositions.find { it.planet == d20NinthLord }
                if (d20Pos != null) {
                    append("तपाईंले नछाडी गर्ने कुनै पनि अभ्यास पनि त्यसरी नै गहिरिन्छ — ${houseArena(d20Pos.house)}बाट, कुनै नाटकीय बाटोबाट होइन।")
                }
            }
        }.trim()

        return OverviewNarrative(
            overallPath = overallPath,
            keyStrengths = keyStrengths.take(5),
            lifeTheme = overview.lifeTheme,
            spiritualPath = spiritualPath
        )
    }

    fun buildCurrentPeriodNarrative(
        context: AnalysisContext,
        judgment: CurrentPeriodJudgment
    ): CurrentPeriodNarrative {
        val currentMahadasha = context.dashaTimeline.currentMahadasha
        val currentAntardasha = context.dashaTimeline.currentAntardasha

        val dashaInfo = buildString {
            if (currentMahadasha != null) {
                append("${currentMahadasha.planet.getLocalizedName(context.language)} महादशा")
                if (currentAntardasha != null) append(" / ${currentAntardasha.planet.getLocalizedName(context.language)} अन्तर्दशा")
            } else {
                append("समय उपलब्ध छैन")
            }
        }

        val dashaEffect = buildString {
            if (judgment.activeLords.isNotEmpty()) {
                val strongest = judgment.activeLords.first()
                val house = context.positionsByPlanet[strongest]?.house
                append("${periodTone(judgment.overallEnergy)} ")
                if (house != null) {
                    append("तपाईंको ध्यान बारम्बार ${houseArena(house)}तिर तानिन्छ, र अहिले मेहनत सबैभन्दा छिटो नतिजामा बदलिने ठाउँ पनि त्यही हो — यो अवधि ${strongest.getLocalizedName(context.language)}ले ${houseOrdinal(house)} भावबाट चलाइरहेको छ। ")
                } else {
                    append("यो अवधि ${strongest.getLocalizedName(context.language)}ले चलाइरहेको छ। ")
                }
                append("${planetPeriodAsk(strongest)} ")
            }
            // The transit summaries used to be appended here as well. The
            // Current Period card prints them as rows directly underneath, so
            // the same two sentences appeared twice on one card.
        }.trim()

        val periodLabel = currentMahadasha
            ?.let { remainingLabel(it.getRemainingYears(context.dashaTimeline.nowInTimelineZone())) }
            ?: ""

        return CurrentPeriodNarrative(
            dashaInfo = dashaInfo,
            dashaEffect = dashaEffect,
            periodLabel = periodLabel
        )
    }

    /**
     * One life area, in a shape belonging to this area.
     *
     * Mirrors [AstrologicalNarrativeRenderer.buildAreaNarrative] field for
     * field and frame for frame: the same driver is picked, the same sentence
     * shape number is chosen, so the two languages vary together rather than
     * one being a fixed template while the other is not.
     */
    fun buildAreaNarrative(
        judgment: AreaJudgment,
        context: AnalysisContext,
        voice: NarrativeVoice
    ): AreaNarrative {
        val salt = judgment.area.name
        val driver = voice.fresh(
            judgment.houseLordAgendas.sortedByDescending { it.supportScore - it.resistanceScore }
        ) { "drive:${it.lord.name}:${it.occupiedHouse}" }
        val strain = judgment.houseLordAgendas.filter { it !== driver }.maxByOrNull { it.resistanceScore }
            ?: judgment.houseLordAgendas.maxByOrNull { it.resistanceScore }
        val activeLord = context.dashaTimeline.getActiveDashaLords(context.dashaTimeline.nowInTimelineZone())
            .map { it.second }
            .firstOrNull { planet -> judgment.houseLordAgendas.any { it.lord == planet } }
        val bestVarga = judgment.vargaAssessments.maxByOrNull { abs(it.score) }
        val corroborations = judgment.vargaAssessments.count { it.corroborates }
        val verdict = areaOpening(judgment.area, judgment.netScore, voice.frame(2, "$salt/verdict"))

        val headline = if (driver == null) verdict else {
            val arena = houseArena(driver.occupiedHouse)
            val lord = driver.lord.getLocalizedName(context.language)
            when (voice.frame(3, "$salt/headline")) {
                0 -> "$verdict यो तपाईंका लागि व्यवहारमा ${arena}बाट खुल्छ, किनभने ${lord}ले यसलाई त्यतै लैजान्छ।"
                1 -> "तपाईंका लागि यो सामान्य प्रश्न कहिल्यै होइन — यो ${arena}मै आएर अडिन्छ, र त्यहाँ यसलाई ${lord}ले पुर्‍याउँछ। $verdict"
                else -> "$verdict यहाँ जे हुन्छ, त्यो ${arena}हुँदै तपाईंसम्म आइपुग्छ, र अरू बाटोबाट धेरै कम आउँछ: यो हिस्सा ${lord}को हो, र त्यही त्यहाँ बसेको छ।"
            }
        }

        val nowArena = activeLord?.let { context.positionsByPlanet[it]?.house }?.let { houseArena(it) }
        val transit = context.transitPositions.entries
            .filter { (planet, _) -> planet in areaNarrativeDrivers(judgment) || planet in listOf(Planet.JUPITER, Planet.SATURN, Planet.RAHU, Planet.KETU) }
            .maxByOrNull { (_, pos) -> abs(transitHouseWeight(pos.planet, relativeHouse(ZodiacSign.fromLongitude(context.chart.ascendant), pos.sign))) }
        val transitHelps = transit?.let {
            transitHouseWeight(it.key, relativeHouse(ZodiacSign.fromLongitude(context.chart.ascendant), it.value.sign)) >= 0
        }
        val tone = shortTermTone(judgment)
        val shortTerm = when (voice.frame(3, "$salt/short")) {
            0 -> buildString {
                nowArena?.let { append("अहिले यो ${it}बाट चलिरहेको छ, त्यसैले जोड पनि त्यतै दिनुहोस्। ") }
                transitHelps?.let {
                    append(
                        if (it) "अहिले बाहिरको कुनै कुराले साथ दिइरहेको छ, अर्थात् लगाएको मेहनतले माग्नेभन्दा अलि छिटो नतिजा आइरहेको छ। "
                        else "अहिले यसमा बाहिरबाट घर्षण छ, त्यसैले प्रगति दिनुअघि सुधार मागिन्छ भन्ने मानेर हिँड्नुहोस्। "
                    )
                }
                append(tone)
            }
            1 -> buildString {
                append("$tone ")
                nowArena?.let { append("नजिकको काम ${it}मा छ — तपाईंको जीवनको यही हिस्साबाट यो अहिले चलिरहेको छ। ") }
                transitHelps?.let {
                    append(
                        if (it) "अहिलेलाई मौसम तपाईंको पक्षमा छ, र रहुन्जेल यसको उपयोग गर्नु बुद्धिमानी हो।"
                        else "मौसम पक्षमा छैन, त्यसैले घचेट्नुभन्दा बिग्रेको कुरा मिलाउनु ठीक हुन्छ।"
                    )
                }
            }
            else -> buildString {
                transitHelps?.let {
                    append(
                        if (it) "अहिले यहाँ परिस्थिति असामान्य रूपमा उदार छ। "
                        else "अहिले यहाँ परिस्थिति तपाईंको विपक्षमा काम गरिरहेको छ। "
                    )
                }
                nowArena?.let { append("जीवित रहेको कुरा ${it} हो, र आउने केही महिना वास्तवमा त्यहीँ तय हुन्छ। ") }
                append(tone)
            }
        }.trim()

        val mediumTerm = buildString {
            driver?.let { agenda ->
                val work = houseWork(agenda.occupiedHouse)
                append(
                    when (voice.frame(3, "$salt/medium")) {
                        0 -> "आउने केही वर्षमा यो कुनै मौका कुरेर होइन, $work बढ्छ। "
                        1 -> "आउने केही वर्षले यहाँ ठ्याक्कै एउटा कुरालाई मात्र फल दिन्छ: $work अघि बढ्नु। अरू कुनै कुराले यसलाई यति भरपर्दो गरी चलाउँदैन। "
                        else -> "यसलाई तीन-चार वर्ष $work दिनुभयो भने यसको रूप नै फेरिन्छ। बल्झिएका बेला मात्र हेर्नुभयो भने फेरिँदैन। "
                    }
                )
            }
            bestVarga?.let {
                append(
                    if (it.corroborates) "कुण्डलीका गहिरा तहहरू पनि यसैमा सहमत छन्, जसको अर्थ यो फुलाएर देखाइएको होइन, टिक्ने खालको हो। "
                    else "कुण्डलीका गहिरा तहहरूले यसमा सर्त थप्छन्, त्यसैले नतिजा सतहले देखाएभन्दा बढी सर्तमा भर पर्छ। "
                )
            }
        }.trim()

        val longTerm = buildString {
            append("${longRangeOutlook(judgment.promiseLevel, judgment.resistanceLevel)} ")
            append(
                if (corroborations >= 2)
                    "यो बग्दै जाने बनोट होइन, साँच्चैको विषयवस्तु हो — त्यसैले उमेरसँगै यो अझ छर्लङ्ग हुँदै जान्छ। "
                else
                    "सङ्केत आंशिक छ, अर्थात् यो कता पुग्छ भन्ने कुरा कुण्डलीभन्दा बढी तपाईंका छनोट र समयले तय गर्छ। "
            )
            append(netOutcomeNarrative(judgment.netScore))
        }.trim()

        val advice = buildString {
            driver?.let {
                append(
                    when (voice.frame(2, "$salt/advice")) {
                        0 -> "यहाँ तपाईं साँच्चै जे कुरामा राम्रो हुनुहुन्छ — ${planetStrengthClause(it.lord)} — त्यसैमा टेक्नुहोस्, र त्यसलाई ${houseArena(it.occupiedHouse)}तिर सोझ्याउनुहोस्। "
                        else -> "यहाँ तपाईंसँग काम लाग्ने बल हो ${planetStrengthClause(it.lord)}। त्यसलाई ${houseArena(it.occupiedHouse)}तिर सोझ्याउनुहोस् र यताउता छर्न छाड्नुहोस्। "
                    }
                )
            }
            if (judgment.area == LifeArea.SPIRITUAL && context.remedies.generalRecommendations.isNotEmpty()) {
                append("यहाँ तीव्रताभन्दा निरन्तरताले काम गर्छ।")
            }
        }.trim()

        val riskNote = buildString {
            strain?.let { append("${planetCost(it.lord)} ") }
            append(resistanceNote(judgment.resistanceLevel, judgment.area))
        }.trim()
        val riskFix = strain?.let { planetCorrection(it.lord) }
            ?: "यहाँ तपाईंले पन्छाउँदै आउनुभएको हिस्सा पहिले मिलाउनुहोस्; यो पर्खेर सस्तो हुँदैन।"
        val openingNote = buildString {
            driver?.let { append("${planetOpening(it.lord)} ") }
            append(
                if (corroborations >= 2) "कुण्डलीका एकभन्दा बढी तहले यहाँ उही कुरा भन्छन्, र यो भरपर्दो सङ्केतको सबैभन्दा नजिकको रूप हो।"
                else "कुण्डलीको एक हिस्साले मात्र यसलाई साथ दिन्छ, त्यसैले आफैँ टिक्छ भनेर पर्खनुभन्दा सोचेरै धकेल्दा यसले फल दिन्छ।"
            )
        }.trim()
        val openingMove = driver?.let { planetMove(it.lord) }
            ?: "यही महिना सुरु गर्न सकिने एउटा ठोस काम छान्नुहोस् र सुरु गर्नुहोस्।"

        val keyFactors = judgment.vargaAssessments
            .sortedByDescending { abs(it.score) }
            .take(3)
            .map { it.summary }
            .distinct()

        return AreaNarrative(
            area = judgment.area,
            headline = headline,
            shortTerm = shortTerm,
            mediumTerm = mediumTerm,
            longTerm = longTerm,
            advice = advice,
            keyFactors = keyFactors,
            riskNote = riskNote,
            riskFix = riskFix,
            openingNote = openingNote,
            openingMove = openingMove
        )
    }

    private fun divisionalHouseLord(ascendantSign: ZodiacSign, house: Int): Planet {
        val signNumber = ((ascendantSign.number + house - 2) % 12) + 1
        return ZodiacSign.entries.first { it.number == signNumber }.ruler
    }

    // -----------------------------------------------------------------------
    // Numbers, in the script the reader chose
    // -----------------------------------------------------------------------

    private fun digits(value: Int): String =
        value.toString().map { c -> if (c in '0'..'9') ('०' + (c - '0')) else c }.joinToString("")

    private fun remainingLabel(years: Double): String {
        if (years <= 0.0) return "अहिल्यै सकिँदै"
        val totalMonths = (years * 12).roundToInt()
        val wholeYears = totalMonths / 12
        val months = totalMonths % 12
        return when {
            wholeYears == 0 -> "यो अवधिमा ${digits(months)} महिना बाँकी"
            months == 0 -> "यो अवधिमा ${digits(wholeYears)} वर्ष बाँकी"
            else -> "यो अवधिमा ${digits(wholeYears)} वर्ष ${digits(months)} महिना बाँकी"
        }
    }

    /** Ordinal used before भाव, so it has to be the attributive form. */
    private fun houseOrdinal(house: Int): String = when (house) {
        1 -> "पहिलो"
        2 -> "दोस्रो"
        3 -> "तेस्रो"
        4 -> "चौथो"
        5 -> "पाँचौं"
        6 -> "छैटौं"
        7 -> "सातौं"
        8 -> "आठौं"
        9 -> "नवौं"
        10 -> "दशौं"
        11 -> "एघारौं"
        12 -> "बाह्रौं"
        else -> digits(house) + "औं"
    }

    // -----------------------------------------------------------------------
    // Tone
    // -----------------------------------------------------------------------

    private fun periodTone(energy: Double): String = when {
        energy >= 7.5 -> "यो तपाईंका खुला अवधिहरूमध्ये एक हो।"
        energy >= 6.0 -> "पहिलेभन्दा यो अवधिमा बढी ठाउँ छ।"
        energy >= 4.5 -> "यो अवधिले जति दिन्छ, उति नै माग्छ।"
        energy >= 3.0 -> "यो ढिलो र बढी माग गर्ने खण्ड हो।"
        else -> "यो अवधिले केही दिनुअघि मर्मत माग्छ।"
    }

    private fun shortTermTone(judgment: AreaJudgment): String = when {
        judgment.activationScore >= 1.4 && judgment.resistanceScore < 1.2 ->
            "सुरु गर्न राम्रो बेला कुरिरहनुभएको थियो भने त्यो बेला यही हो, र यो ढोका सधैंभरि खुला रहँदैन।"
        judgment.activationScore >= 0.4 ->
            "हलचल सम्भव छ, तर त्यो एउटै ठूलो धक्काबाट होइन — क्रम मिलाएर र सुरु गरेको काम टुंग्याएर आउँछ।"
        judgment.resistanceScore >= 2.0 ->
            "अहिले कुरा ढिलो छ, र जोड बढाउँदा घर्षण मात्र बढ्छ। पहिले बिग्रेको कुरा मिलाउनुहोस्।"
        else ->
            "यहाँ नाटकीय केही भइरहेको छैन, अर्थात् काम गरिरहेका कुरा सामान्य दैनिक छनोटहरू नै हुन्।"
    }

    private fun longRangeOutlook(promise: JudgmentLevel, resistance: JudgmentLevel): String {
        val base = when (promise) {
            JudgmentLevel.VERY_STRONG -> "जीवनभरिको हिसाबमा, तपाईं साँच्चै कतै पुग्न सक्ने ठाउँहरूमध्ये यो एक हो"
            JudgmentLevel.STRONG -> "जीवनभरिको हिसाबमा, यो तपाईंका लागि राम्रो हुँदै जान्छ"
            JudgmentLevel.MODERATE -> "जीवनभरिको हिसाबमा, यो तपाईंका लागि वास्तविक छ तर कहिल्यै आफैँ हुने खालको होइन"
            JudgmentLevel.MIXED -> "जीवनभरिको हिसाबमा, यो कहिले तात्छ कहिले सेलाउँछ"
            JudgmentLevel.STRAINED -> "जीवनभरिको हिसाबमा, यसले तपाईंलाई अरूलाई भन्दा बढी मूल्य तिराउँछ"
            JudgmentLevel.OBSTRUCTED -> "जीवनभरिको हिसाबमा, तपाईंलाई परेका गाह्रा कुराहरूमध्ये यो एक हो"
        }
        val tail = when (resistance) {
            JudgmentLevel.VERY_STRONG, JudgmentLevel.STRONG -> ", र यसको बाटोमा साँच्चैको अवरोध छ।"
            JudgmentLevel.MODERATE, JudgmentLevel.MIXED -> ", सामान्य जति अवरोध पार गर्नुपर्ने गरी।"
            else -> ", र एकपटक लागेपछि बाटोमा खासै केही उभिँदैन।"
        }
        return base + tail
    }

    private fun netOutcomeNarrative(score: Double): String = when {
        score >= 3.0 -> "जोडघटाउ गर्दा, जीवनका जुन भागमा तपाईं साँच्चै भर पर्न सक्नुहुन्छ, यो त्यसमध्ये एक हो।"
        score >= 1.25 -> "जोडघटाउ गर्दा, यहाँ लगातार गरेको मेहनत देखिने नतिजामा बदलिन्छ।"
        score > -0.8 -> "जोडघटाउ गर्दा यो मिश्रित छ, र नियतभन्दा समयले बढी निर्णय गर्छ।"
        score > -2.5 -> "जोडघटाउ गर्दा यो घर्षणबाट पाक्छ: इमानदार भएपछि मात्र राम्रो हुन्छ।"
        else -> "जोडघटाउ गर्दा यो एउटा चापबिन्दु हो, र यसलाई घचेट्नु होइन, फेरि बनाउनु पर्छ।"
    }

    /** The Nepali subject noun for an area. Opens a sentence. */
    private fun areaSubject(area: LifeArea): String = when (area) {
        LifeArea.CAREER -> "काम"
        LifeArea.RELATIONSHIPS -> "तपाईंका सबैभन्दा नजिकका मानिस"
        LifeArea.FINANCE -> "पैसा"
        LifeArea.HEALTH -> "तपाईंको स्वास्थ्य"
        LifeArea.EDUCATION -> "पढाइ"
        LifeArea.FAMILY -> "परिवार"
        LifeArea.SPIRITUAL -> "भित्री जीवन"
        LifeArea.PROPERTY -> "आफ्नो भन्ने ठाउँ हुनु"
        LifeArea.FOREIGN -> "जन्मेको ठाउँबाट टाढा बस्नु वा काम गर्नु"
        LifeArea.GENERAL -> "तपाईंको जीवनको बनोट"
    }

    /** Two phrasings per band, so ten area cards do not open on one sentence. */
    private fun areaOpening(area: LifeArea, netScore: Double, variant: Int): String {
        val subject = areaSubject(area)
        return when {
            netScore >= 1.25 ->
                if (variant == 0) "$subject यो कुण्डलीले साथ दिने कुराहरूमध्ये एक हो।"
                else "$subject को पछाडि कुण्डली छ, र यहाँका सबै कुराका हकमा यो भन्न मिल्दैन।"
            netScore > -0.8 ->
                if (variant == 0) "$subject आफैँ चल्ने कुरा होइन, तपाईंले हाँक्नुपर्ने कुरा हो।"
                else "$subject जता सोझ्यायो उतै जान्छ; छाडिदियो भने बहकिन्छ।"
            else ->
                if (variant == 0) "$subject कुण्डलीले तपाईंलाई मेहनत गराउने ठाउँ हो।"
                else "$subject सित्तैमा पाइएको कुरा होइन।"
        }
    }

    // -----------------------------------------------------------------------
    // The other end of the judgment: cost, correction, opening, move
    //
    // Written for the Challenges and Opportunities cards so those cards stop
    // borrowing the Life Areas paragraphs. [planetShadow] names the failure
    // mode; [planetCost] says what it costs, which is what a card headed
    // "challenge" is actually for.
    // -----------------------------------------------------------------------

    /** What this planet's failure mode costs. A full sentence. */
    private fun planetCost(planet: Planet): String = when (planet) {
        Planet.SUN -> "तपाईंको महँगो रूपलाई काम बन्नुभन्दा बढी कोठामा आफू सही ठहरिनु चाहिन्छ, र बिस्तारै मानिसहरूले तपाईंलाई नराम्रो खबर ल्याउन छाड्छन्।"
        Planet.MOON -> "एउटा नराम्रो हप्तालाई तपाईं निर्णय ठान्नुहुन्छ, र त्यही हप्ता गरिएका निर्णय पछि फर्काउनुपर्ने हुन्छ।"
        Planet.MARS -> "जाँच्नुअघि नै तपाईं वचन दिनुहुन्छ, अनि त्यो वचन जोगाउन लाग्ने खर्च गल्ती आफैँभन्दा ठूलो हुन्छ।"
        Planet.MERCURY -> "निर्णय गर्नुको साटो तपाईं खोजी गरिरहनुहुन्छ, र विश्लेषण सुधारिँदै गर्दा मौका बन्द हुन्छ।"
        Planet.JUPITER -> "अटाउनेभन्दा धेरै कुरामा तपाईं हुन्छ भन्नुहुन्छ, अनि मानेका सबै काम असी प्रतिशतमा सकिन्छन्।"
        Planet.VENUS -> "मेलमिलाप जोगाउनु चाहिनेभन्दा धेरै पर लैजानुहुन्छ, र नभनिएको कुरा झन् ठूलो हुँदै जान्छ।"
        Planet.SATURN -> "नआउने परिस्थिति कुरेर तपाईं बस्नुहुन्छ, र त्यो पर्खाइलाई सतर्कता भन्नुहुन्छ।"
        Planet.RAHU -> "यो नसकिँदै तपाईं अर्कोमा पुगिसक्नुभएको हुन्छ, त्यसैले नतिजाको साटो सुरुवातहरू थुप्रिन्छन्।"
        Planet.KETU -> "थाहा पाउनुअघि नै तपाईं हिँड्नुहुन्छ, र यो बन्थ्यो कि बन्दैनथ्यो भन्ने कहिल्यै थाहा हुँदैन।"
        else -> "यहाँ आफैँलाई अड्काउने तपाईंको तरिका तपाईंलाई राम्रोसँग थाहा छ।"
    }

    /** The counter-move, as something to do. */
    private fun planetCorrection(planet: Planet): String = when (planet) {
        Planet.SUN -> "तपाईंलाई हुँदैन भन्न पाउने एकजना मानिस राख्नुहोस्, र उसलाई त्यो भन्न सजिलो बनाइदिनुहोस्।"
        Planet.MOON -> "यसबारे तपाईंलाई कस्तो लाग्छ र तपाईं के गर्नुहुन्छ — यी दुईबीच एक दिनको फरक राख्नुहोस्।"
        Planet.MARS -> "ठ्याक्कै एक पाइला ढिलो हुनुहोस्: सधैँ छाड्ने गरेको जाँच गर्नुहोस्, अनि आफ्नै गतिमा बढ्नुहोस्।"
        Planet.MERCURY -> "त्यो दिनसम्म जति थाहा हुन्छ त्यतिमै निर्णय गर्ने मिति तोक्नुहोस्, र त्यो मिति नाघ्न नदिनुहोस्।"
        Planet.JUPITER -> "सामान्यतया लिने एउटा काममा नाइँ भन्नुहोस्, र त्यसको ठाउँमा अर्को नथप्नुहोस्।"
        Planet.VENUS -> "अप्ठ्यारो कुरा चाँडै भन्नुहोस्, कुराकानीले पुग्ने आकारमा छँदै।"
        Planet.SATURN -> "तयार नहुँदै सुरु गर्नुहोस् — तर यति सानो आकारमा कि तयार नहुनुले फरक नपरोस्।"
        Planet.RAHU -> "नयाँ केही थाल्नुअघि सुरु गरिसकेको एउटा काम सक्नुहोस्।"
        Planet.KETU -> "सामान्यतया हिँड्ने बिन्दु नाघेर यसमा टिक्नुहोस्, र पारिपट्टि के छ हेर्नुहोस्।"
        else -> "यहाँ पन्छाउँदै आउनुभएको हिस्सा मिलाउनुहोस्; यो पर्खेर सस्तो हुँदैन।"
    }

    /** What is genuinely available here when this planet is supported. */
    private fun planetOpening(planet: Planet): String = when (planet) {
        Planet.SUN -> "यहाँ पाइने कुरा हो हैसियत — काम जसको नाममा हुन्छ, त्यो मानिस बन्नु।"
        Planet.MOON -> "यहाँ पाइने कुरा हो विश्वास, जुन तपाईंले धेरैभन्दा छिटो पाउनुहुन्छ।"
        Planet.MARS -> "यहाँ पाइने कुरा हो अग्रता, किनभने अरू सोच्दै गर्दा तपाईं हिँडिसक्नुभएको हुन्छ।"
        Planet.MERCURY -> "यहाँ पाइने कुरा हो वरिपरिकाभन्दा बढी बुझेकोमा आउने बल।"
        Planet.JUPITER -> "यहाँ पाइने कुरा हो फैलावट: तपाईंले अहिले सोचेभन्दा यो धेरै टाढा पुग्छ।"
        Planet.VENUS -> "यहाँ पाइने कुरा हो — तपाईंले बनाएको कुराको हिस्सा बन्न मानिसहरू आफैँ चाहन्छन्।"
        Planet.SATURN -> "यहाँ पाइने कुरा हो टिकाउ, र त्यही कुराका लागि अरू कमैले बनाइरहेका छन्।"
        Planet.RAHU -> "यहाँ पाइने कुरा हो भित्र छिर्ने अनौठो बाटो, जुन प्रायः तपाईंका लागि खुला रहेको एउटै बाटो हुन्छ।"
        Planet.KETU -> "यहाँ पाइने कुरा हो सफा दृष्टि, किनभने यो कस्तो देखिनुपर्ने हो भन्नेमा तपाईंको मोह छैन।"
        else -> "यहाँ साँच्चै ठाउँ छ।"
    }

    /** The concrete move that takes it. */
    private fun planetMove(planet: Planet): String = when (planet) {
        Planet.SUN -> "पछाडिबाट चलाउनुको साटो एउटा काममा खुलेर आफ्नो नाम राख्नुहोस्।"
        Planet.MOON -> "नयाँ सम्बन्ध शून्यबाट बनाउनुभन्दा पहिल्यै भएको सम्बन्धलाई प्रयोग गर्नुहोस्।"
        Planet.MARS -> "यही हप्ता सुरु गर्न सकिने रूप छान्नुहोस् र सुरु गर्नुहोस्।"
        Planet.MERCURY -> "कुरा लेखेर त्यसमा काम गर्न सक्ने मानिससम्म पठाउनुहोस्।"
        Planet.JUPITER -> "योजनाको ठूलो रूप रोज्नुहोस्; सानो रूपमा पनि खर्च उस्तै पर्छ।"
        Planet.VENUS -> "यति राम्रो बनाउनुहोस् कि यसले आफैँ सिफारिस गरोस्, अनि मानिसलाई देख्न दिनुहोस्।"
        Planet.SATURN -> "नराम्रो महिनामा पनि धान्न सकिने तालिका बनाउनुहोस्, र त्यो नफेर्नुहोस्।"
        Planet.RAHU -> "जहाँ तपाईंको अझै कुनै हैसियत छैन, त्यहीँ गएर सुरु गर्नुहोस्।"
        Planet.KETU -> "बानीले मात्र बाँकी रहेका दुइटा जिम्मेवारी छाड्नुहोस्, र खाली भएको ठाउँ प्रयोग गर्नुहोस्।"
        else -> "यही महिना सुरु गर्न सकिने एउटा ठोस काम छान्नुहोस् र सुरु गर्नुहोस्।"
    }

    /** What the resistance level means here, in the reader's terms. */
    private fun resistanceNote(level: JudgmentLevel, area: LifeArea): String {
        val subject = areaSubject(area)
        return when (level) {
            JudgmentLevel.VERY_STRONG, JudgmentLevel.STRONG ->
                "यसमाथि, $subject मा तपाईंका लागि बनोटगत अवरोध छ — त्यसैले हरेक ढिलाइलाई नराम्रो भाग्य नठानी, काम हुनुपर्नेभन्दा ढिलो हुन्छ भनेरै योजना बनाउनुहोस्।"
            JudgmentLevel.MODERATE, JudgmentLevel.MIXED ->
                "यहाँको अवरोध बनोटगत होइन, सामान्य हो: ध्यान दिए हट्छ, तर निरन्तर ध्यान दिए मात्र।"
            else ->
                "बाटोमा अरू खासै केही छैन, अर्थात् यो अवरोध प्रायः आफैँले निम्त्याएको हो — र त्यसैले मिलाउन सकिने पनि।"
        }
    }

    // -----------------------------------------------------------------------
    // Houses: what they are, and what they ask
    // -----------------------------------------------------------------------

    /** Ends in a noun so a postposition can attach directly. */
    internal fun houseArena(house: Int): String = when (house) {
        1 -> "तपाईं को हुनुहुन्छ र आफूलाई कसरी प्रस्तुत गर्नुहुन्छ भन्ने कुरा"
        2 -> "तपाईंले कमाउने, जोगाउने र आफू आएको परिवार"
        3 -> "दोहोर्‍याउँदै सिप बन्ने काम"
        4 -> "घर, र त्यहाँ बसेको महसुस हुने कुरा"
        5 -> "तपाईंले बनाउने कुरा र जसका लागि बनाउनुहुन्छ ती मानिस"
        6 -> "तपाईंले बोक्ने र मिलाउने समस्या"
        7 -> "आमनेसामने हुने मानिससँगको लेनदेन"
        8 -> "अनुमति नमागी तपाईंलाई बदलिदिने घटना"
        9 -> "तपाईंको विश्वास र त्यो सिकाउने मान्छे"
        10 -> "संसारमा तपाईंले गर्ने काम र त्यसको मोल"
        11 -> "वरिपरिका मानिस र तिनबाट फर्केर आउने कुरा"
        12 -> "तपाईंले छाड्ने कुरा र एक्लै गर्ने काम"
        else -> "तपाईंका दिनहरूको सामान्य बनोट"
    }

    /** Ends in the absolutive "-एर", so it reads into "… बढ्छ". */
    private fun houseWork(house: Int): String = when (house) {
        1 -> "आफू को हुँ भन्ने टुंगो लगाएर र त्यसै अनुसार बाँचेर"
        2 -> "बनाएको कुरा खर्चेर होइन, जोगाएर"
        3 -> "एउटै कुरा सजिलो नहुन्जेल दोहोर्‍याएर"
        4 -> "उखेल्ने नियत नभएको जरा गाडेर"
        5 -> "केही बनाएर र त्यसमा आफ्नो नाम राखेर"
        6 -> "बिग्रेको कुरा महँगो हुनुअघि नै मिलाएर"
        7 -> "अरू मानिससँग काम गर्न सिकेर"
        8 -> "एउटा उथलपुथल खेपेर र त्यसले सिकाएको कुरा प्रयोग गरेर"
        9 -> "आफ्नो विश्वास व्यवहारमा टिक्छ कि टिक्दैन जाँचेर"
        10 -> "देखिने काम गरेर र त्यसको जिम्मा लिएर"
        11 -> "काम लाग्ने मानिसका लागि आफू पनि काम लाग्ने भएर"
        12 -> "अति कसेर समातेको कुनै कुरा छाडेर"
        else -> "नियमित सामान्य मेहनत गरेर"
    }

    // -----------------------------------------------------------------------
    // Planets: motive, capacity, failure mode
    // -----------------------------------------------------------------------

    /** A finite clause. Reads after "त्यसभित्र, …". */
    private fun planetDrive(planet: Planet): String = when (planet) {
        Planet.SUN -> "तपाईं निर्णय गर्ने मान्छे बन्न चाहनुहुन्छ, र मन परिनुभन्दा सम्मान पाउनु ठूलो ठान्नुहुन्छ"
        Planet.MOON -> "तपाईं कागज पढ्नुअघि कोठा पढ्नुहुन्छ, र मानिसको हेरचाह लगभग बानीले नै गर्नुहुन्छ"
        Planet.MARS -> "तपाईं पक्का नभएसम्म पर्खनुभन्दा गरेर सच्याउन रुचाउनुहुन्छ"
        Planet.MERCURY -> "कुनै कुरा नबुझी तपाईंलाई त्यसको माया लाग्दैन"
        Planet.JUPITER -> "तपाईं आफूले गरेको कामको अर्थ खोज्नुहुन्छ, र त्यसका लागि पैसा छाड्न पनि तयार हुनुहुन्छ"
        Planet.VENUS -> "तपाईं कुरा ठीक मात्र होइन, राम्रो पनि होस् भन्ने चाहनुहुन्छ, र नभएको बेला थाहा पाउनुहुन्छ"
        Planet.SATURN -> "तपाईं छिटो बनाएर पछि टाल्नुभन्दा बिस्तारै बनाएर टिकाउन रुचाउनुहुन्छ"
        Planet.RAHU -> "तपाईं पाएकोभन्दा बढी चाहनुहुन्छ, र त्यसका लागि नचिनेको ठाउँसम्म पुग्नुहुन्छ"
        Planet.KETU -> "अरूले समातिरहने कुरा तपाईं पटकपटक छाड्दै जानुहुन्छ"
        else -> "तपाईंको काम गर्ने आफ्नै तरिका छ"
    }

    /** A whole sentence. Used for the strengths list. */
    private fun planetGift(planet: Planet): String = when (planet) {
        Planet.SUN -> "अरू कोही अघि नसर्ने ठाउँमा तपाईं जिम्मा लिन सक्नुहुन्छ।"
        Planet.MOON -> "मानिसलाई के चाहिएको हो, तिनले भन्नुअघि नै तपाईंले थाहा पाउनुहुन्छ।"
        Planet.MARS -> "तपाईं सुरु गर्न सक्नुहुन्छ — जुन धेरैलाई सबैभन्दा गाह्रो पर्ने भाग हो।"
        Planet.MERCURY -> "अप्ठ्यारो कुरा तपाईं सजिलो पारेर भन्न सक्नुहुन्छ।"
        Planet.JUPITER -> "मानिसहरू तपाईंको सल्लाह मान्छन्, र प्रायः मानेकै ठीक हुन्छ।"
        Planet.VENUS -> "मानिस वरिपरि बस्न चाहने कुरा तपाईं बनाउन सक्नुहुन्छ।"
        Planet.SATURN -> "रुचि सकिएको धेरैपछि पनि तपाईं काम टुंग्याउनुहुन्छ।"
        Planet.RAHU -> "आफ्नो नभएको ठाउँमा पनि तपाईं काम चलाउन सक्नुहुन्छ।"
        Planet.KETU -> "तपाईं सफा तरिकाले छाड्न सक्नुहुन्छ, जुन धेरैले कहिल्यै सिक्दैनन्।"
        else -> "तपाईंको काम गर्ने आफ्नै तरिका छ।"
    }

    /** A noun phrase. Reads after "जे कुरामा तपाईं साँच्चै राम्रो हुनुहुन्छ — …". */
    private fun planetStrengthClause(planet: Planet): String = when (planet) {
        Planet.SUN -> "निर्णयको पछाडि उभिन सक्ने हुनु"
        Planet.MOON -> "नभनिएको आवश्यकता पढ्न सक्नु"
        Planet.MARS -> "सुरु गर्न सक्नु"
        Planet.MERCURY -> "अप्ठ्यारो कुरा सजिलो पार्न सक्नु"
        Planet.JUPITER -> "कठिन निर्णयमा मानिसले भरोसा गर्ने मान्छे हुनु"
        Planet.VENUS -> "वरिपरि बस्न मन लाग्ने कुरा बनाउन सक्नु"
        Planet.SATURN -> "रुचि सकिएपछि पनि टुंग्याउन सक्नु"
        Planet.RAHU -> "नचिनेको ठाउँमा पनि नअत्तालिई काम गर्न सक्नु"
        Planet.KETU -> "कहिले रोक्ने हो भन्ने थाहा हुनु"
        else -> "तपाईंको आफ्नै काम गर्ने तरिका"
    }

    /** The same capacity, failing. Takes "बाट" in the advice line. */
    private fun planetShadow(planet: Planet): String = when (planet) {
        Planet.SUN -> "नतिजाभन्दा आफू सही ठहरिनुको खाँचो"
        Planet.MOON -> "मनको अवस्थालाई तथ्य ठान्ने बानी"
        Planet.MARS -> "नजाँची हिँड्ने र पछि त्यही कदमको वकालत गर्ने बानी"
        Planet.MERCURY -> "गर्नुको साटो सोचिरहने बानी"
        Planet.JUPITER -> "अटाउनेभन्दा बढीलाई हुन्छ भन्ने बानी"
        Planet.VENUS -> "काम लाग्ने हद नाघेर पनि मिलाइरहने बानी"
        Planet.SATURN -> "कहिल्यै नआउने अनुकूल अवस्था कुरिरहने बानी"
        Planet.RAHU -> "यो नसकिँदै अर्कै कुरा चाहने बानी"
        Planet.KETU -> "हुन्थ्यो कि हुँदैनथ्यो थाहा नपाउँदै छाड्ने बानी"
        else -> "आफ्नै बाटोमा आफैँ उभिने तपाईंको चिरपरिचित तरिका"
    }

    /** What the current period asks, given who runs it. Whole sentences. */
    private fun planetPeriodAsk(planet: Planet): String = when (planet) {
        Planet.SUN -> "यसले तपाईंलाई अगाडि देखिन र गरेको कामको पछाडि उभिन भन्छ।"
        Planet.MOON -> "यसले अरू सबैको जस्तै आफ्नो पनि हेरचाह गर्न भन्छ।"
        Planet.MARS -> "यसलाई एउटा निर्णय चाहिएको छ, र नपाउन्जेल सोधिरहन्छ।"
        Planet.MERCURY -> "कागजी काम, कुराकानी र विस्तृत कुरा मिलाउँदा यसले फल दिन्छ।"
        Planet.JUPITER -> "योजनाको ठूलो संस्करणलाई हुन्छ भन्दा यसले फल दिन्छ।"
        Planet.VENUS -> "मानिसमाथि र कुरा कसरी बनाइएको छ भन्नेमा ध्यान दिँदा यसले फल दिन्छ।"
        Planet.SATURN -> "मन नलागेका दिनमा पनि उपस्थित हुँदा यसले फल दिन्छ।"
        Planet.RAHU -> "यसले तपाईंलाई नचिनेको ठाउँतिर घचेट्छ, र प्रायः जानु नै ठीक हुन्छ।"
        Planet.KETU -> "यसले कुरा खुइल्याउँछ, र जे बाँकी रहन्छ त्यही साँचो थियो।"
        else -> "यसले नियमित सामान्य काम माग्छ।"
    }

    /** How belief forms, for the ninth lord. A finite clause. */
    private fun planetBeliefMode(planet: Planet): String = when (planet) {
        Planet.SUN -> "आफ्नै जिम्मेवारीमा काम गरेको देखेपछि मात्र तपाईं त्यसलाई पत्याउनुहुन्छ"
        Planet.MOON -> "सुनेको कुराभन्दा आफूले साँचो भनी अनुभव गरेको कुरा तपाईं बढी पत्याउनुहुन्छ"
        Planet.MARS -> "कुनै विश्वासलाई तपाईं गरेर जाँच्नुहुन्छ र के भाँचिन्छ हेर्नुहुन्छ"
        Planet.MERCURY -> "कुनै विश्वास अपनाउनुअघि तपाईं त्यसलाई खोलेर हेर्नुहुन्छ"
        Planet.JUPITER -> "तपाईं सिकाइलाई गम्भीर रूपमा लिनुहुन्छ, र सही गुरुले तपाईंको बाटो नै बदलिदिन्छन्"
        Planet.VENUS -> "साँचो हुनुका साथै सुन्दर पनि भएको कुराले तपाईंलाई छिटो मनाउँछ"
        Planet.SATURN -> "गाह्रो अवस्था खेपेर बाँचेको कुरालाई मात्र तपाईं पत्याउनुहुन्छ"
        Planet.RAHU -> "तपाईंको विश्वास प्रायः आफू हुर्केको ठाउँभन्दा निकै बाहिरबाट आउँछ"
        Planet.KETU -> "धेरैजसो कुरामा तपाईंलाई पहिल्यै शंका हुन्छ, त्यसैले काम सिक्नु होइन, बिर्सनु हो"
        else -> "के पत्याउने भन्ने कुरा तपाईं आफ्नै समयमा टुंग्याउनुहुन्छ"
    }

    // -----------------------------------------------------------------------
    // Signs: manner and inner weather
    // -----------------------------------------------------------------------

    /** How you meet the world. Opens the overview, so a whole sentence. */
    private fun signManner(sign: ZodiacSign): String = when (sign) {
        ZodiacSign.ARIES -> "तपाईं पहिले हिँड्नुहुन्छ र बाँकी कुरा बाटैमा मिलाउनुहुन्छ।"
        ZodiacSign.TAURUS -> "तपाईं आफ्नै गतिमा हिँड्नुहुन्छ, र कसैले घचेटेर त्यो गति बदल्न सक्दैन।"
        ZodiacSign.GEMINI -> "तपाईं छिटो र जिज्ञासु हुनुहुन्छ, र एकैपटक एउटा मात्र कुराकानीमा बिरलै हुनुहुन्छ।"
        ZodiacSign.CANCER -> "तपाईंको मान्छेको सूची छोटो हुन्छ, र त्यसको रक्षा तपाईं गर्नुहुन्छ।"
        ZodiacSign.LEO -> "तपाईं ठाउँ ओगट्नुहुन्छ, र हराएर जानुभन्दा स्पष्ट देखिनु रुचाउनुहुन्छ।"
        ZodiacSign.VIRGO -> "कुरामा के बिग्रेको छ भन्ने तपाईंलाई देखिन्छ — आफ्नै कुरामा पनि।"
        ZodiacSign.LIBRA -> "परिस्थितिलाई के चाहिएको हो पढेर तपाईं आफूलाई मिलाउनुहुन्छ, कहिलेकाहीं आवश्यकभन्दा बढी।"
        ZodiacSign.SCORPIO -> "तपाईं थोरै मात्र देखाउनुहुन्छ र देखाएभन्दा धेरै देख्नुहुन्छ।"
        ZodiacSign.SAGITTARIUS -> "तपाईंलाई कतै पुग्नुपर्ने ठाउँ चाहिन्छ, र बाटैमा मनमा लागेको कुरा भनिहाल्नुहुन्छ।"
        ZodiacSign.CAPRICORN -> "वरिपरिका मानिसभन्दा तपाईं लामो खेल खेलिरहनुभएको छ।"
        ZodiacSign.AQUARIUS -> "अगाडिको मान्छेभन्दा पहिले तपाईंलाई प्रणाली देखिन्छ — जुन कहिले राम्रो, कहिले नराम्रो हुन्छ।"
        ZodiacSign.PISCES -> "कोठाको मनोभाव तपाईंले चाहे-नचाहे पनि सोसिहाल्नुहुन्छ।"
    }

    /** How decisions actually get made. A whole sentence about the Moon. */
    private fun moonDecision(sign: ZodiacSign): String = when (sign) {
        ZodiacSign.ARIES -> "तपाईंका निर्णय छिटो हुन्छन् र बचाउ पछि गरिन्छ।"
        ZodiacSign.TAURUS -> "तपाईं ढिलो निर्णय गर्नुहुन्छ, र गरिसकेपछि हल्लाउन निकै गाह्रो हुन्छ।"
        ZodiacSign.GEMINI -> "तपाईं बोल्दै निर्णय गर्नुहुन्छ, कहिलेकाहीं जो नजिक छ उसैसँग।"
        ZodiacSign.CANCER -> "किन भन्न सक्नुअघि नै कस्तो लाग्यो भन्ने आधारमा तपाईं निर्णय गर्नुहुन्छ।"
        ZodiacSign.LEO -> "तपाईंको निर्णयमा आत्मसम्मान सधैं उपस्थित हुन्छ, जुन सधैं गलत कुरा भने होइन।"
        ZodiacSign.VIRGO -> "तपाईं कमजोरी खोजेर निर्णय गर्नुहुन्छ, जसले तपाईंलाई सतर्क र प्रायः सही बनाउँछ।"
        ZodiacSign.LIBRA -> "अरूलाई के चाहिएको छ भन्नेसँग जोखेर तपाईं निर्णय गर्नुहुन्छ, र ध्यान दिनुपर्ने ठाउँ पनि त्यही हो।"
        ZodiacSign.SCORPIO -> "तपाईं गुपचुप निर्णय गर्नुहुन्छ र निकै ढिलो सुनाउनुहुन्छ।"
        ZodiacSign.SAGITTARIUS -> "तपाईं सहजज्ञानले निर्णय गर्नुहुन्छ र त्यसलाई सिद्धान्त भन्नुहुन्छ — प्रायः त्यो टिक्छ पनि।"
        ZodiacSign.CAPRICORN -> "तपाईं लागतको हिसाबले निर्णय गर्नुहुन्छ, र त्यसबारे आफूसँग इमानदार हुनुहुन्छ।"
        ZodiacSign.AQUARIUS -> "तपाईं केही पर उभिएर निर्णय गर्नुहुन्छ, जसले तपाईंलाई स्पष्ट र कहिलेकाहीं चिसो बनाउँछ।"
        ZodiacSign.PISCES -> "तपाईं वातावरण हेरेर निर्णय गर्नुहुन्छ, र प्रायः साँच्चैको कुनै सङ्केत नै समातिरहनुभएको हुन्छ।"
    }

    private fun areaNarrativeDrivers(judgment: AreaJudgment): List<Planet> {
        return judgment.houseLordAgendas.map { it.lord }.distinct()
    }

    private fun transitHouseWeight(planet: Planet, houseFromAsc: Int): Double = when (houseFromAsc) {
        1, 2, 3, 5, 9, 10, 11 -> if (planet in listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)) 0.8 else 0.35
        4, 7 -> if (planet in listOf(Planet.SATURN, Planet.RAHU, Planet.KETU, Planet.MARS)) -0.45 else 0.2
        6 -> if (planet in listOf(Planet.MARS, Planet.SATURN)) -0.3 else 0.05
        8, 12 -> -0.8
        else -> -0.15
    }

    private fun relativeHouse(fromSign: ZodiacSign, toSign: ZodiacSign): Int {
        return ((toSign.number - fromSign.number + 12) % 12) + 1
    }
}
