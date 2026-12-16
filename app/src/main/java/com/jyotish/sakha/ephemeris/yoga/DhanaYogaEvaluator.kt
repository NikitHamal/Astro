package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign

/**
 * Dhana Yoga Evaluator - Wealth and Prosperity Combinations
 *
 * Dhana Yogas are formed through the association of wealth-indicating houses:
 * - 2nd house (accumulated wealth, family resources)
 * - 5th house (past merit, speculative gains)
 * - 9th house (fortune, luck)
 * - 11th house (gains, income)
 *
 * Types evaluated:
 * 1. Basic Dhana Yoga - Lords of 2, 5, 9, 11 in conjunction or exchange
 * 2. Lakshmi Yoga - Venus strong in Kendra/Trikona
 * 3. Kubera Yoga - Jupiter and Mercury in 2nd house
 * 4. Chandra-Mangala Yoga - Moon-Mars conjunction for business wealth
 * 5. Labha Yoga - 11th lord well-placed
 *
 * Based on:
 * - Brihat Parasara Hora Shastra (BPHS), Chapter 40
 * - Phaladeepika, Chapter 6
 *
 * @author JyotishSakha
 */
class DhanaYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.DHANA_YOGA

    override fun evaluate(context: YogaContext): List<Yoga> {
        val chart = context.wholeSignChart
        val yogas = mutableListOf<Yoga>()
        val houseLords = context.houseLords

        // Dhana houses: 2 (wealth), 5 (past merit), 9 (fortune), 11 (gains)
        val dhanaHouses = listOf(2, 5, 9, 11)
        val dhanaLords = dhanaHouses.mapNotNull { houseLords[it] }.distinct()

        // 1. Basic Dhana Yoga: Lords of 2, 5, 9, 11 in conjunction
        yogas.addAll(YogaHelpers.applyShadbalaToYogas(evaluateBasicDhanaYogas(chart, dhanaLords), context))

        // 2. Lakshmi Yoga (already uses calculateDynamicYogaStrength(context, ...))
        evaluateLakshmiYoga(context)?.let { yogas.add(it) }

        // 3. Kubera Yoga
        evaluateKuberaYoga(chart)?.let { yogas.addAll(YogaHelpers.applyShadbalaToYogas(listOf(it), context)) }

        // 4. Chandra-Mangala Yoga
        evaluateChandraMangalaYoga(chart)?.let { yogas.addAll(YogaHelpers.applyShadbalaToYogas(listOf(it), context)) }

        // 5. Labha Yoga
        evaluateLabhaYoga(chart, houseLords)?.let { yogas.addAll(YogaHelpers.applyShadbalaToYogas(listOf(it), context)) }

        // 6. Vasumathi Yoga
        evaluateVasumathiYoga(chart)?.let { yogas.addAll(YogaHelpers.applyShadbalaToYogas(listOf(it), context)) }

        // 7. Mahalaxmi Yoga
        evaluateMahalaxmiYoga(chart, houseLords)?.let { yogas.addAll(YogaHelpers.applyShadbalaToYogas(listOf(it), context)) }

        // 8. Indu Lagna Dhana Yoga
        evaluateInduLagnaYoga(chart, houseLords)?.let { yogas.addAll(YogaHelpers.applyShadbalaToYogas(listOf(it), context)) }

        return yogas
    }

    /**
     * Evaluate Vasumathi Yoga - Benefics in all Upachayas (3, 6, 10, 11) from Lagna or Moon
     */
    private fun evaluateVasumathiYoga(chart: VedicChart): Yoga? {
        val benefics = listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY)
        val upachayas = listOf(3, 6, 10, 11)
        
        val beneficsInUpachayaFromLagna = chart.planetPositions.filter { 
            it.planet in benefics && it.house in upachayas 
        }
        
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        val beneficsInUpachayaFromMoon = if (moonPos != null) {
            chart.planetPositions.filter { 
                it.planet in benefics && YogaHelpers.getHouseFrom(it.sign, moonPos.sign) in upachayas
            }
        } else emptyList()
        
        val isFormed = beneficsInUpachayaFromLagna.size >= 3 || beneficsInUpachayaFromMoon.size >= 3
        
        if (isFormed) {
            val strength = 75.0
            return Yoga(
                name = "Vasumathi Yoga",
                sanskritName = "Vasumathi Yoga",
                category = YogaCategory.DHANA_YOGA,
                planets = benefics,
                houses = upachayas,
                description = "Every benefic you have sits in a house that grows with time, so you get " +
                    "richer than you started.",
                effects = "The upachaya houses reward repetition, and all your helpful planets are in " +
                    "them, which means effort accumulates instead of resetting: income climbs " +
                    "through your thirties and forties rather than peaking early, and " +
                    "independence comes from persistence rather than from any single break. The " +
                    "cost is that it is slow enough to be invisible while it happens, so you can " +
                    "spend the entire climb feeling behind.",
                strength = YogaStrength.STRONG,
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = "Benefic periods are when the accumulation is fastest, though it never " +
                    "entirely stops.",
                cancellationFactors = emptyList()
            )
        }
        
        return null
    }

    /**
     * Evaluate Mahalaxmi Yoga - 9th lord in Kendra and Venus strong
     */
    private fun evaluateMahalaxmiYoga(chart: VedicChart, houseLords: Map<Int, Planet>): Yoga? {
        val lord9 = houseLords[9] ?: return null
        val lord9Pos = chart.planetPositions.find { it.planet == lord9 } ?: return null
        val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS } ?: return null
        
        val isLord9InKendra = lord9Pos.house in listOf(1, 4, 7, 10)
        val isVenusStrong = YogaHelpers.isExalted(venusPos) || YogaHelpers.isInOwnSign(venusPos)
        
        if (isLord9InKendra && isVenusStrong) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(lord9Pos, venusPos))
            return Yoga(
                name = "Mahalaxmi Yoga",
                sanskritName = "Mahalaxmi Yoga",
                category = YogaCategory.DHANA_YOGA,
                planets = listOf(lord9, Planet.VENUS),
                houses = listOf(lord9Pos.house, venusPos.house),
                description = "Your ninth lord holds an angle and Venus is strong, which is the classical " +
                    "signature of grace.",
                effects = "Fortune here has ease attached: money arrives through the people and beliefs " +
                    "you already have rather than through struggle, and there is usually " +
                    "something genuinely generous in how you hold it. The cost is the assumption " +
                    "underneath, that things work out, which is accurate often enough to be " +
                    "dangerous on the one occasion it is not.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = "The periods of your ninth lord and of Venus are when this actually pays out.",
                cancellationFactors = emptyList()
            )
        }
        
        return null
    }

    /**
     * Evaluate Indu Lagna Dhana Yoga
     */
    private fun evaluateInduLagnaYoga(chart: VedicChart, houseLords: Map<Int, Planet>): Yoga? {
        // Ray values: Sun: 30, Moon: 16, Mars: 6, Merc: 8, Jup: 10, Ven: 12, Sat: 1
        val rayValues = mapOf(
            Planet.SUN to 30, Planet.MOON to 16, Planet.MARS to 6,
            Planet.MERCURY to 8, Planet.JUPITER to 10, Planet.VENUS to 12, Planet.SATURN to 1
        )
        
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON } ?: return null
        val moonSign = moonPos.sign
        
        // 9th lord from Lagna
        val lord9Lagna = houseLords[9] ?: return null
        
        // 9th lord from Moon
        val sign9Moon = ZodiacSign.entries[(moonSign.ordinal + 8) % 12]
        val lord9Moon = sign9Moon.ruler
        
        val totalRays = (rayValues[lord9Lagna] ?: 0) + (rayValues[lord9Moon] ?: 0)
        val housesFromMoon = totalRays % 12
        val induLagnaSign = ZodiacSign.entries[(moonSign.ordinal + (if (housesFromMoon == 0) 11 else housesFromMoon - 1)) % 12]
        
        // Check for planets in Indu Lagna
        val planetsInInduLagna = chart.planetPositions.filter { it.sign == induLagnaSign }
        
        if (planetsInInduLagna.isNotEmpty()) {
            val beneficsCount = planetsInInduLagna.count { YogaHelpers.isNaturalBenefic(it.planet) }
            val strength = 50.0 + (beneficsCount * 15.0)
            
            return Yoga(
                name = "Indu Lagna Dhana Yoga",
                sanskritName = "Indu Lagna Dhana Yoga",
                category = YogaCategory.DHANA_YOGA,
                planets = planetsInInduLagna.map { it.planet },
                houses = planetsInInduLagna.map { it.house },
                description = "Planets sit on your wealth point, a second ascendant the chart derives from " +
                    "the Moon.",
                effects = "Indu Lagna marks where money actually comes from, as opposed to where you " +
                    "expect it, and having planets there means your earning follows one specific " +
                    "channel rather than a general prosperity. The channel is usually not the " +
                    "obvious one. The cost is the time lost looking in the wrong place before you " +
                    "find it.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceAtMost(100.0)),
                strengthPercentage = strength.coerceAtMost(100.0),
                isAuspicious = true,
                activationPeriod = "The periods of the planets standing on that point are when the channel " +
                    "opens.",
                cancellationFactors = emptyList()
            )
        }
        
        return null
    }

    /**
     * Evaluate basic Dhana Yogas from wealth house lord conjunctions
     */
    private fun evaluateBasicDhanaYogas(
        chart: VedicChart,
        dhanaLords: List<Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        dhanaLords.forEachIndexed { i, lord1 ->
            dhanaLords.drop(i + 1).forEach { lord2 ->
                val pos1 = chart.planetPositions.find { it.planet == lord1 }
                val pos2 = chart.planetPositions.find { it.planet == lord2 }

                if (pos1 != null && pos2 != null && YogaHelpers.areConjunct(pos1, pos2)) {
                    val strength = YogaHelpers.calculateYogaStrength(chart, listOf(pos1, pos2))
                    yogas.add(
                        Yoga(
                            name = "${lord1.displayName}-${lord2.displayName} Dhana Yoga",
                            sanskritName = "Dhana Yoga",
                            category = YogaCategory.DHANA_YOGA,
                            planets = listOf(lord1, lord2),
                            houses = listOf(pos1.house, pos2.house),
                            description = "Two of your wealth-house lords are sitting together, which " +
                                "concentrates the earning.",
                            effects = "When the rulers of money houses combine, income comes from one " +
                                "place rather than many, and " +
                                "${YogaHelpers.getHouseSignifications(pos1.house)} is where it " +
                                "accumulates — more reliably than a scattered chart manages. The " +
                                "cost is concentration itself: one source is also one point of " +
                                "failure, and nothing here has made you build a second.",
                            strength = YogaHelpers.strengthFromPercentage(strength),
                            strengthPercentage = strength,
                            isAuspicious = true,
                            activationPeriod = YogaVoice.window(lord1, lord2, "the money actually moves"),
                            cancellationFactors = listOf(
                                "If either planet is combust the yoga reads well on paper and delivers little.",
                                "A debilitated lord with nothing cancelling it weakens the whole arrangement."
                            ),
                            
                            // Add high-precision keys
                            effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_CAT_DHANA
                        )
                    )
                }
            }
        }

        return yogas
    }

    /**
     * Evaluate Lakshmi Yoga (classical BPHS rule):
     * Strong Lagna lord (own/exalted) and strong 9th lord (own/exalted) placed in a Kendra or Trikona.
     */
    private fun evaluateLakshmiYoga(context: YogaContext): Yoga? {
        val lagnaLord = context.houseLords[1] ?: return null
        val lord9 = context.houseLords[9] ?: return null

        val lagnaLordPos = context.positionOf(lagnaLord) ?: return null
        val lord9Pos = context.positionOf(lord9) ?: return null

        val lagnaStrong = YogaHelpers.isExalted(lagnaLordPos) || YogaHelpers.isInOwnSign(lagnaLordPos)
        val lord9GoodHouse = context.houseOf(lord9Pos) in listOf(1, 4, 5, 7, 9, 10)
        val lord9Strong = YogaHelpers.isExalted(lord9Pos) || YogaHelpers.isInOwnSign(lord9Pos)

        if (lagnaStrong && lord9GoodHouse && lord9Strong) {
            val participating = listOf(lagnaLordPos, lord9Pos).distinctBy { it.planet }
            val strength = (YogaHelpers.calculateDynamicYogaStrength(context, participating) * 1.1)
                .coerceIn(10.0, 100.0)
            return Yoga(
                name = "Lakshmi Yoga",
                sanskritName = "Lakshmi Yoga",
                category = YogaCategory.DHANA_YOGA,
                planets = listOf(lagnaLord, lord9).distinct(),
                houses = listOf(context.houseOf(lagnaLordPos), context.houseOf(lord9Pos)).distinct(),
                description = "Your ascendant lord is strong and your fortune lord holds a structural house in " +
                    "dignity.",
                effects = "The two planets that decide who you are and what comes to you are both " +
                    "working properly, which is why this reads as the settled version of good " +
                    "fortune: money, standing, learning, and a bearing people respond to. It " +
                    "arrives without much struggle. The cost of that is a poor instinct for how " +
                    "hard things are for other people.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lagnaLord, lord9, "the standing and the wealth both arrive"),
                cancellationFactors = emptyList()
            )
        }

        return null
    }

    /**
     * Evaluate Kubera Yoga - Jupiter in 2nd with Mercury
     */
    private fun evaluateKuberaYoga(chart: VedicChart): Yoga? {
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER } ?: return null
        val mercuryPos = chart.planetPositions.find { it.planet == Planet.MERCURY } ?: return null

        if (jupiterPos.house == 2 && YogaHelpers.areConjunct(jupiterPos, mercuryPos)) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(jupiterPos, mercuryPos))
            return Yoga(
                name = "Kubera Yoga",
                sanskritName = "Kubera Yoga",
                category = YogaCategory.DHANA_YOGA,
                planets = listOf(Planet.JUPITER, Planet.MERCURY),
                houses = listOf(2),
                description = "Jupiter and Mercury share your second house, which is about as good as " +
                    "financial judgement gets.",
                effects = "Scale and arithmetic in the same place: you see both what a thing is worth " +
                    "and what it costs, which is why this combination turns up in bankers, " +
                    "accountants and people who quietly end up managing other people's money. " +
                    "Family wealth is usually part of it. The cost is that being good with money " +
                    "can substitute for deciding what the money is for.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = "Jupiter and Mercury periods are when it is made and, more to the point, " +
                    "kept.",
                cancellationFactors = emptyList()
            )
        }

        return null
    }

    /**
     * Evaluate Chandra-Mangala Yoga - Moon-Mars conjunction for wealth
     */
    private fun evaluateChandraMangalaYoga(chart: VedicChart): Yoga? {
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON } ?: return null
        val marsPos = chart.planetPositions.find { it.planet == Planet.MARS } ?: return null

        if (YogaHelpers.areConjunct(moonPos, marsPos)) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(moonPos, marsPos))
            return Yoga(
                name = "Chandra-Mangala Yoga",
                sanskritName = "Chandra-Mangala Yoga",
                category = YogaCategory.DHANA_YOGA,
                planets = listOf(Planet.MOON, Planet.MARS),
                houses = listOf(moonPos.house),
                description = "Moon and Mars together: you make money by moving on things before the " +
                    "information is complete.",
                effects = "This is the trader's combination, instinct and nerve in one place, and it " +
                    "suits business, property and anything decided at speed. It earns. The cost " +
                    "is that the same wiring does not know how to wait, so gains get taken early " +
                    "and risks get taken late, and your moods end up priced into the balance " +
                    "sheet.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = "Moon and Mars periods are when both the earning and the impatience peak.",
                cancellationFactors = listOf(
                    "In the sixth, eighth or twelfth house the drive stays and the profit thins."
                )
            )
        }

        return null
    }

    /**
     * Evaluate Labha Yoga - 11th lord well-placed
     */
    private fun evaluateLabhaYoga(chart: VedicChart, houseLords: Map<Int, Planet>): Yoga? {
        val lord11 = houseLords[11] ?: return null
        val lord11Pos = chart.planetPositions.find { it.planet == lord11 } ?: return null

        if (lord11Pos.house in listOf(1, 2, 5, 9, 10, 11)) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(lord11Pos))
            return Yoga(
                name = "Labha Yoga",
                sanskritName = "Labha Yoga",
                category = YogaCategory.DHANA_YOGA,
                planets = listOf(lord11),
                houses = listOf(lord11Pos.house),
                description = "Your eleventh lord is well placed, so what is supposed to come in actually " +
                    "comes in.",
                effects = "The planet governing gains is in good condition, so income through " +
                    "${YogaHelpers.getHouseSignifications(lord11Pos.house)} arrives without the " +
                    "usual friction and your wants tend to get met. The cost is that desire is " +
                    "the engine: meeting a want does not reduce it, so the number you are aiming " +
                    "at keeps moving and nothing in the chart tells you when to stop.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lord11, "gains arrive with the least resistance"),
                cancellationFactors = emptyList()
            )
        }

        return null
    }
}
