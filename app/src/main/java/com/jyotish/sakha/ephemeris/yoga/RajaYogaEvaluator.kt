package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.VipareetaRajaYogaCalculator

/**
 * Raja Yoga Evaluator - Power and Authority Combinations
 *
 * Raja Yogas are formed by the association of Kendra lords (1,4,7,10) and Trikona lords (1,5,9).
 * These yogas indicate power, authority, and leadership potential.
 *
 * This evaluator integrates with [VipareetaRajaYogaCalculator] for precise reverse raja yoga analysis.
 *
 * Types evaluated:
 * 1. Kendra-Trikona Raja Yoga - Conjunction/aspect/exchange of Kendra and Trikona lords
 * 2. Parivartana Raja Yoga - Exchange between benefic house lords
 * 3. Viparita Raja Yoga - Lords of 6, 8, 12 in each other's houses (via specialized calculator)
 * 4. Neecha Bhanga Raja Yoga - Cancellation of debilitation creating power
 * 5. Maha Raja Yoga - Jupiter and Venus in Kendra from Moon
 *
 * Based on:
 * - Brihat Parasara Hora Shastra (BPHS), Chapter 41
 * - Phaladeepika, Chapter 6
 *
 * @author JyotishSakha
 */
class RajaYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.RAJA_YOGA

    override fun evaluate(context: YogaContext): List<Yoga> {
        val chart = context.wholeSignChart
        val yogas = mutableListOf<Yoga>()
        val houseLords = context.houseLords
        if (houseLords.isEmpty()) {
            return yogas
        }

        val kendraLords = listOfNotNull(houseLords[1], houseLords[4], houseLords[7], houseLords[10]).distinct()
        val trikonaLords = listOfNotNull(houseLords[1], houseLords[5], houseLords[9]).distinct()

        // 1. Single-planet Yogakaraka & Kendra-Trikona Raja Yogas
        yogas.addAll(evaluateSinglePlanetYogakarakas(context, houseLords))
        yogas.addAll(evaluateKendraTrikonaYogas(context, kendraLords, trikonaLords))

        // 2. Viparita Raja Yoga (via specialized calculator)
        evaluateDusthanaYogas(context, yogas)

        // 3. Neecha Bhanga Raja Yoga
        yogas.addAll(evaluateNeechaBhangaYogas(context))

        // 4. Maha Raja Yoga
        yogas.addAll(evaluateMahaRajaYoga(context))

        // 5. Maha Bhagya Yoga
        evaluateMahaBhagyaYoga(context)?.let { yogas.add(it) }

        // 6. Pushkala Yoga
        evaluatePushkalaYoga(context, houseLords)?.let { yogas.add(it) }

        // 7. Akhanda Samrajya Yoga
        evaluateAkhandaSamrajyaYoga(context, houseLords)?.let { yogas.add(it) }

        return yogas
    }

    private fun evaluateSinglePlanetYogakarakas(
        context: YogaContext,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val nonLagnaKendras = listOf(4, 7, 10)
        val nonLagnaTrikonas = listOf(5, 9)

        val kendraPlanets = nonLagnaKendras.mapNotNull { houseLords[it] }.toSet()
        val trikonaPlanets = nonLagnaTrikonas.mapNotNull { houseLords[it] }.toSet()
        val yogakarakas = kendraPlanets.intersect(trikonaPlanets)

        yogakarakas.forEach { planet ->
            val pos = context.positionOf(planet) ?: return@forEach
            val ruledKendras = nonLagnaKendras.filter { houseLords[it] == planet }
            val ruledTrikonas = nonLagnaTrikonas.filter { houseLords[it] == planet }
            val strength = YogaHelpers.calculateDynamicYogaStrength(context, listOf(pos))
            yogas.add(
                Yoga(
                    name = "${planet.displayName} Yogakaraka Raja Yoga",
                    sanskritName = "Yogakaraka Raja Yoga",
                    category = YogaCategory.RAJA_YOGA,
                    planets = listOf(planet),
                    houses = listOf(context.houseOf(pos)),
                    description = "${planet.displayName} rules both a Kendra (${ruledKendras.joinToString()}) " +
                        "and a Trikona (${ruledTrikonas.joinToString()}), making it a single-planet Yogakaraka for this ascendant.",
                    effects = "A single-planet Yogakaraka concentrates angle and trine authority in one graha, " +
                        "delivering decisive rise, status, and structural support during its periods.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(planet, "Yogakaraka authority peaks"),
                    cancellationFactors = emptyList()
                )
            )
        }
        return yogas
    }

    private fun evaluateDusthanaYogas(context: YogaContext, yogas: MutableList<Yoga>) {
        val chart = context.wholeSignChart
        val analysis = VipareetaRajaYogaCalculator.analyzeVipareetaRajaYogas(chart) ?: return

        listOf(analysis.harshaYoga, analysis.saralaYoga, analysis.vimalaYoga).forEach { detailedYoga ->
            if (detailedYoga.isFormed) {
                val basePct = when (detailedYoga.strength) {
                    VipareetaRajaYogaCalculator.YogaStrength.EXCEPTIONAL -> 90.0
                    VipareetaRajaYogaCalculator.YogaStrength.STRONG -> 75.0
                    VipareetaRajaYogaCalculator.YogaStrength.MODERATE -> 60.0
                    VipareetaRajaYogaCalculator.YogaStrength.MILD -> 45.0
                    VipareetaRajaYogaCalculator.YogaStrength.WEAK -> 30.0
                    else -> 0.0
                }
                val finalPct = context.shadbalaAnalysis?.planetaryStrengths?.get(detailedYoga.dusthanaLord)
                    ?.percentageOfRequired
                    ?.let { (basePct * 0.6 + it * 0.4).coerceIn(10.0, 100.0) }
                    ?: basePct

                yogas.add(Yoga(
                    name = detailedYoga.yogaType.displayName,
                    sanskritName = detailedYoga.yogaType.sanskritName,
                    category = YogaCategory.RAJA_YOGA,
                    planets = listOf(detailedYoga.dusthanaLord),
                    houses = listOf(detailedYoga.placedInHouse),
                    description = detailedYoga.yogaType.description,
                    effects = detailedYoga.interpretation,
                    strength = YogaHelpers.strengthFromPercentage(finalPct),
                    strengthPercentage = finalPct,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(detailedYoga.dusthanaLord, "the reversal actually pays"),
                    cancellationFactors = detailedYoga.weaknessFactors,
                    detailedResult = detailedYoga,
                    
                    // Add high-precision keys
                    nameKey = detailedYoga.yogaType.nameKey,
                    descriptionKey = detailedYoga.yogaType.descKey
                ))
            }
        }
    }

    /**
     * Akhanda Samrajya Yoga - Powerful leadership and wealth
     */
    private fun evaluateAkhandaSamrajyaYoga(context: YogaContext, houseLords: Map<Int, Planet>): Yoga? {
        val chart = context.wholeSignChart
        val ascSign = context.ascendantSign
        
        // 1. Must be a fixed sign Lagna (Taurus, Leo, Scorpio, Aquarius)
        if (ascSign !in listOf(ZodiacSign.TAURUS, ZodiacSign.LEO, ZodiacSign.SCORPIO, ZodiacSign.AQUARIUS)) return null
        
        // 2. Jupiter must rule 2nd, 5th, or 11th
        val jupiterRulesWealth = when (ascSign) {
            ZodiacSign.SCORPIO -> true // Rules 2nd (Sagittarius) and 5th (Pisces)
            ZodiacSign.AQUARIUS -> true // Rules 2nd (Pisces) and 11th (Sagittarius)
            ZodiacSign.LEO -> true // Rules 5th (Sagittarius)
            ZodiacSign.TAURUS -> true // Rules 11th (Pisces)
            else -> false
        }
        
        if (!jupiterRulesWealth) return null
        
        // 3. One of the lords of 2, 9, 11 in Kendra from Moon
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON } ?: return null
        val lord2 = houseLords[2]
        val lord9 = houseLords[9]
        val lord11 = houseLords[11]
        
        val wealthLords = listOfNotNull(lord2, lord9, lord11)
        val wealthPositions = chart.planetPositions.filter { it.planet in wealthLords }
        
        val formed = wealthPositions.any { pos ->
            YogaHelpers.isInKendraFrom(pos, moonPos)
        }
        
        if (formed) {
            val strength = YogaHelpers.calculateDynamicYogaStrength(
                context,
                listOfNotNull(context.positionOf(Planet.JUPITER), moonPos)
            ).coerceAtLeast(80.0).coerceAtMost(100.0)
            return Yoga(
                name = "Akhanda Samrajya Yoga",
                sanskritName = "Akhanda Samrajya Yoga",
                category = YogaCategory.RAJA_YOGA,
                planets = listOf(Planet.JUPITER, Planet.MOON),
                houses = wealthPositions.map { context.houseOf(it) },
                description = "Your chart has the fixed-sign structure the classical texts assign to " +
                    "undisputed authority.",
                effects = "A fixed ascendant with the wealth lords in angles from the Moon means " +
                    "stability and reach at once, which produces people whose influence outlasts " +
                    "the position that gave it to them; authority is held rather than chased. The " +
                    "cost is immobility, because whatever makes the position durable also makes " +
                    "it hard to leave, and you can hold something long after it stops being worth " +
                    "holding.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = "Jupiter and Moon periods are when the reach extends.",
                cancellationFactors = emptyList()
            )
        }
        
        return null
    }

    /**
     * Evaluate Maha Bhagya Yoga
     * Male: Day birth, Sun/Moon/Asc in odd signs
     * Female: Night birth, Sun/Moon/Asc in even signs
     */
    private fun evaluateMahaBhagyaYoga(context: YogaContext): Yoga? {
        val chart = context.wholeSignChart
        val isDayBirth = YogaHelpers.isDayBirth(chart)
        
        val sunPos = context.positionOf(Planet.SUN) ?: return null
        val moonPos = context.positionOf(Planet.MOON) ?: return null
        val ascSign = context.ascendantSign
        
        val sunOdd = YogaHelpers.isOddSign(sunPos.sign.number)
        val moonOdd = YogaHelpers.isOddSign(moonPos.sign.number)
        val ascOdd = YogaHelpers.isOddSign(ascSign.number)
        
        val isMale = chart.birthData.gender == com.jyotish.sakha.core.model.Gender.MALE
        val isFemale = chart.birthData.gender == com.jyotish.sakha.core.model.Gender.FEMALE
        
        val formed = when {
            isMale && isDayBirth && sunOdd && moonOdd && ascOdd -> true
            isFemale && !isDayBirth && !sunOdd && !moonOdd && !ascOdd -> true
            else -> false
        }
        
        if (formed) {
            val strength = 85.0 // Maha Bhagya is very powerful
            return Yoga(
                name = "Maha Bhagya Yoga",
                sanskritName = "Maha Bhagya Yoga",
                category = YogaCategory.RAJA_YOGA,
                planets = listOf(Planet.SUN, Planet.MOON),
                houses = listOf(sunPos.house, moonPos.house, 1),
                description = if (isMale)
                    "You were born by day with Sun, Moon and ascendant all in odd signs, which the " +
                        "texts count as great fortune."
                else
                    "You were born by night with Sun, Moon and ascendant all in even signs, which " +
                        "the texts count as great fortune.",
                effects = "Maha Bhagya is a birth-circumstance yoga rather than a placement one, and " +
                    "what it describes is someone things go well for from the beginning: presence " +
                    "that people notice without being able to name, authority that arrives before " +
                    "the credentials do, and a run of luck long enough to be mistaken for " +
                    "character. The cost is exactly that mistake, since you will credit yourself " +
                    "for the tailwind and be genuinely confused the first time it drops.",
                strength = YogaStrength.EXTREMELY_STRONG,
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = "Sun and Moon periods are when the fortune is most visible.",
                cancellationFactors = emptyList()
            )
        }
        
        return null
    }

    /**
     * Pushkala Yoga - Lagna lord with Moon, Moon in Kendra, Moon's dispositor in Kendra strong
     */
    private fun evaluatePushkalaYoga(context: YogaContext, houseLords: Map<Int, Planet>): Yoga? {
        val lagnaLord = houseLords[1] ?: return null
        val lagnaLordPos = context.positionOf(lagnaLord) ?: return null
        val moonPos = context.positionOf(Planet.MOON) ?: return null
        
        // Moon in Kendra from Lagna
        if (context.houseOf(moonPos) !in listOf(1, 4, 7, 10)) return null
        
        // Lagna lord with Moon
        if (!YogaHelpers.areConjunct(lagnaLordPos, moonPos, 12.0)) return null
        
        // Moon's dispositor
        val moonDispositor = moonPos.sign.ruler
        val dispositorPos = context.positionOf(moonDispositor) ?: return null
        
        // Dispositor in Kendra from Lagna
        if (context.houseOf(dispositorPos) !in listOf(1, 4, 7, 10)) return null
        
        // Dispositor strong
        if (YogaHelpers.isExalted(dispositorPos) || YogaHelpers.isInOwnSign(dispositorPos)) {
            val strength = YogaHelpers.calculateDynamicYogaStrength(context, listOf(moonPos, lagnaLordPos, dispositorPos))
            return Yoga(
                name = "Pushkala Yoga",
                sanskritName = "Pushkala Yoga",
                category = YogaCategory.RAJA_YOGA,
                planets = listOf(Planet.MOON, lagnaLord, moonDispositor),
                houses = listOf(context.houseOf(moonPos), context.houseOf(dispositorPos)),
                description = "Your ascendant lord sits with the Moon in an angle, and the Moon's own ruler " +
                    "is strong.",
                effects = "Personality, mind and support all lined up: you are articulate, people in " +
                    "authority take to you, and standing arrives a little earlier than the work " +
                    "strictly justifies. Conduct is genuinely part of this, and that is what " +
                    "makes it last. The cost is dependence on being well thought of, which " +
                    "quietly rules out anything that would cost you the good opinion.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = "Moon periods and the periods of your ascendant lord.",
                cancellationFactors = emptyList()
            )
        }
        
        return null
    }

    /**
     * Evaluate Kendra-Trikona Raja Yogas (each unordered lord pair emitted once)
     */
    private fun evaluateKendraTrikonaYogas(
        context: YogaContext,
        kendraLords: List<Planet>,
        trikonaLords: List<Planet>
    ): List<Yoga> {
        val chart = context.wholeSignChart
        val yogas = mutableListOf<Yoga>()
        val seenPairs = mutableSetOf<Set<Planet>>()

        kendraLords.forEach { kendraLord ->
            trikonaLords.forEach { trikonaLord ->
                if (kendraLord != trikonaLord) {
                    val pairKey = setOf(kendraLord, trikonaLord)
                    if (!seenPairs.add(pairKey)) return@forEach

                    val kendraPos = context.positionOf(kendraLord)
                    val trikonaPos = context.positionOf(trikonaLord)

                    if (kendraPos != null && trikonaPos != null) {
                        // Check for conjunction
                        if (YogaHelpers.areConjunct(kendraPos, trikonaPos)) {
                            val strength = YogaHelpers.calculateDynamicYogaStrength(context, listOf(kendraPos, trikonaPos))
                            yogas.add(createKendraTrikonaRajaYoga(
                                kendraLord, trikonaLord, "conjunction", strength, chart
                            ))
                        }

                        // Check for mutual aspect
                        if (YogaHelpers.areMutuallyAspecting(kendraPos, trikonaPos)) {
                            val strength = (YogaHelpers.calculateDynamicYogaStrength(context, listOf(kendraPos, trikonaPos)) * 0.8)
                                .coerceIn(10.0, 100.0)
                            yogas.add(createKendraTrikonaRajaYoga(
                                kendraLord, trikonaLord, "aspect", strength, chart
                            ))
                        }

                        // Check for exchange (Parivartana)
                        if (context.areInExchange(kendraLord, trikonaLord)) {
                            val strength = (YogaHelpers.calculateDynamicYogaStrength(context, listOf(kendraPos, trikonaPos)) * 1.2)
                                .coerceIn(10.0, 100.0)
                            yogas.add(createParivartanaRajaYoga(kendraLord, trikonaLord, strength, chart))
                        }
                    }
                }
            }
        }

        return yogas
    }

    /**
     * Evaluate Neecha Bhanga Raja Yogas
     */
    private fun evaluateNeechaBhangaYogas(context: YogaContext): List<Yoga> {
        val chart = context.wholeSignChart
        val yogas = mutableListOf<Yoga>()

        context.wholeSignPositions.forEach { pos ->
            if (YogaHelpers.isDebilitated(pos)) {
                if (YogaHelpers.hasNeechaBhanga(pos, context)) {
                    val strength = YogaHelpers.calculateDynamicYogaStrength(context, listOf(pos))
                    yogas.add(createNeechaBhangaRajaYoga(pos.planet, strength, chart))
                }
            }
        }

        return yogas
    }

    /**
     * Evaluate Maha Raja Yoga (Jupiter and Venus in Kendra from Moon)
     */
    private fun evaluateMahaRajaYoga(context: YogaContext): List<Yoga> {
        val chart = context.wholeSignChart
        val yogas = mutableListOf<Yoga>()

        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
        val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }

        if (moonPos != null && jupiterPos != null && venusPos != null) {
            if (YogaHelpers.isInKendraFrom(jupiterPos, moonPos) &&
                YogaHelpers.isInKendraFrom(venusPos, moonPos)) {
                val strength = YogaHelpers.calculateDynamicYogaStrength(context, listOf(jupiterPos, venusPos, moonPos))
                yogas.add(
                    Yoga(
                        name = "Maha Raja Yoga",
                        sanskritName = "Maha Raja Yoga",
                        category = YogaCategory.RAJA_YOGA,
                        planets = listOf(Planet.JUPITER, Planet.VENUS, Planet.MOON),
                        houses = listOf(jupiterPos.house, venusPos.house),
                        description = "Jupiter and Venus both hold angles from your Moon, the largest of " +
                            "the classical fortune patterns.",
                        effects = "Both benefics in structural positions from the Moon give the two " +
                            "kinds of good fortune at once: the expansive kind that opens doors, " +
                            "and the pleasant kind that makes the room worth walking into. " +
                            "Recognition tends to be wide rather than local. The cost is that so " +
                            "much arrives without resistance that you may never develop the part " +
                            "of yourself that handles refusal.",
                        strength = YogaHelpers.strengthFromPercentage(strength),
                        strengthPercentage = strength,
                        isAuspicious = true,
                        activationPeriod = "Jupiter and Venus periods are when the scale of it becomes obvious.",
                        cancellationFactors = emptyList()
                    )
                )
            }
        }

        return yogas
    }

    // ==================== YOGA CREATION HELPERS ====================

    private fun createKendraTrikonaRajaYoga(
        kendraLord: Planet,
        trikonaLord: Planet,
        type: String,
        baseStrength: Double,
        chart: VedicChart
    ): Yoga {
        val kendraPos = chart.planetPositions.find { it.planet == kendraLord }
        val trikonaPos = chart.planetPositions.find { it.planet == trikonaLord }
        val positions = listOfNotNull(kendraPos, trikonaPos)

        val (cancellationFactor, cancellationReasons) = YogaHelpers.calculateCancellationFactor(positions, chart)
        val adjustedStrength = (baseStrength * cancellationFactor).coerceIn(10.0, 100.0)

        return Yoga(
            name = "Kendra-Trikona Raja Yoga",
            sanskritName = "Kendra-Trikona Raja Yoga",
            category = YogaCategory.RAJA_YOGA,
            planets = listOf(kendraLord, trikonaLord),
            houses = listOfNotNull(kendraPos?.house, trikonaPos?.house),
            description = "Structure and fortune work together in your chart instead of pulling against " +
                "each other.",
            effects = "An angle gives the platform and a trine gives the luck, and when their lords " +
                "combine the two stop being separate: position arrives with the means to hold it, " +
                "and promotion follows something you actually did. This is the most dependable " +
                "rise in the classical repertoire. The cost is that it is legible to other " +
                "people, so sponsorship and resentment tend to arrive in the same stretch.",
            strength = YogaHelpers.strengthFromPercentage(adjustedStrength),
            strengthPercentage = adjustedStrength,
            isAuspicious = true,
            activationPeriod = YogaVoice.window(kendraLord, trikonaLord, "the rise is most likely to be handed to you"),
            cancellationFactors = cancellationReasons.ifEmpty {
                listOf("Nothing in this chart is currently obstructing it.")
            }
        )
    }

    private fun createParivartanaRajaYoga(
        planet1: Planet,
        planet2: Planet,
        baseStrength: Double,
        chart: VedicChart
    ): Yoga {
        val pos1 = chart.planetPositions.find { it.planet == planet1 }
        val pos2 = chart.planetPositions.find { it.planet == planet2 }
        val positions = listOfNotNull(pos1, pos2)

        val (cancellationFactor, cancellationReasons) = YogaHelpers.calculateCancellationFactor(positions, chart)
        val adjustedStrength = (baseStrength * cancellationFactor).coerceIn(10.0, 100.0)

        return Yoga(
            name = "Parivartana Raja Yoga",
            sanskritName = "Parivartana Raja Yoga",
            category = YogaCategory.RAJA_YOGA,
            planets = listOf(planet1, planet2),
            houses = listOfNotNull(pos1?.house, pos2?.house),
            description = "Two of your planets have swapped signs, so the areas they rule now run each " +
                "other.",
            effects = "An exchange binds two parts of the chart permanently, each planet working in the " +
                "other's territory, which makes the rise structural rather than lucky — and " +
                "authority gained this way is rarely lost outright. The cost is that the two " +
                "areas can no longer be separated, so trouble in one is trouble in both, every " +
                "time.",
            strength = YogaHelpers.strengthFromPercentage(adjustedStrength),
            strengthPercentage = adjustedStrength,
            isAuspicious = true,
            activationPeriod = YogaVoice.window(planet1, planet2, "the exchange delivers"),
            cancellationFactors = cancellationReasons.ifEmpty {
                listOf("Nothing in this chart is currently obstructing it.")
            }
        )
    }

    private fun createNeechaBhangaRajaYoga(
        planet: Planet,
        baseStrength: Double,
        chart: VedicChart
    ): Yoga {
        val pos = chart.planetPositions.find { it.planet == planet }
        val cancellationReasons = mutableListOf<String>()
        var adjustedStrength = baseStrength

        if (pos != null) {
            // Check combustion
            val combustionFactor = YogaHelpers.getCombustionFactor(pos, chart)
            if (combustionFactor < 0.9) {
                adjustedStrength *= combustionFactor
                if (combustionFactor < 0.6) {
                    cancellationReasons.add("${planet.displayName} is combust - Neecha Bhanga weakened")
                }
            }

            // Check malefic aspects
            val afflictionFactor = YogaHelpers.getMaleficAfflictionFactor(pos, chart)
            if (afflictionFactor < 0.85) {
                adjustedStrength *= afflictionFactor
                cancellationReasons.add("Malefic aspects reduce yoga effectiveness")
            }

            // Check Papakartari
            if (YogaHelpers.isPapakartari(pos, chart)) {
                adjustedStrength *= 0.8
                cancellationReasons.add("Planet hemmed between malefics")
            }

            // Benefic aspects boost
            val beneficBoost = YogaHelpers.getBeneficAspectBoost(pos, chart)
            if (beneficBoost > 1.0) {
                adjustedStrength *= beneficBoost
            }

            // Identify cancellation type
            if (pos.house in listOf(1, 4, 7, 10)) {
                cancellationReasons.add(0, "Neecha Bhanga via Kendra placement")
            } else {
                val debilitatedSignLord = pos.sign.ruler
                val lordPos = chart.planetPositions.find { it.planet == debilitatedSignLord }
                if (lordPos != null && lordPos.house in listOf(1, 4, 7, 10)) {
                    cancellationReasons.add(0, "Neecha Bhanga via sign lord in Kendra")
                }
            }
        }

        return Yoga(
            name = "Neecha Bhanga Raja Yoga",
            sanskritName = "Neecha Bhanga Raja Yoga",
            category = YogaCategory.RAJA_YOGA,
            planets = listOf(planet),
            houses = listOfNotNull(pos?.house),
            description = "A debilitated planet in your chart has had its weakness cancelled, which makes " +
                "this a rise rather than a flaw.",
            effects = "The planet starts at its worst and does not stay there. What this describes is " +
                "someone who begins without advantages and ends with standing, where the early " +
                "difficulty is precisely what built the capability, and recognition arrives late " +
                "and usually deserved. The cost is that the first half is real: the struggle is " +
                "not skipped, only redeemed.",
            strength = YogaHelpers.strengthFromPercentage(adjustedStrength.coerceIn(10.0, 100.0)),
            strengthPercentage = adjustedStrength.coerceIn(10.0, 100.0),
            isAuspicious = true,
            activationPeriod = YogaVoice.window(planet, "the reversal happens"),
            cancellationFactors = cancellationReasons.ifEmpty {
                listOf("The cancellation is clean and the yoga operates in full.")
            }
        )
    }
}
