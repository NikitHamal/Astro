package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign

/**
 * Special Yoga Evaluator - Miscellaneous Significant Combinations
 *
 * Special Yogas are unique combinations that don't fit neatly into other categories
 * but have significant effects on the native's life.
 *
 * Types evaluated:
 * 1. Saraswati Yoga - Jupiter, Venus, Mercury in Kendra/Trikona/2nd
 * 2. Amala Yoga - Benefic in 10th from Lagna/Moon
 * 3. Parvata Yoga - Benefics in Kendras, no malefics in Kendras
 * 4. Kahala Yoga - 4th and 9th lords in mutual Kendra
 * 5. Chamara Yoga - Lagna lord exalted with Jupiter aspect
 * 6. Sanyasa Yoga - 4+ planets in one house including Saturn
 * 7. Shubhakartari Yoga - Planet/house flanked by benefics
 * 8. Dharma-Karmadhipati Yoga - 9th and 10th lords connected
 *
 * Based on:
 * - Brihat Parasara Hora Shastra (BPHS)
 * - Phaladeepika
 * - Jataka Parijata
 *
 * @author JyotishSakha
 */
class SpecialYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.SPECIAL_YOGA

    override fun evaluate(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val ascendantSign = ZodiacSign.fromLongitude(chart.ascendant)
        val houseLords = YogaHelpers.getHouseLords(ascendantSign)

        // 1. Saraswati Yoga
        evaluateSaraswatiYoga(chart)?.let { yogas.add(it) }

        // 2. Amala Yoga
        yogas.addAll(evaluateAmalaYoga(chart))

        // 3. Parvata Yoga
        evaluateParvataYoga(chart)?.let { yogas.add(it) }

        // 4. Kahala Yoga
        evaluateKahalaYoga(chart, houseLords)?.let { yogas.add(it) }

        // 5. Chamara Yoga
        evaluateChamaraYoga(chart, houseLords)?.let { yogas.add(it) }

        // 6. Sanyasa Yoga
        evaluateSanyasaYoga(chart)?.let { yogas.add(it) }

        // 7. Shubhakartari Yoga
        yogas.addAll(evaluateShubhakartariYogas(chart))

        // 8. Dharma-Karmadhipati Yoga
        evaluateDharmaKarmadhipatiYoga(chart, houseLords)?.let { yogas.add(it) }

        // 9. Parijata Yoga
        evaluateParijataYoga(chart, houseLords)?.let { yogas.add(it) }

        // 10. Kusuma Yoga
        evaluateKusumaYoga(chart)?.let { yogas.add(it) }

        // 11. Bheri Yoga
        evaluateBheriYoga(chart, houseLords)?.let { yogas.add(it) }

        // 12. Sreenatha Yoga
        evaluateSreenathaYoga(chart, houseLords)?.let { yogas.add(it) }

        // 13. Khadga Yoga
        evaluateKhadgaYoga(chart, houseLords)?.let { yogas.add(it) }

        // 14. Kalanidhi Yoga
        evaluateKalanidhiYoga(chart)?.let { yogas.add(it) }

        return yogas
    }

    /**
     * Bheri Yoga - Wealth and family happiness
     * Definition: Lagna lord, Venus, Jupiter in mutual Kendras and 9th lord strong
     */
    private fun evaluateBheriYoga(chart: VedicChart, houseLords: Map<Int, Planet>): Yoga? {
        val lagnaLord = houseLords[1] ?: return null
        val lord9 = houseLords[9] ?: return null
        
        val lagnaLordPos = chart.planetPositions.find { it.planet == lagnaLord } ?: return null
        val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS } ?: return null
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER } ?: return null
        val lord9Pos = chart.planetPositions.find { it.planet == lord9 } ?: return null
        
        // Check mutual Kendras
        val l_v = YogaHelpers.isInKendraFrom(lagnaLordPos, venusPos)
        val l_j = YogaHelpers.isInKendraFrom(lagnaLordPos, jupiterPos)
        val v_j = YogaHelpers.isInKendraFrom(venusPos, jupiterPos)
        
        // 9th lord strong
        val lord9Strong = YogaHelpers.isExalted(lord9Pos) || YogaHelpers.isInOwnSign(lord9Pos) || YogaHelpers.isInFriendSign(lord9Pos)
        
        if (l_v && l_j && v_j && lord9Strong) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(lagnaLordPos, venusPos, jupiterPos, lord9Pos))
            return Yoga(
                name = "Bheri Yoga",
                sanskritName = "Bheri Yoga",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(lagnaLord, Planet.VENUS, Planet.JUPITER),
                houses = listOf(lagnaLordPos.house, venusPos.house, jupiterPos.house),
                description = "Your ascendant lord, Venus and Jupiter all support each other with a strong " +
                    "fortune lord.",
                effects = "Three of the chart's most benevolent factors working together produces the " +
                    "unglamorous good life: money that does not run out, health that holds, a " +
                    "family that functions, and a genuine interest in what things mean. It is " +
                    "comfortable rather than dramatic. What it will not do is push you — nothing " +
                    "in this configuration creates hunger.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(listOf(Planet.VENUS, Planet.JUPITER, lagnaLord), "the whole configuration delivers"),
                cancellationFactors = emptyList()
            )
        }
        return null
    }

    /**
     * Sreenatha Yoga - Wealth and Eloquence
     * Definition: 7th lord exalted in 10th house, and 9th/10th lords conjunct/connected
     */
    private fun evaluateSreenathaYoga(chart: VedicChart, houseLords: Map<Int, Planet>): Yoga? {
        val lord7 = houseLords[7] ?: return null
        val lord9 = houseLords[9] ?: return null
        val lord10 = houseLords[10] ?: return null
        
        val lord7Pos = chart.planetPositions.find { it.planet == lord7 } ?: return null
        val lord9Pos = chart.planetPositions.find { it.planet == lord9 } ?: return null
        val lord10Pos = chart.planetPositions.find { it.planet == lord10 } ?: return null
        
        // 7th lord exalted in 10th house
        if (lord7Pos.house != 10 || !YogaHelpers.isExalted(lord7Pos)) return null
        
        // 9th and 10th lords connected
        val connected = YogaHelpers.areConjunct(lord9Pos, lord10Pos)
        
        if (connected) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(lord7Pos, lord9Pos, lord10Pos))
            return Yoga(
                name = "Sreenatha Yoga",
                sanskritName = "Sreenatha Yoga",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(lord7, lord9, lord10),
                houses = listOf(10),
                description = "Your seventh lord is exalted at the top of the chart with fortune and career " +
                    "lords joined.",
                effects = "Wealth and standing arrive here through other people and through doing the " +
                    "right thing at the same time, which is rare — your partner or your public is " +
                    "usually the vehicle. You speak well and are listened to. The dependency is " +
                    "the exposure: this pattern needs the relationship or the audience to hold.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(listOf(lord7, lord9, lord10), "the standing and the wealth both arrive"),
                cancellationFactors = emptyList()
            )
        }
        return null
    }

    /**
     * Khadga Yoga - Knowledge and Success
     * Definition: Exchange of 2nd and 9th lords, and Lagna lord in Kendra/Trikona
     */
    private fun evaluateKhadgaYoga(chart: VedicChart, houseLords: Map<Int, Planet>): Yoga? {
        val lord2 = houseLords[2] ?: return null
        val lord9 = houseLords[9] ?: return null
        val lagnaLord = houseLords[1] ?: return null
        
        val lord2Pos = chart.planetPositions.find { it.planet == lord2 } ?: return null
        val lord9Pos = chart.planetPositions.find { it.planet == lord9 } ?: return null
        val lagnaLordPos = chart.planetPositions.find { it.planet == lagnaLord } ?: return null
        
        // Exchange of 2 and 9
        val exchange = YogaHelpers.areInExchange(lord2Pos, lord9Pos)
        
        // Lagna lord in Kendra/Trikona
        val lagnaStrong = lagnaLordPos.house in listOf(1, 4, 7, 10, 5, 9)
        
        if (exchange && lagnaStrong) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(lord2Pos, lord9Pos, lagnaLordPos))
            return Yoga(
                name = "Khadga Yoga",
                sanskritName = "Khadga Yoga",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(lord2, lord9, lagnaLord),
                houses = listOf(lord2Pos.house, lord9Pos.house),
                description = "Your money and fortune lords have swapped places with a strong ascendant " +
                    "lord — the sword.",
                effects = "Learning turns into earning here without much friction: you know things, you " +
                    "can say them, and people pay for both. Skill accumulates across fields " +
                    "rather than deepening in one. The name means sword, and what it describes is " +
                    "competence sharp enough to cut through — which is also its cost, since " +
                    "sharpness is not the same as patience.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lord2, lord9, "the learning turns into earning"),
                cancellationFactors = emptyList()
            )
        }
        return null
    }

    /**
     * Kalanidhi Yoga - Artistic skill and wealth
     * Definition: Jupiter in 2nd or 5th in own/exalted sign, aspected by Mercury and Venus
     */
    private fun evaluateKalanidhiYoga(chart: VedicChart): Yoga? {
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER } ?: return null
        val mercuryPos = chart.planetPositions.find { it.planet == Planet.MERCURY } ?: return null
        val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS } ?: return null
        
        // Jupiter in 2 or 5
        if (jupiterPos.house !in listOf(2, 5)) return null
        
        // Jupiter in Own or Exalted sign
        if (!YogaHelpers.isInOwnSign(jupiterPos) && !YogaHelpers.isExalted(jupiterPos)) return null
        
        // Aspected by Mercury AND Venus
        val mercuryAspect = YogaHelpers.isAspecting(mercuryPos, jupiterPos) || YogaHelpers.areConjunct(mercuryPos, jupiterPos) // Conjunction often counts as aspect in broad sense, but yoga says aspect. Usually conjunction is stronger.
        val venusAspect = YogaHelpers.isAspecting(venusPos, jupiterPos) || YogaHelpers.areConjunct(venusPos, jupiterPos)
        
        if (mercuryAspect && venusAspect) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(jupiterPos, mercuryPos, venusPos))
            return Yoga(
                name = "Kalanidhi Yoga",
                sanskritName = "Kalanidhi Yoga",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.JUPITER, Planet.MERCURY, Planet.VENUS),
                houses = listOf(jupiterPos.house),
                description = "Jupiter is strong in a house of learning with Mercury and Venus involved — " +
                    "the treasury of art.",
                effects = "Judgement, precision and taste all reaching the same place gives real " +
                    "cultivation: you are respected for what you know and how you present it, and " +
                    "health and money tend to follow rather than compete. Skill in the arts is " +
                    "literal here. What it lacks is urgency, because nothing in it is " +
                    "uncomfortable.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.JUPITER, "the learning and the standing both arrive"),
                cancellationFactors = emptyList()
            )
        }
        return null
    }

    /**
     * Parijata Yoga - Success in later life
     */
    private fun evaluateParijataYoga(chart: VedicChart, houseLords: Map<Int, Planet>): Yoga? {
        val lagnaLord = houseLords[1] ?: return null
        val lagnaLordPos = chart.planetPositions.find { it.planet == lagnaLord } ?: return null
        
        // 1. Lord of the sign occupied by Lagna Lord (Dispositor 1)
        val dispositor1 = lagnaLordPos.sign.ruler
        val disp1Pos = chart.planetPositions.find { it.planet == dispositor1 } ?: return null
        
        // 2. Lord of the sign occupied by Dispositor 1 (Dispositor 2)
        val dispositor2 = disp1Pos.sign.ruler
        val disp2Pos = chart.planetPositions.find { it.planet == dispositor2 } ?: return null
        
        // 3. Both dispositors must be in Kendra or Trikona
        val isDisp1Good = disp1Pos.house in listOf(1, 4, 7, 10, 5, 9)
        val isDisp2Good = disp2Pos.house in listOf(1, 4, 7, 10, 5, 9)
        
        if (isDisp1Good && isDisp2Good) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(lagnaLordPos, disp1Pos, disp2Pos))
            return Yoga(
                name = "Parijata Yoga",
                sanskritName = "Parijata Yoga",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(lagnaLord, dispositor1, dispositor2),
                houses = listOf(disp1Pos.house, disp2Pos.house),
                description = "The planet hosting your ascendant lord is well placed, and so is the one " +
                    "hosting that.",
                effects = "Strength that survives being traced back two steps is different from a " +
                    "single good placement — it means the foundation is real rather than " +
                    "borrowed, which is why this pattern pays in the second half of life rather " +
                    "than the first. The rise is steady and the standing holds. Youth in this " +
                    "chart feels slower than it should.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(listOf(dispositor1, dispositor2), "the foundation starts paying"),
                cancellationFactors = emptyList()
            )
        }
        
        return null
    }

    /**
     * Kusuma Yoga - Kingly status
     */
    private fun evaluateKusumaYoga(chart: VedicChart): Yoga? {
        val ascSign = ZodiacSign.fromLongitude(chart.ascendant)
        
        // 1. Fixed sign Lagna
        if (ascSign !in listOf(ZodiacSign.TAURUS, ZodiacSign.LEO, ZodiacSign.SCORPIO, ZodiacSign.AQUARIUS)) return null
        
        // 2. Venus in Kendra
        val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS } ?: return null
        if (venusPos.house !in listOf(1, 4, 7, 10)) return null
        
        // 3. Sun in 10th house
        val sunPos = chart.planetPositions.find { it.planet == Planet.SUN } ?: return null
        if (sunPos.house != 10) return null
        
        // 4. Moon in a Trikona (5, 9)
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON } ?: return null
        if (moonPos.house !in listOf(5, 9)) return null
        
        val strength = YogaHelpers.calculateYogaStrength(chart, listOf(venusPos, sunPos, moonPos))
        return Yoga(
            name = "Kusuma Yoga",
            sanskritName = "Kusuma Yoga",
            category = YogaCategory.SPECIAL_YOGA,
            planets = listOf(Planet.VENUS, Planet.SUN, Planet.MOON),
            houses = listOf(venusPos.house, sunPos.house, moonPos.house),
            description = "A fixed ascendant with Venus on a corner, the Sun at the top and the Moon in a " +
                "fortune house.",
            effects = "Four conditions lining up like this is rare, and what it gives is the whole " +
                "package — position, money, and the ability to actually enjoy them, usually with " +
                "a family behind you that helped. The classics call it kingly and do not qualify " +
                "it. The blind spot is how much of it was circumstance rather than merit.",
            strength = YogaHelpers.strengthFromPercentage(strength),
            strengthPercentage = strength,
            isAuspicious = true,
            activationPeriod = YogaVoice.window(Planet.VENUS, Planet.SUN, "the recognition and the comfort both arrive"),
            cancellationFactors = emptyList()
        )
    }

    /**
     * Saraswati Yoga - Jupiter, Venus, Mercury in Kendra/Trikona/2nd
     */
    private fun evaluateSaraswatiYoga(chart: VedicChart): Yoga? {
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER } ?: return null
        val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS } ?: return null
        val mercuryPos = chart.planetPositions.find { it.planet == Planet.MERCURY } ?: return null

        val goodHouses = listOf(1, 2, 4, 5, 7, 9, 10)

        val jupiterGood = jupiterPos.house in goodHouses
        val venusGood = venusPos.house in goodHouses
        val mercuryGood = mercuryPos.house in goodHouses

        if (jupiterGood && venusGood && mercuryGood) {
            val positions = listOf(jupiterPos, venusPos, mercuryPos)
            val (strength, cancellationReasons) = YogaHelpers.calculateYogaStrengthWithReasons(chart, positions)

            // Boost for Jupiter in own/exalted sign
            var adjustedStrength = strength
            if (YogaHelpers.isExalted(jupiterPos) || YogaHelpers.isInOwnSign(jupiterPos)) {
                adjustedStrength *= 1.2
            }

            return Yoga(
                name = "Saraswati Yoga",
                sanskritName = "Saraswati Yoga",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY),
                houses = listOf(jupiterPos.house, venusPos.house, mercuryPos.house),
                description = "Jupiter, Venus and Mercury all hold strong houses — the configuration named " +
                    "for the goddess of learning.",
                effects = "This is the scholar's pattern: judgement, taste and calculation each in a " +
                    "position to work, which produces expertise in several fields rather than one " +
                    "and the eloquence to carry it. Fame here comes through knowing things. The " +
                    "risk is breadth — three benefics pull in three directions, and nothing " +
                    "forces a choice.",
                strength = YogaHelpers.strengthFromPercentage(adjustedStrength.coerceIn(10.0, 100.0)),
                strengthPercentage = adjustedStrength.coerceIn(10.0, 100.0),
                isAuspicious = true,
                activationPeriod = YogaVoice.window(listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY), "the learning and the recognition arrive"),
                cancellationFactors = cancellationReasons.ifEmpty { listOf("Nothing in the chart currently blunts this.") }
            )
        }

        return null
    }

    /**
     * Amala Yoga - Benefic in 10th from Lagna or Moon
     */
    private fun evaluateAmalaYoga(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val benefics = listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)

        // From Lagna
        val planetsIn10th = chart.planetPositions.filter { it.house == 10 && it.planet in benefics }
        if (planetsIn10th.isNotEmpty()) {
            val strength = YogaHelpers.calculateYogaStrength(chart, planetsIn10th)
            yogas.add(Yoga(
                name = "Amala Yoga (from Lagna)",
                sanskritName = "Amala Yoga",
                category = YogaCategory.SPECIAL_YOGA,
                planets = planetsIn10th.map { it.planet },
                houses = listOf(10),
                description = "${planetsIn10th.joinToString { it.planet.displayName }} stands alone at the " +
                    "top of your chart.",
                effects = "A benefic in the career house with nothing to compromise it gives a " +
                    "reputation that stays clean — you are known for the work rather than for how " +
                    "you got it, and that outlasts the job. Amala means spotless and the reading " +
                    "is literal. What it does not supply is speed; reputations built this way " +
                    "take decades.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(planetsIn10th.first().planet, "the reputation does its work"),
                cancellationFactors = emptyList()
            ))
        }

        // From Moon
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        if (moonPos != null) {
            val planetsIn10thFromMoon = chart.planetPositions.filter {
                it.planet in benefics &&
                        it.planet != Planet.MOON &&
                        YogaHelpers.getHouseFrom(it.sign, moonPos.sign) == 10
            }
            if (planetsIn10thFromMoon.isNotEmpty()) {
                val strength = YogaHelpers.calculateYogaStrength(chart, planetsIn10thFromMoon)
                yogas.add(Yoga(
                    name = "Amala Yoga (from Moon)",
                    sanskritName = "Amala Yoga",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = planetsIn10thFromMoon.map { it.planet },
                    houses = planetsIn10thFromMoon.map { it.house },
                    description = "${planetsIn10thFromMoon.joinToString { it.planet.displayName }} stands " +
                        "at the top of your chart counted from the Moon.",
                    effects = "Measured from the Moon, this is about whether the work satisfies you " +
                        "rather than whether it succeeds — and here it does. Public recognition " +
                        "follows, and the position feels like yours rather than assigned. It is a " +
                        "quieter version of the same pattern, and the satisfaction is the part " +
                        "worth noticing.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(planetsIn10thFromMoon.first().planet, "the work starts satisfying you as well as paying"),
                    cancellationFactors = emptyList()
                ))
            }
        }

        return yogas
    }

    /**
     * Parvata Yoga - Benefics in Kendras, no malefics in Kendras
     */
    private fun evaluateParvataYoga(chart: VedicChart): Yoga? {
        val kendras = listOf(1, 4, 7, 10)
        val benefics = listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY)
        val malefics = listOf(Planet.SATURN, Planet.MARS, Planet.RAHU, Planet.KETU)

        val beneficsInKendra = chart.planetPositions.filter {
            it.planet in benefics && it.house in kendras
        }
        val maleficsInKendra = chart.planetPositions.filter {
            it.planet in malefics && it.house in kendras
        }

        if (beneficsInKendra.size >= 2 && maleficsInKendra.isEmpty()) {
            val strength = YogaHelpers.calculateYogaStrength(chart, beneficsInKendra)
            return Yoga(
                name = "Parvata Yoga",
                sanskritName = "Parvata Yoga",
                category = YogaCategory.SPECIAL_YOGA,
                planets = beneficsInKendra.map { it.planet },
                houses = beneficsInKendra.map { it.house },
                description = "Benefics hold the corners of your chart with nothing malefic interfering.",
                effects = "The name means mountain, and the reading is about stability rather than " +
                    "height: money, standing and health all resting on something that does not " +
                    "move. You give away a good deal and it comes back. Leadership here is by " +
                    "presence. The cost is practice at difficulty, which this configuration does " +
                    "not provide.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.alwaysOn("the corners hold throughout, and benefic periods make it obvious"),
                cancellationFactors = emptyList()
            )
        }

        return null
    }

    /**
     * Kahala Yoga - 4th and 9th lords in mutual Kendra
     */
    private fun evaluateKahalaYoga(chart: VedicChart, houseLords: Map<Int, Planet>): Yoga? {
        val lord4 = houseLords[4] ?: return null
        val lord9 = houseLords[9] ?: return null

        val lord4Pos = chart.planetPositions.find { it.planet == lord4 } ?: return null
        val lord9Pos = chart.planetPositions.find { it.planet == lord9 } ?: return null

        if (YogaHelpers.isInKendraFrom(lord4Pos, lord9Pos)) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(lord4Pos, lord9Pos))
            return Yoga(
                name = "Kahala Yoga",
                sanskritName = "Kahala Yoga",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(lord4, lord9),
                houses = listOf(lord4Pos.house, lord9Pos.house),
                description = "Your home and fortune lords support each other from the chart's strong " +
                    "houses.",
                effects = "Nerve is the theme here — you go first, you hold your position under " +
                    "pressure, and competition brings out the better version of you rather than " +
                    "the worse. Authority follows. What it costs is a tendency to make a contest " +
                    "out of something that was not one.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lord4, lord9, "the nerve pays off"),
                cancellationFactors = emptyList()
            )
        }

        return null
    }

    /**
     * Chamara Yoga - Lagna lord exalted with Jupiter aspect
     */
    private fun evaluateChamaraYoga(chart: VedicChart, houseLords: Map<Int, Planet>): Yoga? {
        val lagnaLord = houseLords[1] ?: return null
        val lagnaLordPos = chart.planetPositions.find { it.planet == lagnaLord } ?: return null
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER } ?: return null

        if (YogaHelpers.isExalted(lagnaLordPos) && YogaHelpers.isAspecting(jupiterPos, lagnaLordPos)) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(lagnaLordPos, jupiterPos)) * 1.2
            return Yoga(
                name = "Chamara Yoga",
                sanskritName = "Chamara Yoga",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(lagnaLord, Planet.JUPITER),
                houses = listOf(lagnaLordPos.house),
                description = "Your ascendant lord is exalted with Jupiter watching it — the royal fan.",
                effects = "An exalted chart ruler with Jupiter's blessing gives standing that is both " +
                    "earned and protected: people follow you, you speak well enough to be quoted, " +
                    "and the reputation lasts longer than the work that built it. The judgement " +
                    "is genuinely good here. The trap is believing the deference is about you " +
                    "rather than the position.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceIn(10.0, 100.0)),
                strengthPercentage = strength.coerceIn(10.0, 100.0),
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lagnaLord, Planet.JUPITER, "the standing and the wisdom arrive together"),
                cancellationFactors = emptyList()
            )
        }

        return null
    }

    /**
     * Sanyasa Yoga - 4+ planets in one house including Saturn
     */
    private fun evaluateSanyasaYoga(chart: VedicChart): Yoga? {
        val mainPlanets = chart.planetPositions.filter {
            it.planet in listOf(Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY,
                Planet.JUPITER, Planet.VENUS, Planet.SATURN)
        }

        // Group by house
        val houseGroups = mainPlanets.groupBy { it.house }

        houseGroups.forEach { (house, positions) ->
            if (positions.size >= 4) {
                val hasSaturn = positions.any { it.planet == Planet.SATURN }
                if (hasSaturn) {
                    val strength = 60.0
                    return Yoga(
                        name = "Sanyasa Yoga",
                        sanskritName = "Sanyasa Yoga",
                        category = YogaCategory.SPECIAL_YOGA,
                        planets = positions.map { it.planet },
                        houses = listOf(house),
                        description = "${positions.size} planets including Saturn sit in one house: your " +
                            "life has one demanding subject.",
                        effects = "Saturn in a crowd concentrates and cools it — the focus is real and " +
                            "so is the indifference to what other people are chasing. The " +
                            "classical reading is renunciation, and the common modern form is " +
                            "work or practice pursued past the point anyone else would. The risk " +
                            "is austerity for its own sake.",
                        strength = YogaHelpers.strengthFromPercentage(strength),
                        strengthPercentage = strength,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.SATURN, "the pull toward the austere version of this is strongest"),
                        cancellationFactors = listOf(
                            "For most people this arrives as a philosophical turn rather than literal renunciation.",
                            "Jupiter involved adds judgement to the detachment, which is what makes it usable."
                        )
                    )
                }
            }
        }

        return null
    }

    /**
     * Shubhakartari Yoga - Planet/house flanked by benefics
     */
    private fun evaluateShubhakartariYogas(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val benefics = listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)

        // Check Shubhakartari on Ascendant (houses 2 and 12)
        val house2Benefics = chart.planetPositions.filter { it.house == 2 && it.planet in benefics }
        val house12Benefics = chart.planetPositions.filter { it.house == 12 && it.planet in benefics }

        if (house2Benefics.isNotEmpty() && house12Benefics.isNotEmpty()) {
            val allBenefics = house2Benefics + house12Benefics
            val strength = YogaHelpers.calculateYogaStrength(chart, allBenefics)
            yogas.add(Yoga(
                name = "Shubhakartari Yoga (Lagna)",
                sanskritName = "Shubhakartari Yoga",
                category = YogaCategory.SPECIAL_YOGA,
                planets = allBenefics.map { it.planet },
                houses = listOf(1, 2, 12),
                description = "Benefics stand on either side of your ascendant: you are defended from both " +
                    "directions.",
                effects = "Trouble tends to be intercepted before it reaches you here — health holds, " +
                    "the people around you turn out to be useful, and the general shape of the " +
                    "life is fortunate without anything dramatic explaining why. It is quiet " +
                    "protection. The cost is that you will not know how much of your steadiness " +
                    "was given.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.alwaysOn("the protection is structural rather than periodic"),
                cancellationFactors = emptyList()
            ))
        }

        // Check on Moon
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        if (moonPos != null) {
            val moonHouse = moonPos.house
            val prevHouse = if (moonHouse == 1) 12 else moonHouse - 1
            val nextHouse = if (moonHouse == 12) 1 else moonHouse + 1

            val prevBenefics = chart.planetPositions.filter {
                it.house == prevHouse && it.planet in benefics && it.planet != Planet.MOON
            }
            val nextBenefics = chart.planetPositions.filter {
                it.house == nextHouse && it.planet in benefics && it.planet != Planet.MOON
            }

            if (prevBenefics.isNotEmpty() && nextBenefics.isNotEmpty()) {
                val allBenefics = prevBenefics + nextBenefics + moonPos
                val strength = YogaHelpers.calculateYogaStrength(chart, allBenefics)
                yogas.add(Yoga(
                    name = "Shubhakartari Yoga (Chandra)",
                    sanskritName = "Shubhakartari Yoga",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = (prevBenefics + nextBenefics).map { it.planet },
                    houses = listOf(prevHouse, moonHouse, nextHouse),
                    description = "Benefics stand on either side of your Moon: your peace of mind is " +
                        "defended.",
                    effects = "You are hard to unsettle, and the environment around you tends to be " +
                        "supportive rather than abrasive — partly luck, partly because steady " +
                        "people attract steady company. Emotional recovery is quicker than it " +
                        "should be. The caution is complacency: protection this reliable means " +
                        "you rarely find out what you can take.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.MOON, "the steadiness is most obvious"),
                    cancellationFactors = emptyList()
                ))
            }
        }

        return yogas
    }

    /**
     * Dharma-Karmadhipati Yoga - 9th and 10th lords connected
     */
    private fun evaluateDharmaKarmadhipatiYoga(chart: VedicChart, houseLords: Map<Int, Planet>): Yoga? {
        val lord9 = houseLords[9] ?: return null
        val lord10 = houseLords[10] ?: return null

        if (lord9 == lord10) return null // Same planet can't form this yoga

        val lord9Pos = chart.planetPositions.find { it.planet == lord9 } ?: return null
        val lord10Pos = chart.planetPositions.find { it.planet == lord10 } ?: return null

        val areConnected = YogaHelpers.areConjunct(lord9Pos, lord10Pos) ||
                YogaHelpers.areMutuallyAspecting(lord9Pos, lord10Pos) ||
                YogaHelpers.areInExchange(lord9Pos, lord10Pos)

        if (areConnected) {
            val positions = listOf(lord9Pos, lord10Pos)
            val (strength, cancellationReasons) = YogaHelpers.calculateYogaStrengthWithReasons(chart, positions)

            val connectionType = when {
                YogaHelpers.areInExchange(lord9Pos, lord10Pos) -> "mutual exchange"
                YogaHelpers.areConjunct(lord9Pos, lord10Pos) -> "conjunction"
                else -> "mutual aspect"
            }

            return Yoga(
                name = "Dharma-Karmadhipati Yoga",
                sanskritName = "Dharma-Karmadhipati Yoga",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(lord9, lord10),
                houses = listOf(lord9Pos.house, lord10Pos.house),
                description = "Your fortune lord and career lord are connected: the work and the principle " +
                    "point the same way.",
                effects = "This is the combination the classics rank at the top, and the reason is that " +
                    "the position you reach costs you nothing to hold — the career serves " +
                    "something you actually believe, so the rise is by merit and the standing " +
                    "does not have to be defended. What undoes it is work you cannot justify.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lord9, lord10, "the career and the conviction peak together"),
                cancellationFactors = cancellationReasons.ifEmpty { listOf("Nothing in the chart currently blunts this.") }
            )
        }

        return null
    }
}
