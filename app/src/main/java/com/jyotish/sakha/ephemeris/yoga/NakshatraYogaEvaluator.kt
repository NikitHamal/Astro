package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign

/**
 * Nakshatra Yoga Evaluator - Lunar Mansion Based Combinations
 *
 * This evaluator handles yogas formed based on Nakshatra (lunar mansion) positions.
 * Nakshatras are fundamental to Vedic astrology and provide deep insights into
 * personality, karma, and life patterns.
 *
 * Categories covered:
 * 1. Janma Nakshatra Yogas - Birth star combinations
 * 2. Moon Nakshatra Yogas - Lunar mansion patterns
 * 3. Nakshatra Lord Yogas - Based on Nakshatra ruling planets
 * 4. Nakshatra Pada Yogas - Quarter-based combinations
 * 5. Pushya Nakshatra Yogas - Auspicious star combinations
 * 6. Mula Nakshatra Yogas - Root star patterns
 * 7. Gandanta Yogas - Junction point combinations
 * 8. Abhijit Nakshatra - 28th nakshatra special combinations
 * 9. Nakshatra Compatibility Patterns
 * 10. Deity-based Nakshatra Yogas
 *
 * Based on classical texts:
 * - Brihat Parasara Hora Shastra (BPHS), Chapter 84-86
 * - Muhurta Chintamani
 * - Jataka Parijata, Chapter 2
 * - Hora Sara
 *
 * @author JyotishSakha
 */
class NakshatraYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.SPECIAL_YOGA

    // Nakshatra deity and ruling planet mapping
    private val nakshatraDeities = mapOf(
        Nakshatra.ASHWINI to "Ashwini Kumaras",
        Nakshatra.BHARANI to "Yama",
        Nakshatra.KRITTIKA to "Agni",
        Nakshatra.ROHINI to "Brahma",
        Nakshatra.MRIGASHIRA to "Soma",
        Nakshatra.ARDRA to "Rudra",
        Nakshatra.PUNARVASU to "Aditi",
        Nakshatra.PUSHYA to "Brihaspati",
        Nakshatra.ASHLESHA to "Nagas",
        Nakshatra.MAGHA to "Pitris",
        Nakshatra.PURVA_PHALGUNI to "Bhaga",
        Nakshatra.UTTARA_PHALGUNI to "Aryaman",
        Nakshatra.HASTA to "Savitar",
        Nakshatra.CHITRA to "Tvashtar",
        Nakshatra.SWATI to "Vayu",
        Nakshatra.VISHAKHA to "Indra-Agni",
        Nakshatra.ANURADHA to "Mitra",
        Nakshatra.JYESHTHA to "Indra",
        Nakshatra.MULA to "Nirriti",
        Nakshatra.PURVA_ASHADHA to "Apas",
        Nakshatra.UTTARA_ASHADHA to "Vishvadevas",
        Nakshatra.SHRAVANA to "Vishnu",
        Nakshatra.DHANISHTHA to "Vasus",
        Nakshatra.SHATABHISHA to "Varuna",
        Nakshatra.PURVA_BHADRAPADA to "Ajaikapada",
        Nakshatra.UTTARA_BHADRAPADA to "Ahirbudhnya",
        Nakshatra.REVATI to "Pushan"
    )

    // Nakshatra Gana (nature/temperament)
    private val nakshatraGana = mapOf(
        // Deva (Divine) Nakshatras
        Nakshatra.ASHWINI to "Deva",
        Nakshatra.MRIGASHIRA to "Deva",
        Nakshatra.PUNARVASU to "Deva",
        Nakshatra.PUSHYA to "Deva",
        Nakshatra.HASTA to "Deva",
        Nakshatra.SWATI to "Deva",
        Nakshatra.ANURADHA to "Deva",
        Nakshatra.SHRAVANA to "Deva",
        Nakshatra.REVATI to "Deva",
        // Manushya (Human) Nakshatras
        Nakshatra.BHARANI to "Manushya",
        Nakshatra.ROHINI to "Manushya",
        Nakshatra.ARDRA to "Manushya",
        Nakshatra.PURVA_PHALGUNI to "Manushya",
        Nakshatra.UTTARA_PHALGUNI to "Manushya",
        Nakshatra.PURVA_ASHADHA to "Manushya",
        Nakshatra.UTTARA_ASHADHA to "Manushya",
        Nakshatra.PURVA_BHADRAPADA to "Manushya",
        Nakshatra.UTTARA_BHADRAPADA to "Manushya",
        // Rakshasa (Demonic) Nakshatras
        Nakshatra.KRITTIKA to "Rakshasa",
        Nakshatra.ASHLESHA to "Rakshasa",
        Nakshatra.MAGHA to "Rakshasa",
        Nakshatra.CHITRA to "Rakshasa",
        Nakshatra.VISHAKHA to "Rakshasa",
        Nakshatra.JYESHTHA to "Rakshasa",
        Nakshatra.MULA to "Rakshasa",
        Nakshatra.DHANISHTHA to "Rakshasa",
        Nakshatra.SHATABHISHA to "Rakshasa"
    )

    override fun evaluate(context: YogaContext): List<Yoga> {
        val chart = context.wholeSignChart
        val yogas = mutableListOf<Yoga>()

        // 1. Janma Nakshatra Yogas
        yogas.addAll(evaluateJanmaNakshatraYogas(chart))

        // 2. Moon Nakshatra Special Yogas
        yogas.addAll(evaluateMoonNakshatraYogas(chart))

        // 3. Nakshatra Lord Position Yogas
        yogas.addAll(evaluateNakshatraLordYogas(chart))

        // 4. Gandanta Yogas
        yogas.addAll(evaluateGandantaYogas(chart))

        // 5. Pushkara Nakshatra Yogas
        yogas.addAll(evaluatePushkaraNakshatraYogas(chart))

        // 6. Planetary Nakshatra Combinations
        yogas.addAll(evaluatePlanetaryNakshatraYogas(chart))

        // 7. Nakshatra Gana Yogas
        yogas.addAll(evaluateNakshatraGanaYogas(chart))

        // 8. Deity-based Nakshatra Yogas
        yogas.addAll(evaluateDeityNakshatraYogas(chart))

        // 9. Nakshatra Tara Balance
        yogas.addAll(evaluateTaraBalanceYogas(chart))

        return YogaHelpers.applyShadbalaToYogas(yogas, context)
    }

    // ==================== JANMA NAKSHATRA YOGAS ====================

    private fun evaluateJanmaNakshatraYogas(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON } ?: return yogas
        val janmaNakshatra = moonPos.nakshatra

        // 1. Ashwini Nakshatra - Healing abilities
        if (janmaNakshatra == Nakshatra.ASHWINI) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(moonPos))
            yogas.add(Yoga(
                name = "Ashwini Janma Yoga",
                sanskritName = "अश्विनी जन्म योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "Your Moon is in Ashwini, the star of the divine physicians: you heal fast " +
                    "and you start fast.",
                effects = "Recovery is unusually quick here, physically and otherwise — you bounce " +
                    "where other people bruise, and you keep looking younger than you are. " +
                    "Medicine, healing and anything alternative draw you. The same speed makes " +
                    "you a brilliant starter and an unreliable finisher, because by the time the " +
                    "thing needs maintaining you have found something else.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MOON, Planet.KETU, "the instinct to begin something is strongest"),
                cancellationFactors = emptyList()
            ))
        }

        // 2. Rohini Nakshatra - Creativity and prosperity
        if (janmaNakshatra == Nakshatra.ROHINI) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(moonPos)) * 1.1
            yogas.add(Yoga(
                name = "Rohini Janma Yoga",
                sanskritName = "रोहिणी जन्म योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "Your Moon is in Rohini, its own favourite star: you make things that people " +
                    "want.",
                effects = "This is the most fertile of the lunar stars — beauty, imagination, romance, " +
                    "and a real ability to grow something from very little, sometimes literally " +
                    "in soil. Material comfort follows the creative work rather than competing " +
                    "with it. The cost is appetite: this star wants what it wants and does not " +
                    "much enjoy being told no.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceIn(10.0, 100.0)),
                strengthPercentage = strength.coerceIn(10.0, 100.0),
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MOON, "the creative and material life both open up"),
                cancellationFactors = emptyList()
            ))
        }

        // 3. Pushya Nakshatra - Most auspicious
        if (janmaNakshatra == Nakshatra.PUSHYA) {
            val strength = 85.0
            yogas.add(Yoga(
                name = "Pushya Janma Yoga",
                sanskritName = "पुष्य जन्म योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "Your Moon is in Pushya, which the classics call the most auspicious birth " +
                    "star there is.",
                effects = "What this star gives is the instinct to nourish — people come to you to be " +
                    "steadied, and you are trusted with things rather than chosen for them. " +
                    "Generosity and a genuine interest in what matters run through it. The Saturn " +
                    "rulership is the price: nothing here is quick, and you will be asked to " +
                    "carry more than your share before anyone notices.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.SATURN, "the nourishing side of you does its real work"),
                cancellationFactors = emptyList()
            ))
        }

        // 4. Magha Nakshatra - Royal and ancestral
        if (janmaNakshatra == Nakshatra.MAGHA) {
            val strength = 75.0
            yogas.add(Yoga(
                name = "Magha Janma Yoga",
                sanskritName = "मघा जन्म योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "Your Moon is in Magha, the star of the ancestors: you carry something that " +
                    "started before you.",
                effects = "There is a natural seniority here — you hold yourself like someone with a " +
                    "lineage behind them, and often there literally is one, including what it " +
                    "leaves you. Tradition, family history and inherited obligation all matter to " +
                    "you more than they do to your peers. The risk is living on borrowed standing " +
                    "instead of building your own.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.KETU, "the ancestral business comes due"),
                cancellationFactors = emptyList()
            ))
        }

        // 5. Mula Nakshatra - Transformative
        if (janmaNakshatra == Nakshatra.MULA) {
            val strength = 60.0
            yogas.add(Yoga(
                name = "Mula Janma Yoga",
                sanskritName = "मूल जन्म योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "Your Moon is in Mula, the root star: you cannot leave a thing until you know " +
                    "what is under it.",
                effects = "This star digs — you go for the cause rather than the symptom, which makes " +
                    "you excellent at research and difficult in ordinary conversation. Early life " +
                    "usually included an uprooting of some kind, and that is where the appetite " +
                    "comes from. What it costs is peace: a mind built to find the root does not " +
                    "stop when there is nothing wrong.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.KETU, "the digging and the upheaval both intensify"),
                cancellationFactors = listOf(
                    "The first pada carries a specific classical warning about the father — check the pada before reading it.",
                    "Traditional handling is Mula Shanti, particularly for a first child."
                )
            ))
        }

        // 6. Shravana Nakshatra - Learning
        if (janmaNakshatra == Nakshatra.SHRAVANA) {
            val strength = 80.0
            yogas.add(Yoga(
                name = "Shravana Janma Yoga",
                sanskritName = "श्रवण जन्म योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "Your Moon is in Shravana, the star of listening: you learn by hearing rather " +
                    "than reading.",
                effects = "Attention is the gift here — you remember what people said and how they said " +
                    "it, which makes you a natural student and eventually a natural teacher. " +
                    "Traditions get preserved through people like you. The limitation is " +
                    "originality: this star transmits beautifully and does not much want to " +
                    "invent.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MOON, "the learning and the teaching both open up"),
                cancellationFactors = emptyList()
            ))
        }

        // 7. Revati Nakshatra - Completion and spirituality
        if (janmaNakshatra == Nakshatra.REVATI) {
            val strength = 78.0
            yogas.add(Yoga(
                name = "Revati Janma Yoga",
                sanskritName = "रेवती जन्म योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "Your Moon is in Revati, the last star: you are the one who sees things " +
                    "safely to the end.",
                effects = "Protection is the instinct here — animals, children, travellers, anyone " +
                    "mid-journey — and completion is the theme, so you finish what others " +
                    "abandon. Foreign places and long journeys recur, often profitably. Being the " +
                    "last star, it also carries a real readiness to let go, which reads as " +
                    "gentleness and is sometimes just detachment.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MERCURY, "the journeys and the endings both arrive"),
                cancellationFactors = emptyList()
            ))
        }

        return yogas
    }

    // ==================== MOON NAKSHATRA SPECIAL YOGAS ====================

    private fun evaluateMoonNakshatraYogas(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON } ?: return yogas
        val janmaNakshatra = moonPos.nakshatra

        // 1. Abhukta Mula Dosha - Moon in first 4 ghatis of Mula
        if (janmaNakshatra == Nakshatra.MULA) {
            val degreeInNakshatra = (moonPos.longitude % (360.0 / 27.0))
            if (degreeInNakshatra < 3.333) { // First pada
                val strength = 55.0
                yogas.add(Yoga(
                    name = "Abhukta Mula Dosha",
                    sanskritName = "अभुक्त मूल दोष",
                    category = YogaCategory.NEGATIVE_YOGA,
                    planets = listOf(Planet.MOON),
                    houses = listOf(moonPos.house),
                    description = "Your Moon is in the first quarter of Mula, the stretch classical texts " +
                        "single out for caution.",
                    effects = "The traditional warning attaches to the father or the in-laws, and the " +
                        "honest reading is that something in the family structure is under strain " +
                        "around your birth rather than caused by it. What this position reliably " +
                        "produces is growth through difficulty — the depth is real and it is paid " +
                        "for. Mula Shanti is the classical handling and it is worth doing for the " +
                        "family's sake as much as your own.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = false,
                    activationPeriod = YogaVoice.window(Planet.KETU, "this is most live, alongside the earliest years"),
                    cancellationFactors = listOf(
                        "Jupiter's aspect takes much of this off.",
                        "A strong ninth lord protects the father specifically.",
                        "Mula Shanti is the traditional remedy here."
                    )
                ))
            }
        }

        // 2. Ganda Nakshatra - Junction stars
        val gandaNakshatras = listOf(Nakshatra.ASHLESHA, Nakshatra.JYESHTHA)
        if (janmaNakshatra in gandaNakshatras) {
            val strength = 50.0
            yogas.add(Yoga(
                name = "Ganda Nakshatra Yoga",
                sanskritName = "गंड नक्षत्र योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "Your Moon is in a knot star, where two signs meet: your inner life has a " +
                    "seam in it.",
                effects = "Ganda stars produce sharp, layered people — you read situations several " +
                    "moves ahead and you keep most of it to yourself. That combination can be " +
                    "used to steer other people or can leave you steered by them, and which " +
                    "happens depends largely on whether you are being honest about your own " +
                    "motives. The intelligence is not in question; the openness is.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = "Mercury periods are when the sharpness and the secrecy both come forward.",
                cancellationFactors = listOf(
                    "Jupiter's aspect converts the sharpness into judgement.",
                    "A regular practice gives the intensity somewhere to go besides other people."
                )
            ))
        }

        // 3. Shubha Nakshatra Yoga - Moon in very auspicious nakshatras
        val shubhaNakshatras = listOf(
            Nakshatra.ROHINI, Nakshatra.MRIGASHIRA, Nakshatra.PUSHYA,
            Nakshatra.UTTARA_PHALGUNI, Nakshatra.HASTA, Nakshatra.SWATI,
            Nakshatra.ANURADHA, Nakshatra.UTTARA_ASHADHA, Nakshatra.SHRAVANA,
            Nakshatra.DHANISHTHA, Nakshatra.UTTARA_BHADRAPADA, Nakshatra.REVATI
        )
        if (janmaNakshatra in shubhaNakshatras && YogaHelpers.getMoonPhaseStrength(moonPos, chart) > 0.5) {
            val strength = 75.0
            yogas.add(Yoga(
                name = "Shubha Nakshatra Yoga",
                sanskritName = "शुभ नक्षत्र योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "You were born under a waxing Moon in a favourable star: the baseline of your " +
                    "life is kind.",
                effects = "Things tend to go well here without dramatic intervention — decent " +
                    "character, relationships that hold, and an absence of the crises that shape " +
                    "other people's twenties. What you start generally finishes. It is a quiet " +
                    "advantage, and the cost of a quiet advantage is that you will underestimate " +
                    "how much of your steadiness was given rather than built.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = "Moon periods and the periods of your birth star's lord are when this is most " +
                    "obvious.",
                cancellationFactors = emptyList()
            ))
        }

        return yogas
    }

    // ==================== NAKSHATRA LORD YOGAS ====================

    private fun evaluateNakshatraLordYogas(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON } ?: return yogas
        val janmaNakshatra = moonPos.nakshatra

        // Get nakshatra lord
        val nakshatraLord = janmaNakshatra.ruler
        val lordPos = chart.planetPositions.find { it.planet == nakshatraLord } ?: return yogas

        // 1. Nakshatra Lord in Kendra
        if (lordPos.house in listOf(1, 4, 7, 10)) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(moonPos, lordPos))
            yogas.add(Yoga(
                name = "Nakshatra Pati Kendra Yoga",
                sanskritName = "नक्षत्र पति केंद्र योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON, nakshatraLord),
                houses = listOf(moonPos.house, lordPos.house),
                description = "The lord of your birth star holds one of the chart's four corners: your mind " +
                    "has a floor under it.",
                effects = "Emotional steadiness here is structural rather than achieved — what you " +
                    "undertake tends to hold, and your peace of mind is not the first thing to go " +
                    "when circumstances turn. That stability is the whole gift. What it does not " +
                    "supply is urgency, since nothing is pressing you from underneath.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(nakshatraLord, "the steadiness pays off most visibly"),
                cancellationFactors = emptyList()
            ))
        }

        // 2. Nakshatra Lord in Trikona
        if (lordPos.house in listOf(5, 9)) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(moonPos, lordPos))
            yogas.add(Yoga(
                name = "Nakshatra Pati Trikona Yoga",
                sanskritName = "नक्षत्र पति त्रिकोण योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON, nakshatraLord),
                houses = listOf(moonPos.house, lordPos.house),
                description = "The lord of your birth star sits in a fortune house: your instincts are " +
                    "pointed the right way.",
                effects = "Good fortune here arrives through the qualities your birth star already " +
                    "gives you rather than despite them — education and children if it is the " +
                    "fifth house, teachers and belief if it is the ninth. It is luck that fits, " +
                    "which is rarer than luck. The limit is reach: this supports what you already " +
                    "are instead of expanding it.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(nakshatraLord, "the fortune reaches you"),
                cancellationFactors = emptyList()
            ))
        }

        // 3. Nakshatra Lord Debilitated
        if (YogaHelpers.isDebilitated(lordPos) && !YogaHelpers.hasNeechaBhanga(lordPos, chart)) {
            val strength = 45.0
            yogas.add(Yoga(
                name = "Nakshatra Pati Neecha Yoga",
                sanskritName = "नक्षत्र पति नीच योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.MOON, nakshatraLord),
                houses = listOf(lordPos.house),
                description = "The lord of your birth star is debilitated, so peace of mind is work rather " +
                    "than a given.",
                effects = "Whatever your birth star promises still arrives here, it just charges more — " +
                    "the emotional baseline runs lower, and the qualities that should come " +
                    "naturally have to be practised instead. What that builds is a mind you can " +
                    "actually trust, because none of it was inherited. Reading the difficulty as " +
                    "a verdict on yourself is the only real trap.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = YogaVoice.window(nakshatraLord, "the extra effort is required rather than optional"),
                cancellationFactors = listOf(
                    "If Neecha Bhanga applies, this cancels — check the sign lord before accepting the reading.",
                    "Jupiter's aspect takes much of the weight off."
                )
            ))
        }

        // 4. Nakshatra Lord Exalted
        if (YogaHelpers.isExalted(lordPos)) {
            val strength = 85.0
            yogas.add(Yoga(
                name = "Nakshatra Pati Uccha Yoga",
                sanskritName = "नक्षत्र पति उच्च योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON, nakshatraLord),
                houses = listOf(lordPos.house),
                description = "The lord of your birth star is exalted: your instincts run at full strength.",
                effects = "Emotional resilience here is unusual — you hold up under things that flatten " +
                    "other people, and the qualities your birth star gives arrive fully formed " +
                    "rather than needing development. Prosperity tends to follow the star's own " +
                    "significations. The exposure is that you will assume other people have the " +
                    "same reserves and be impatient when they do not.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(nakshatraLord, "this delivers at its best"),
                cancellationFactors = emptyList()
            ))
        }

        // 5. Nakshatra Lord conjunct Moon
        if (YogaHelpers.areConjunct(moonPos, lordPos)) {
            val strength = 75.0
            yogas.add(Yoga(
                name = "Nakshatra Pati Chandra Yoga",
                sanskritName = "नक्षत्र पति चंद्र योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON, nakshatraLord),
                houses = listOf(moonPos.house),
                description = "Your Moon sits with the ruler of its own star, so nothing in you is pulling " +
                    "in two directions.",
                effects = "This is coherence: what you feel, what you want and how you act all come " +
                    "from the same place, and the intuition that results is hard to argue with. " +
                    "The star's own qualities come through undiluted. The cost of having no " +
                    "internal opposition is that you rarely question the first instinct, and it " +
                    "is not always right.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MOON, nakshatraLord, "the intuition is at its clearest"),
                cancellationFactors = emptyList()
            ))
        }

        return yogas
    }

    // ==================== GANDANTA YOGAS ====================

    private fun evaluateGandantaYogas(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Gandanta points: Junction between water and fire signs
        // Pisces-Aries (29°20' Pisces - 0°40' Aries) - Revati-Ashwini junction
        // Cancer-Leo (29°20' Cancer - 0°40' Leo) - Ashlesha-Magha junction
        // Scorpio-Sagittarius (29°20' Scorpio - 0°40' Sagittarius) - Jyeshtha-Mula junction

        val gandantaZones = listOf(
            Pair(ZodiacSign.PISCES to 29.333, ZodiacSign.ARIES to 0.667),    // Revati-Ashwini
            Pair(ZodiacSign.CANCER to 29.333, ZodiacSign.LEO to 0.667),      // Ashlesha-Magha
            Pair(ZodiacSign.SCORPIO to 29.333, ZodiacSign.SAGITTARIUS to 0.667) // Jyeshtha-Mula
        )

        chart.planetPositions.forEach { pos ->
            val degreeInSign = pos.longitude % 30
            val sign = pos.sign

            gandantaZones.forEachIndexed { index, zone ->
                val (waterEnd, fireStart) = zone
                val isInWaterEnd = sign == waterEnd.first && degreeInSign >= waterEnd.second
                val isInFireStart = sign == fireStart.first && degreeInSign <= fireStart.second

                if (isInWaterEnd || isInFireStart) {
                    val junctionName = when (index) {
                        0 -> "Revati-Ashwini"
                        1 -> "Ashlesha-Magha"
                        2 -> "Jyeshtha-Mula"
                        else -> ""
                    }

                    val severity = when (pos.planet) {
                        Planet.MOON -> "High" // Moon in Gandanta is most significant
                        Planet.SUN -> "Medium"
                        else -> "Lower"
                    }

                    val baseStrength = when (pos.planet) {
                        Planet.MOON -> 60.0
                        Planet.SUN -> 50.0
                        else -> 40.0
                    }

                    yogas.add(Yoga(
                        name = "Gandanta Yoga (${pos.planet.displayName})",
                        sanskritName = "गंडांत योग",
                        category = YogaCategory.NEGATIVE_YOGA,
                        planets = listOf(pos.planet),
                        houses = listOf(pos.house),
                        description = "${pos.planet.displayName} sits exactly on a seam between two signs — " +
                            "a knot rather than a position.",
                        effects = "Gandanta is the junction where one sign has ended and the next has " +
                            "not begun, and a planet caught there carries something unresolved: " +
                            "whatever ${pos.planet.displayName} governs in your life arrives as a " +
                            "knot to be untied rather than a trait to be used. The difficulty " +
                            "comes first and the growth comes out of it, reliably enough that the " +
                            "classics treat the pair as one thing.",
                        strength = YogaHelpers.strengthFromPercentage(baseStrength),
                        strengthPercentage = baseStrength,
                        isAuspicious = false,
                        activationPeriod = YogaVoice.window(pos.planet, "the knot wants untying rather than enduring"),
                        cancellationFactors = listOf(
                            "Severity here is rated $severity, which depends mostly on which planet is caught.",
                            "Jupiter's aspect reduces this considerably.",
                            "Gandanta Shanti is the classical handling, particularly when it is the Moon.",
                            "A regular practice does more for this than a single remedy."
                        )
                    ))
                }
            }
        }

        return yogas
    }

    // ==================== PUSHKARA NAKSHATRA YOGAS ====================

    private fun evaluatePushkaraNakshatraYogas(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Pushkara Nakshatras - especially auspicious for specific activities
        val pushkaraNakshatras = mapOf(
            Nakshatra.PUNARVASU to "Restoration and renewal",
            Nakshatra.VISHAKHA to "Determination and achievement",
            Nakshatra.PURVA_BHADRAPADA to "Spiritual transformation"
        )

        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        if (moonPos != null && moonPos.nakshatra in pushkaraNakshatras.keys) {
            val quality = pushkaraNakshatras[moonPos.nakshatra]
            val strength = 75.0
            yogas.add(Yoga(
                name = "Pushkara Nakshatra Yoga",
                sanskritName = "पुष्कर नक्षत्र योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "Your Moon is in a Pushkara star: things you begin under it tend to take " +
                    "root.",
                effects = "Pushkara means nourishing, and $quality is the specific quality it carries " +
                    "here. What it gives is an environment that supports you rather than tests " +
                    "you, and a knack for starting things at the moment they will actually " +
                    "survive. It is quiet luck — you notice it mostly in how rarely things " +
                    "collapse.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = "Moon periods and the periods of your birth star's lord are the best windows " +
                    "to begin things.",
                cancellationFactors = emptyList()
            ))
        }

        return yogas
    }

    // ==================== PLANETARY NAKSHATRA YOGAS ====================

    private fun evaluatePlanetaryNakshatraYogas(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // 1. Planet in own nakshatra (Swanakshatra)
        chart.planetPositions.forEach { pos ->
            val nakshatra = pos.nakshatra
            if (nakshatra.ruler == pos.planet) {
                val strength = YogaHelpers.calculateYogaStrength(chart, listOf(pos)) * 1.15
                yogas.add(Yoga(
                    name = "Swanakshatra Yoga (${pos.planet.displayName})",
                    sanskritName = "स्वनक्षत्र योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(pos.planet),
                    houses = listOf(pos.house),
                    description = "${pos.planet.displayName} sits in its own star, so it acts without " +
                        "translation.",
                    effects = "A planet in its own nakshatra is at home: whatever " +
                        "${pos.planet.displayName} governs in your chart comes out naturally, " +
                        "consistently and recognisably as yours. Read anything this planet " +
                        "signifies with more confidence than the rest of the chart. That includes " +
                        "the parts of it you would rather were diluted.",
                    strength = YogaHelpers.strengthFromPercentage(strength.coerceIn(10.0, 100.0)),
                    strengthPercentage = strength.coerceIn(10.0, 100.0),
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(pos.planet, "it delivers at full strength"),
                    cancellationFactors = emptyList()
                ))
            }
        }

        // 2. Benefic in Deva nakshatra + Malefic in Deva nakshatra patterns
        val benefics = listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)
        val devaNakshatras = nakshatraGana.filter { it.value == "Deva" }.keys

        val beneficsInDeva = chart.planetPositions.filter {
            it.planet in benefics && it.nakshatra in devaNakshatras
        }

        if (beneficsInDeva.size >= 2) {
            val strength = 70.0 + (beneficsInDeva.size - 2) * 5.0
            yogas.add(Yoga(
                name = "Deva Nakshatra Yoga",
                sanskritName = "देव नक्षत्र योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = beneficsInDeva.map { it.planet },
                houses = beneficsInDeva.map { it.house }.distinct(),
                description = "${beneficsInDeva.size} of your benefics sit in the divine-natured stars.",
                effects = "What this gives is an instinct for the decent option and enough charm to " +
                    "make it work — success here genuinely comes through straight dealing rather " +
                    "than in spite of it, and serious trouble tends to get diverted before it " +
                    "reaches you. It is pleasant to be around. What it does not build is the " +
                    "hardness you need when someone is not playing fair.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceIn(10.0, 100.0)),
                strengthPercentage = strength.coerceIn(10.0, 100.0),
                isAuspicious = true,
                activationPeriod = "The periods of those benefics are when the protection is most obvious.",
                cancellationFactors = emptyList()
            ))
        }

        // 3. Sun in Krittika - Fire deity alignment
        val sunPos = chart.planetPositions.find { it.planet == Planet.SUN }
        if (sunPos != null && sunPos.nakshatra == Nakshatra.KRITTIKA) {
            val strength = 75.0
            yogas.add(Yoga(
                name = "Agni Nakshatra Yoga",
                sanskritName = "अग्नि नक्षत्र योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.SUN),
                houses = listOf(sunPos.house),
                description = "Your Sun is in Krittika, the star of fire: you cut through things rather " +
                    "than negotiate with them.",
                effects = "This star burns off what is not needed — you see the flaw immediately and " +
                    "say so, which makes you formidable and exhausting in roughly equal measure. " +
                    "Leadership here works by clarification. Fire recurs literally, in cooking " +
                    "and in anything refined by heat. Recognition comes; so does a reputation for " +
                    "being sharp.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.SUN, "the clarity and the recognition both arrive"),
                cancellationFactors = emptyList()
            ))
        }

        // 4. Jupiter in Punarvasu - Return to grace
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
        if (jupiterPos != null && jupiterPos.nakshatra == Nakshatra.PUNARVASU) {
            val strength = 80.0
            yogas.add(Yoga(
                name = "Aditi Nakshatra Yoga",
                sanskritName = "अदिति नक्षत्र योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.JUPITER),
                houses = listOf(jupiterPos.house),
                description = "Jupiter is in Punarvasu, the star of return: whatever you lose here comes " +
                    "back.",
                effects = "Recovery is the theme — setbacks in this pattern are genuinely temporary, " +
                    "and the second attempt usually works where the first did not. Jupiter in its " +
                    "own star gives real teaching ability and a sense that the possibilities have " +
                    "not run out. The cost is that knowing things return makes you slower to " +
                    "fight for them the first time.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.JUPITER, "the recovery and the opportunity both arrive"),
                cancellationFactors = emptyList()
            ))
        }

        // 5. Venus in Purva Phalguni - Creative pleasures
        val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }
        if (venusPos != null && venusPos.nakshatra == Nakshatra.PURVA_PHALGUNI) {
            val strength = 78.0
            yogas.add(Yoga(
                name = "Bhaga Nakshatra Yoga",
                sanskritName = "भग नक्षत्र योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.VENUS),
                houses = listOf(venusPos.house),
                description = "Venus is in Purva Phalguni, its own star of enjoyment: pleasure is not " +
                    "something you apologise for.",
                effects = "Venus at home in the star of delight gives real creative talent, ease in " +
                    "romance, and a marriage that is usually one of the better things in the " +
                    "life. Money comes through entertainment and beauty. What it will not do is " +
                    "push — this combination is comfortable, and comfortable is the ceiling " +
                    "unless something else in the chart supplies ambition.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.VENUS, "the pleasure, the creative work and the money all line up"),
                cancellationFactors = emptyList()
            ))
        }

        return yogas
    }

    // ==================== NAKSHATRA GANA YOGAS ====================

    private fun evaluateNakshatraGanaYogas(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Count planets in each Gana
        val ganaCount = mutableMapOf("Deva" to 0, "Manushya" to 0, "Rakshasa" to 0)

        chart.planetPositions.filter {
            it.planet in listOf(Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY,
                                Planet.JUPITER, Planet.VENUS, Planet.SATURN)
        }.forEach { pos ->
            val gana = nakshatraGana[pos.nakshatra]
            if (gana != null) {
                ganaCount[gana] = (ganaCount[gana] ?: 0) + 1
            }
        }

        // 1. Deva Gana predominance
        if ((ganaCount["Deva"] ?: 0) >= 4) {
            val strength = 75.0
            yogas.add(Yoga(
                name = "Deva Gana Predominance",
                sanskritName = "देव गण प्रधान योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = emptyList(),
                houses = emptyList(),
                description = "${ganaCount["Deva"]} of your planets sit in the divine-natured stars, which " +
                    "sets your whole temperament.",
                effects = "The prevailing tone here is refinement — you are drawn to higher questions, " +
                    "you give away more than you need to, and coarseness genuinely bothers you. A " +
                    "lighter, cleaner way of living suits you and you notice quickly when it " +
                    "slips. The blind spot is people who do not share the refinement and are not " +
                    "going to be persuaded into it.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.alwaysOn("this is the standing temperament of the chart, most visible in what you choose to pursue"),
                cancellationFactors = emptyList()
            ))
        }

        // 2. Rakshasa Gana predominance
        if ((ganaCount["Rakshasa"] ?: 0) >= 4) {
            val strength = 55.0
            yogas.add(Yoga(
                name = "Rakshasa Gana Predominance",
                sanskritName = "राक्षस गण प्रधान योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = emptyList(),
                houses = emptyList(),
                description = "${ganaCount["Rakshasa"]} of your planets sit in the fierce-natured stars, " +
                    "which sets your whole temperament.",
                effects = "Intensity is the baseline here — you think independently, you do not need " +
                    "permission, and you survive situations that break other people. Obstacles " +
                    "genuinely become material for you rather than stopping you. The cost is " +
                    "legibility: people find you hard to read and occasionally hard to be near, " +
                    "and you tend to discover that late.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.alwaysOn("this is the standing temperament of the chart, loudest wherever there is competition"),
                cancellationFactors = listOf(
                    "The intensity does not reduce — it needs somewhere demanding to go.",
                    "A regular practice noticeably steadies it."
                )
            ))
        }

        return yogas
    }

    // ==================== DEITY NAKSHATRA YOGAS ====================

    private fun evaluateDeityNakshatraYogas(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON } ?: return yogas

        // Special deity alignments based on Moon nakshatra
        val deity = nakshatraDeities[moonPos.nakshatra]

        // Vishnu nakshatras - preservation and protection
        val vishnuNakshatras = listOf(Nakshatra.SHRAVANA, Nakshatra.UTTARA_ASHADHA)
        if (moonPos.nakshatra in vishnuNakshatras) {
            val strength = 80.0
            yogas.add(Yoga(
                name = "Vishnu Nakshatra Yoga",
                sanskritName = "विष्णु नक्षत्र योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "Your Moon is in a $deity-ruled star: you keep things going rather than start " +
                    "them.",
                effects = "Preservation is the instinct here — you are the one who maintains what " +
                    "others built and notices when it is about to fail. Patience is not a virtue " +
                    "you cultivate, it is how you operate, and the achievements are consequently " +
                    "long rather than sudden. The limitation is initiation: this star is not what " +
                    "makes anyone begin.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MOON, "the long, patient work pays"),
                cancellationFactors = emptyList()
            ))
        }

        // Shiva nakshatras - transformation
        val shivaNakshatras = listOf(Nakshatra.ARDRA, Nakshatra.MULA, Nakshatra.UTTARA_BHADRAPADA)
        if (moonPos.nakshatra in shivaNakshatras) {
            val strength = 70.0
            yogas.add(Yoga(
                name = "Rudra Nakshatra Yoga",
                sanskritName = "रुद्र नक्षत्र योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "Your Moon is in a Rudra star: things in your life end properly rather than " +
                    "fade.",
                effects = "Transformation here is not gentle — obstacles get demolished rather than " +
                    "negotiated, and the healing you are capable of comes out of crises you went " +
                    "through yourself. Research and hidden subjects draw you. The pattern is " +
                    "reliable: it is hard first, and the depth is real afterwards.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MOON, "the transformative stretch runs"),
                cancellationFactors = listOf(
                    "The difficulty comes first here and the growth comes out of it — that order is the mechanism."
                )
            ))
        }

        return yogas
    }

    // ==================== TARA BALANCE YOGAS ====================

    private fun evaluateTaraBalanceYogas(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON } ?: return yogas
        val janmaNakshatra = moonPos.nakshatra

        // Tara Chakra - 9 Taras from Janma Nakshatra
        // 1-Janma, 2-Sampat, 3-Vipat, 4-Kshema, 5-Pratyak, 6-Sadhana, 7-Naidhana, 8-Mitra, 9-Parama Mitra

        val taraNames = listOf("Janma", "Sampat", "Vipat", "Kshema", "Pratyak", "Sadhana", "Naidhana", "Mitra", "Parama Mitra")
        val auspiciousTaras = listOf(1, 2, 4, 6, 8, 9) // 1-indexed: Janma is special, Sampat, Kshema, Sadhana, Mitra, Parama Mitra
        val inauspiciousTaras = listOf(3, 5, 7) // Vipat, Pratyak, Naidhana

        // Count planets in each tara category
        var auspiciousCount = 0
        var inauspiciousCount = 0

        chart.planetPositions.filter {
            it.planet in listOf(Planet.SUN, Planet.MARS, Planet.MERCURY, Planet.JUPITER, Planet.VENUS, Planet.SATURN)
        }.forEach { pos ->
            val nakshatraDiff = (pos.nakshatra.ordinal - janmaNakshatra.ordinal + 27) % 27
            val taraNumber = (nakshatraDiff % 9) + 1

            if (taraNumber in auspiciousTaras) auspiciousCount++
            if (taraNumber in inauspiciousTaras) inauspiciousCount++
        }

        if (auspiciousCount >= 4 && inauspiciousCount <= 1) {
            val strength = 75.0 + (auspiciousCount - 4) * 3.0
            yogas.add(Yoga(
                name = "Shubha Tara Yoga",
                sanskritName = "शुभ तारा योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "Most of your planets fall in favourable stars counted from your birth star.",
                effects = "Tara counting measures how the rest of the chart sits relative to your Moon, " +
                    "and a favourable spread means the planets are working with your instincts " +
                    "rather than against them. Things go more smoothly than the individual " +
                    "placements suggest, and your timing tends to be right without calculation.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceIn(10.0, 100.0)),
                strengthPercentage = strength.coerceIn(10.0, 100.0),
                isAuspicious = true,
                activationPeriod = YogaVoice.alwaysOn("this is a fixed relationship in the chart rather than a phase"),
                cancellationFactors = emptyList()
            ))
        }

        if (inauspiciousCount >= 3) {
            val strength = 50.0 + (inauspiciousCount - 3) * 5.0
            yogas.add(Yoga(
                name = "Ashubha Tara Yoga",
                sanskritName = "अशुभ तारा योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "Several of your planets fall in the difficult stars counted from your birth " +
                    "star.",
                effects = "Tara counting measures the rest of the chart against your Moon, and an " +
                    "unfavourable spread means the planets work slightly against your instincts — " +
                    "so things take more effort than the individual placements would suggest. " +
                    "Timing matters more for you than for most people, which is a usable fact " +
                    "rather than a complaint.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceIn(10.0, 100.0)),
                strengthPercentage = strength.coerceIn(10.0, 100.0),
                isAuspicious = false,
                activationPeriod = "The periods of the planets in the difficult taras are when the friction " +
                    "shows.",
                cancellationFactors = listOf(
                    "Choosing the timing deliberately for anything important offsets most of this.",
                    "Nakshatra remedies are the traditional handling."
                )
            ))
        }

        return yogas
    }
}
