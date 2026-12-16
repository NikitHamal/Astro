package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign

/**
 * Extended Dhana (Wealth) Yoga Evaluator - Comprehensive Wealth Combinations
 *
 * This evaluator handles the extended set of wealth-producing yogas beyond
 * the basic dhana combinations. These yogas indicate financial prosperity,
 * material abundance, and resource accumulation.
 *
 * Categories covered:
 * 1. Classical Dhana Yogas from BPHS
 * 2. Lakshmi Yogas - Goddess of wealth combinations
 * 3. Kubera Yogas - God of wealth combinations
 * 4. 2nd and 11th House Special Combinations
 * 5. Planet-Specific Wealth Yogas
 * 6. Hora Lagna Wealth Yogas
 * 7. Multiple Source Wealth Yogas
 * 8. Hidden Wealth/Inheritance Yogas
 * 9. Business/Commerce Yogas
 * 10. Property and Asset Yogas
 *
 * Based on classical texts:
 * - Brihat Parasara Hora Shastra (BPHS), Chapters 37-39
 * - Phaladeepika, Chapters 8-9
 * - Jataka Parijata, Chapter 9
 * - Saravali, Chapters 37-40
 * - Uttara Kalamrita, Section 4
 *
 * @author JyotishSakha
 */
class ExtendedDhanaYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.DHANA_YOGA

    override fun evaluate(context: YogaContext): List<Yoga> {
        val chart = context.wholeSignChart
        val yogas = mutableListOf<Yoga>()
        val ascendantSign = context.ascendantSign
        val houseLords = context.houseLords

        // 1. Classical Dhana Yogas
        yogas.addAll(evaluateClassicalDhanaYogas(chart, houseLords))

        // 2. Lakshmi Yogas
        yogas.addAll(evaluateLakshmiYogas(chart, houseLords))

        // 3. Special 2nd House Yogas
        yogas.addAll(evaluate2ndHouseYogas(chart, houseLords))

        // 4. Special 11th House Yogas
        yogas.addAll(evaluate11thHouseYogas(chart, houseLords))

        // 5. Planet-Specific Wealth Yogas
        yogas.addAll(evaluatePlanetWealthYogas(chart, houseLords))

        // 6. Hidden Wealth and Inheritance Yogas
        yogas.addAll(evaluateHiddenWealthYogas(chart, houseLords))

        // 7. Business and Commerce Yogas
        yogas.addAll(evaluateBusinessYogas(chart, houseLords))

        // 8. Property and Real Estate Yogas
        yogas.addAll(evaluatePropertyYogas(chart, houseLords))

        // 9. Multiple Income Source Yogas
        yogas.addAll(evaluateMultipleIncomeYogas(chart, houseLords))

        // 10. Rare and Exceptional Wealth Yogas
        yogas.addAll(evaluateRareWealthYogas(chart, houseLords, ascendantSign))

        return YogaHelpers.applyShadbalaToYogas(yogas, context)
    }

    // ==================== CLASSICAL DHANA YOGAS ====================

    private fun evaluateClassicalDhanaYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val lord1 = houseLords[1]
        val lord2 = houseLords[2]
        val lord5 = houseLords[5]
        val lord9 = houseLords[9]
        val lord11 = houseLords[11]

        // Get positions
        val lord1Pos = if (lord1 != null) chart.planetPositions.find { it.planet == lord1 } else null
        val lord2Pos = if (lord2 != null) chart.planetPositions.find { it.planet == lord2 } else null
        val lord5Pos = if (lord5 != null) chart.planetPositions.find { it.planet == lord5 } else null
        val lord9Pos = if (lord9 != null) chart.planetPositions.find { it.planet == lord9 } else null
        val lord11Pos = if (lord11 != null) chart.planetPositions.find { it.planet == lord11 } else null

        // Dhana Yoga Type 1: 2nd lord with 11th lord
        if (lord2Pos != null && lord11Pos != null) {
            val connected = YogaHelpers.areConjunct(lord2Pos, lord11Pos) ||
                    YogaHelpers.isAspecting(lord2Pos, lord11Pos) ||
                    YogaHelpers.isAspecting(lord11Pos, lord2Pos)

            if (connected) {
                val isConjunct = YogaHelpers.areConjunct(lord2Pos, lord11Pos)
                val strength = if (isConjunct) 85.0 else 75.0

                yogas.add(Yoga(
                    name = "Dhana-Labha Yoga",
                    sanskritName = "धन-लाभ योग",
                    category = YogaCategory.DHANA_YOGA,
                    planets = listOfNotNull(lord2, lord11).distinct(),
                    houses = listOf(lord2Pos.house, lord11Pos.house).distinct(),
                    description = "Your savings lord and your income lord are working together: what comes " +
                        "in stays in.",
                    effects = "Money reaches you through more than one channel and family or network is " +
                        "usually part of at least one of them — and unusually, what arrives also " +
                        "gets kept. Your speech earns here, literally: the conversations are " +
                        "where the deals happen. This is one of the more reliable wealth " +
                        "patterns, and its only weakness is that it rewards you for staying where " +
                        "the network already is.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lord2!!, lord11!!, "the earning and the keeping line up"),
                    cancellationFactors = listOf(
                        "Both wealth houses are directly linked, which is why this one holds up so consistently."
                    )
                ))
            }
        }

        // Dhana Yoga Type 2: 5th lord with 9th lord (Trikona wealth)
        if (lord5Pos != null && lord9Pos != null) {
            val connected = YogaHelpers.areConjunct(lord5Pos, lord9Pos) ||
                    YogaHelpers.isAspecting(lord5Pos, lord9Pos) ||
                    YogaHelpers.isAspecting(lord9Pos, lord5Pos)

            if (connected) {
                val isConjunct = YogaHelpers.areConjunct(lord5Pos, lord9Pos)
                val strength = if (isConjunct) 90.0 else 80.0

                yogas.add(Yoga(
                    name = "Trikona Dhana Yoga",
                    sanskritName = "त्रिकोण धन योग",
                    category = YogaCategory.DHANA_YOGA,
                    planets = listOfNotNull(lord5, lord9).distinct(),
                    houses = listOf(lord5Pos.house, lord9Pos.house).distinct(),
                    description = "Your fifth and ninth lords are linked: money arrives as though you had " +
                        "already paid for it.",
                    effects = "This is the classical merit pattern — the investments work, the creative " +
                        "bet pays, the father's side contributes, and none of it feels " +
                        "particularly earned in the moment. Children often figure in the money " +
                        "story. What it discourages is caution, because the hunches keep being " +
                        "right until the one that is not.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lord5!!, lord9!!, "the fortunate money arrives"),
                    cancellationFactors = listOf(
                        "The fortune houses are the most reliable in the chart — little offsets this.",
                        "The money here follows doing the right thing, and dries up when it stops."
                    )
                ))
            }
        }

        // Dhana Yoga Type 3: 1st lord with 2nd lord
        if (lord1Pos != null && lord2Pos != null) {
            val connected = YogaHelpers.areConjunct(lord1Pos, lord2Pos) ||
                    lord1Pos.house == 2 || lord2Pos.house == 1

            if (connected) {
                val strength = 80.0

                yogas.add(Yoga(
                    name = "Lagna-Dhana Yoga",
                    sanskritName = "लग्न-धन योग",
                    category = YogaCategory.DHANA_YOGA,
                    planets = listOfNotNull(lord1, lord2).distinct(),
                    houses = listOf(lord1Pos.house, lord2Pos.house).distinct(),
                    description = "Your ascendant lord and your money lord are connected: you are the " +
                        "source of your own income.",
                    effects = "Nothing here arrives without you — your effort, your voice, your name is " +
                        "what generates the money, and your family backs it rather than funds it. " +
                        "It ties identity to income, which works while the income works. The cost " +
                        "is that you cannot step back from earning without feeling like you have " +
                        "stopped being yourself.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lord1!!, "the self-made earning accelerates"),
                    cancellationFactors = listOf(
                        "Self and wealth are directly linked, so the returns track your own effort closely."
                    )
                ))
            }
        }

        // Count multiple dhana yoga combinations
        val dhanaLordConnections = mutableListOf<Pair<Planet, Planet>>()
        val dhanaLords = listOfNotNull(lord1, lord2, lord5, lord9, lord11).distinct()

        for (i in dhanaLords.indices) {
            for (j in i + 1 until dhanaLords.size) {
                val pos1 = chart.planetPositions.find { it.planet == dhanaLords[i] }
                val pos2 = chart.planetPositions.find { it.planet == dhanaLords[j] }
                if (pos1 != null && pos2 != null &&
                    (YogaHelpers.areConjunct(pos1, pos2) ||
                            YogaHelpers.isAspecting(pos1, pos2) ||
                            YogaHelpers.isAspecting(pos2, pos1))) {
                    dhanaLordConnections.add(Pair(dhanaLords[i], dhanaLords[j]))
                }
            }
        }

        if (dhanaLordConnections.size >= 3) {
            yogas.add(Yoga(
                name = "Bahudha Dhana Yoga",
                sanskritName = "बहुधा धन योग",
                category = YogaCategory.DHANA_YOGA,
                planets = dhanaLordConnections.flatMap { listOf(it.first, it.second) }.distinct(),
                houses = emptyList(),
                description = "${dhanaLordConnections.size} separate wealth connections run through your " +
                    "chart at once.",
                effects = "Several wealth patterns stacking is different in kind from one strong one: " +
                    "income comes from directions that are not correlated, so a bad year in one " +
                    "does not become a bad year overall. This is what financial security actually " +
                    "looks like in a chart. The risk is diversifying past the point where any " +
                    "single line gets enough attention to grow.",
                strength = YogaStrength.VERY_STRONG,
                strengthPercentage = 90.0,
                isAuspicious = true,
                activationPeriod = "Each of the wealth lords involved brings its own kind of money in its own " +
                    "period.",
                cancellationFactors = listOf(
                    "Several wealth patterns in one chart compound rather than merely add."
                )
            ))
        }

        return yogas
    }

    // ==================== LAKSHMI YOGAS ====================

    private fun evaluateLakshmiYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val lord1 = houseLords[1]
        val lord9 = houseLords[9]
        val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }

        val lord1Pos = if (lord1 != null) chart.planetPositions.find { it.planet == lord1 } else null
        val lord9Pos = if (lord9 != null) chart.planetPositions.find { it.planet == lord9 } else null

        // Lakshmi Yoga Type 1: 9th lord strong in kendra/trikona, lagna lord also strong
        if (lord9Pos != null && lord1Pos != null) {
            val lord9Strong = lord9Pos.house in listOf(1, 4, 5, 7, 9, 10) &&
                    (YogaHelpers.isExalted(lord9Pos) || YogaHelpers.isInOwnSign(lord9Pos))
            val lord1Strong = lord1Pos.house in listOf(1, 4, 5, 7, 9, 10)

            if (lord9Strong && lord1Strong) {
                yogas.add(Yoga(
                    name = "Maha Lakshmi Yoga",
                    sanskritName = "महा लक्ष्मी योग",
                    category = YogaCategory.DHANA_YOGA,
                    planets = listOfNotNull(lord9, lord1).distinct(),
                    houses = listOf(lord9Pos.house, lord1Pos.house).distinct(),
                    description = "Your ninth lord is dignified and well-placed with a strong ascendant " +
                        "lord — the Lakshmi pattern.",
                    effects = "This is the classical abundance signature: money, standing and a " +
                        "lifestyle that shows it, arriving through good fortune rather than " +
                        "grind. You give a great deal of it away, and that is part of why it " +
                        "keeps coming. The one thing it will not survive is being used purely for " +
                        "itself — this pattern is conditional on what the money is for.",
                    strength = YogaStrength.EXTREMELY_STRONG,
                    strengthPercentage = 95.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lord9!!, "the abundance actually arrives"),
                    cancellationFactors = listOf(
                        "One of the strongest wealth patterns in the classical list.",
                        "It is conditional on generosity — the classics are unusually consistent on that point."
                    )
                ))
            }
        }

        // Lakshmi Yoga Type 2: Venus in own/exalted sign in kendra/trikona
        if (venusPos != null) {
            val venusStrong = (YogaHelpers.isExalted(venusPos) || YogaHelpers.isInOwnSign(venusPos)) &&
                    venusPos.house in listOf(1, 4, 5, 7, 9, 10)

            if (venusStrong) {
                yogas.add(Yoga(
                    name = "Shukra Lakshmi Yoga",
                    sanskritName = "शुक्र लक्ष्मी योग",
                    category = YogaCategory.DHANA_YOGA,
                    planets = listOf(Planet.VENUS),
                    houses = listOf(venusPos.house),
                    description = "Venus is dignified in a strong house: beautiful things come to you and " +
                        "pay for themselves.",
                    effects = "Venus is the planet the wealth goddess is read through, so this gives " +
                        "comfort, taste and possessions that appreciate — and often a partner who " +
                        "improves your financial position. The earning is genuinely pleasant " +
                        "here. What it will not do is push: nothing in this pattern makes you " +
                        "want more than you already have.",
                    strength = YogaStrength.VERY_STRONG,
                    strengthPercentage = 85.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.VENUS, "comfort and the money for it both arrive"),
                    cancellationFactors = listOf(
                        "Venus is the natural significator of wealth here, so this works without help.",
                        "It attracts money rather than pursuing it — the difference matters for timing."
                    )
                ))
            }
        }

        // Chandra-Mangala Yoga - Moon and Mars conjunction (wealth yoga)
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }

        if (moonPos != null && marsPos != null && YogaHelpers.areConjunct(moonPos, marsPos)) {
            val inGoodHouse = moonPos.house in listOf(1, 2, 4, 5, 9, 10, 11)
            val strength = if (inGoodHouse) 80.0 else 65.0

            yogas.add(Yoga(
                name = "Chandra-Mangala Yoga",
                sanskritName = "चन्द्र-मंगल योग",
                category = YogaCategory.DHANA_YOGA,
                planets = listOf(Planet.MOON, Planet.MARS),
                houses = listOf(moonPos.house),
                description = "Moon and Mars sit together: you can feel a deal before you can explain it.",
                effects = "This is the classical business-sense combination — instinct and nerve in the " +
                    "same place, which is exactly what buying and selling needs. Property recurs, " +
                    "and so does money through your mother's side. The failure mode is committing " +
                    "on the feeling and skipping the check, because the feeling is right often " +
                    "enough to be dangerous.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = inGoodHouse,
                activationPeriod = YogaVoice.window(Planet.MOON, Planet.MARS, "the financial openings appear and want acting on quickly"),
                cancellationFactors = listOf(
                    "In the wealth houses this is considerably stronger than elsewhere.",
                    "The instinct is real and unverified — check the numbers anyway."
                )
            ))
        }

        return yogas
    }

    // ==================== 2ND HOUSE YOGAS ====================

    private fun evaluate2ndHouseYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val planetsIn2 = chart.planetPositions.filter { it.house == 2 }
        val lord2 = houseLords[2]
        val lord2Pos = if (lord2 != null) chart.planetPositions.find { it.planet == lord2 } else null

        // Benefics in 2nd house
        val beneficsIn2 = planetsIn2.filter { it.planet in listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON) }
        if (beneficsIn2.isNotEmpty()) {
            val jupiterPresent = beneficsIn2.any { it.planet == Planet.JUPITER }
            val strength = if (jupiterPresent) 85.0 else 75.0

            yogas.add(Yoga(
                name = "Shubha Dhana Bhava Yoga",
                sanskritName = "शुभ धन भाव योग",
                category = YogaCategory.DHANA_YOGA,
                planets = beneficsIn2.map { it.planet },
                houses = listOf(2),
                description = "${beneficsIn2.size} benefic${if (beneficsIn2.size > 1) "s" else ""} sit in " +
                    "your money house, so savings accumulate quietly.",
                effects = "What accumulates here is not just money — it is food, valuables, things " +
                    "worth keeping, and a way of speaking that people want to listen to. Family " +
                    "relations are generally warm. ${if (jupiterPresent) "Jupiter among them adds judgement about spending, which is rarer than the earning itself." else "The one thing missing is urgency: comfortable savings do not produce ambition."}",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = "The periods of the benefics in your second house are when the savings " +
                    "visibly grow.",
                cancellationFactors = listOf(
                    "Benefics in the money house is among the most dependable wealth placements.",
                    "Jupiter here specifically governs how the money gets spent, not how much arrives."
                )
            ))
        }

        // 2nd lord exalted or in own sign
        if (lord2Pos != null && (YogaHelpers.isExalted(lord2Pos) || YogaHelpers.isInOwnSign(lord2Pos))) {
            yogas.add(Yoga(
                name = "Uccha/Swakshetra Dhanesh Yoga",
                sanskritName = "उच्च/स्वक्षेत्र धनेश योग",
                category = YogaCategory.DHANA_YOGA,
                planets = listOf(lord2!!),
                houses = listOf(lord2Pos.house),
                description = "Your money lord is in its own sign or exalted: earning is something you are " +
                    "good at, not lucky in.",
                effects = "A dignified wealth lord means the money is self-made and durable — assets " +
                    "that hold their value, a family position that improves, and a genuine head " +
                    "for what things are worth. Your voice is part of the earning. The limit is " +
                    "scale rather than security: this builds soundly and rarely spectacularly.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 80.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lord2, "the wealth-building does its real work"),
                cancellationFactors = listOf(
                    "A dignified wealth lord is strong on its own terms — little needs to support it.",
                    "Speech and family standing improve alongside the money here."
                )
            ))
        }

        // 2nd lord in 11th or 11th lord in 2nd
        val lord11 = houseLords[11]
        val lord11Pos = if (lord11 != null) chart.planetPositions.find { it.planet == lord11 } else null

        if (lord2Pos?.house == 11 || lord11Pos?.house == 2) {
            yogas.add(Yoga(
                name = "Dhana-Labha Exchange Yoga",
                sanskritName = "धन-लाभ परस्पर योग",
                category = YogaCategory.DHANA_YOGA,
                planets = listOfNotNull(lord2, lord11).distinct(),
                houses = listOf(2, 11),
                description = "Your savings and income houses have traded lords, so one feeds the other " +
                    "directly.",
                effects = "Income turns into savings and savings turn into more income — a loop rather " +
                    "than a flow, which is why the growth here is steady instead of dramatic. " +
                    "Your network does real financial work for you. What it does not produce is a " +
                    "windfall; everything arrives on schedule.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 80.0,
                isAuspicious = true,
                activationPeriod = "The periods of your second and eleventh lords are when the loop turns " +
                    "fastest.",
                cancellationFactors = listOf(
                    "The two wealth houses support each other here, which is what makes it stable rather than large."
                )
            ))
        }

        return yogas
    }

    // ==================== 11TH HOUSE YOGAS ====================

    private fun evaluate11thHouseYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val planetsIn11 = chart.planetPositions.filter { it.house == 11 }
        val lord11 = houseLords[11]
        val lord11Pos = if (lord11 != null) chart.planetPositions.find { it.planet == lord11 } else null

        // Multiple planets in 11th - Labha Yoga
        if (planetsIn11.size >= 3) {
            val beneficCount = planetsIn11.count { it.planet in listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON) }
            val strength = 70.0 + beneficCount * 5 + planetsIn11.size * 2

            yogas.add(Yoga(
                name = "Bahudha Labha Yoga",
                sanskritName = "बहुधा लाभ योग",
                category = YogaCategory.DHANA_YOGA,
                planets = planetsIn11.map { it.planet },
                houses = listOf(11),
                description = "${planetsIn11.size} planets sit in your house of gains: things you want tend " +
                    "to arrive.",
                effects = "Income comes from several directions here and desires get met more often " +
                    "than not — the eleventh house is one of the few that improves steadily with " +
                    "age rather than peaking. Elder siblings and friends are part of the " +
                    "mechanism. The catch is appetite: this house grows what you want as fast as " +
                    "what you get.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceAtMost(95.0)),
                strengthPercentage = strength.coerceAtMost(95.0),
                isAuspicious = beneficCount >= planetsIn11.size / 2,
                activationPeriod = "The periods of the planets in your eleventh house all bring gains of some " +
                    "kind.",
                cancellationFactors = listOf(
                    "The eleventh house improves with time, so this reads better at fifty than at twenty.",
                    "More planets here means more income sources, not necessarily more money."
                )
            ))
        }

        // Jupiter in 11th - Guru Labha Yoga
        val jupiterIn11 = planetsIn11.find { it.planet == Planet.JUPITER }
        if (jupiterIn11 != null) {
            yogas.add(Yoga(
                name = "Guru Labha Yoga",
                sanskritName = "गुरु लाभ योग",
                category = YogaCategory.DHANA_YOGA,
                planets = listOf(Planet.JUPITER),
                houses = listOf(11),
                description = "Jupiter sits in your house of gains: you earn by knowing things and saying " +
                    "them.",
                effects = "Money arrives through teaching, advising and being trusted, and the people " +
                    "around you are noticeably more capable than average. The income is clean — " +
                    "this placement does not do shortcuts and does not need to. The limit is " +
                    "pace: Jupiter expands what is there rather than starting anything.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 80.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.JUPITER, "the earning through knowledge picks up"),
                cancellationFactors = listOf(
                    "Jupiter expands whatever the eleventh house already provides.",
                    "The income here runs through knowledge and reputation, so both need maintaining."
                )
            ))
        }

        // 11th lord strong
        if (lord11Pos != null && lord11Pos.house in listOf(1, 2, 5, 9, 10, 11)) {
            val isDignified = YogaHelpers.isExalted(lord11Pos) || YogaHelpers.isInOwnSign(lord11Pos)
            val strength = if (isDignified) 85.0 else 75.0

            yogas.add(Yoga(
                name = "Labhesha Bala Yoga",
                sanskritName = "लाभेश बल योग",
                category = YogaCategory.DHANA_YOGA,
                planets = listOf(lord11!!),
                houses = listOf(lord11Pos.house),
                description = "Your eleventh lord is well-placed, so what you aim for tends to land.",
                effects = "Income is reliable rather than spiky here, your network actually returns " +
                    "favours, and the things you wanted at thirty mostly exist by forty-five. " +
                    "Elder siblings do well. It is a slow-building pattern — the eleventh house " +
                    "rewards time more than effort.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lord11, "the gains are at their strongest"),
                cancellationFactors = listOf(
                    "A strong eleventh lord underwrites every other gain in the chart.",
                    "The returns here accumulate rather than arrive."
                )
            ))
        }

        return yogas
    }

    // ==================== PLANET WEALTH YOGAS ====================

    private fun evaluatePlanetWealthYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Mercury wealth yogas - Business acumen
        val mercuryPos = chart.planetPositions.find { it.planet == Planet.MERCURY }
        if (mercuryPos != null) {
            val isDignified = YogaHelpers.isExalted(mercuryPos) || YogaHelpers.isInOwnSign(mercuryPos)
            val inWealthHouse = mercuryPos.house in listOf(2, 10, 11)

            if (isDignified && inWealthHouse) {
                yogas.add(Yoga(
                    name = "Budha Dhana Yoga",
                    sanskritName = "बुध धन योग",
                    category = YogaCategory.DHANA_YOGA,
                    planets = listOf(Planet.MERCURY),
                    houses = listOf(mercuryPos.house),
                    description = "Mercury is dignified in a money house: you earn by being quicker than " +
                        "the other side.",
                    effects = "Trade, writing, negotiation and numbers are where the money is for you, " +
                        "and often several of them at once. You spot the margin before other " +
                        "people finish reading the page. The exposure is cleverness for its own " +
                        "sake — the structures get complicated because you enjoy them, not " +
                        "because they earn more.",
                    strength = YogaStrength.STRONG,
                    strengthPercentage = 80.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.MERCURY, "the trading and the deal-making pay"),
                    cancellationFactors = listOf(
                        "Mercury governs trade and calculation, so this works directly rather than through anything else."
                    )
                ))
            }
        }

        // Sun wealth yogas - Government/Authority income
        val sunPos = chart.planetPositions.find { it.planet == Planet.SUN }
        if (sunPos != null) {
            val lord10 = houseLords[10]
            val isSunLord10 = lord10 == Planet.SUN
            val sunIn10Or11 = sunPos.house in listOf(10, 11)

            if (isSunLord10 || (YogaHelpers.isExalted(sunPos) && sunIn10Or11)) {
                yogas.add(Yoga(
                    name = "Surya Dhana Yoga",
                    sanskritName = "सूर्य धन योग",
                    category = YogaCategory.DHANA_YOGA,
                    planets = listOf(Planet.SUN),
                    houses = listOf(sunPos.house),
                    description = "Your Sun is placed to earn through position rather than through trade.",
                    effects = "Money here comes attached to standing — government, institutions, being " +
                        "the person who signs. Your father's position often opens the first door, " +
                        "and gold and precious things recur literally. Working for yourself suits " +
                        "you. What it will not tolerate is a boss you do not respect, and that " +
                        "limits the field.",
                    strength = YogaStrength.STRONG,
                    strengthPercentage = 75.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.SUN, "the position that pays becomes available"),
                    cancellationFactors = listOf(
                        "The Sun governs authority and gold, which is why the income tracks position here.",
                        "Your father's standing is often the first rung of this."
                    )
                ))
            }
        }

        // Saturn wealth yogas - Slow steady income
        val saturnPos = chart.planetPositions.find { it.planet == Planet.SATURN }
        if (saturnPos != null) {
            val saturnIn11 = saturnPos.house == 11
            val isDignified = YogaHelpers.isExalted(saturnPos) || YogaHelpers.isInOwnSign(saturnPos)

            if (saturnIn11 || (isDignified && saturnPos.house in listOf(2, 10))) {
                yogas.add(Yoga(
                    name = "Shani Dhana Yoga",
                    sanskritName = "शनि धन योग",
                    category = YogaCategory.DHANA_YOGA,
                    planets = listOf(Planet.SATURN),
                    houses = listOf(saturnPos.house),
                    description = "Saturn is placed to build wealth the slow way: late, solid, and yours.",
                    effects = "Property, land, industry, service — this is money that arrives by " +
                        "accumulation, over decades, and does not evaporate. Older clients and " +
                        "old assets both figure. The hard part is the waiting: almost nothing in " +
                        "this pattern pays before your mid-thirties, and knowing that in advance " +
                        "is most of what makes it bearable.",
                    strength = YogaStrength.STRONG,
                    strengthPercentage = 75.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.SATURN, "the accumulated wealth finally shows, mostly after thirty-six"),
                    cancellationFactors = listOf(
                        "What Saturn builds, it keeps — the trade is entirely about timing.",
                        "Patience is the mechanism here, not the advice."
                    )
                ))
            }
        }

        return yogas
    }

    // ==================== HIDDEN WEALTH YOGAS ====================

    private fun evaluateHiddenWealthYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val lord8 = houseLords[8]
        val lord8Pos = if (lord8 != null) chart.planetPositions.find { it.planet == lord8 } else null

        // 8th lord well-placed - Inheritance/Hidden wealth
        if (lord8Pos != null && lord8Pos.house in listOf(1, 2, 5, 9, 11)) {
            val isDignified = YogaHelpers.isExalted(lord8Pos) || YogaHelpers.isInOwnSign(lord8Pos)
            val strength = if (isDignified) 80.0 else 70.0

            yogas.add(Yoga(
                name = "Ashtamesh Dhana Yoga",
                sanskritName = "अष्टमेश धन योग",
                category = YogaCategory.DHANA_YOGA,
                planets = listOf(lord8!!),
                houses = listOf(lord8Pos.house),
                description = "Your eighth lord is well-placed: money arrives from directions you did not " +
                    "plan for.",
                effects = "Inheritance, insurance, your partner's family, a windfall out of nowhere — " +
                    "the eighth house pays without warning and usually in lumps. Research and " +
                    "anything hidden also earn here. The thing to manage is the gap between " +
                    "lumps, because this pattern does not produce a monthly income.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lord8, "the unexpected money is most likely to arrive"),
                cancellationFactors = listOf(
                    "The eighth house governs inheritance, so paperwork is worth keeping in order.",
                    "The money here is sudden rather than steady — plan around the gaps."
                )
            ))
        }

        // Planets in 8th house aspected by benefics
        val planetsIn8 = chart.planetPositions.filter { it.house == 8 }
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }

        for (planetIn8 in planetsIn8) {
            val jupiterAspects = jupiterPos?.let { YogaHelpers.isAspecting(it, planetIn8) } == true

            if (jupiterAspects) {
                yogas.add(Yoga(
                    name = "Guptha Dhana Yoga",
                    sanskritName = "गुप्त धन योग",
                    category = YogaCategory.DHANA_YOGA,
                    planets = listOf(planetIn8.planet, Planet.JUPITER),
                    houses = listOf(8, jupiterPos?.house ?: 0).filter { it > 0 },
                    description = "A planet in your eighth house has Jupiter watching it, so hidden money " +
                        "surfaces safely.",
                    effects = "Jupiter's protection over the eighth house is what turns inheritance, " +
                        "insurance and legacy matters from disputes into transfers — they resolve " +
                        "in your favour more often than they should. Research and specialist " +
                        "knowledge also pay here. It is quiet money that arrives once, properly, " +
                        "rather than steadily.",
                    strength = YogaStrength.MODERATE,
                    strengthPercentage = 70.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(planetIn8.planet, Planet.JUPITER, "the hidden money surfaces"),
                    cancellationFactors = listOf(
                        "Jupiter protects eighth-house matters, which is why these resolve rather than drag.",
                        "Hidden assets reveal themselves favourably here — the paperwork still has to exist."
                    )
                ))
            }
        }

        // Rahu in 2nd or 11th - Unconventional wealth
        val rahuPos = chart.planetPositions.find { it.planet == Planet.RAHU }
        if (rahuPos != null && rahuPos.house in listOf(2, 11)) {
            val jupiterAspect = jupiterPos?.let { YogaHelpers.isAspecting(it, rahuPos) } == true
            val strength = if (jupiterAspect) 75.0 else 60.0

            yogas.add(Yoga(
                name = "Rahu Dhana Yoga",
                sanskritName = "राहु धन योग",
                category = YogaCategory.DHANA_YOGA,
                planets = listOfNotNull(Planet.RAHU, if (jupiterAspect) Planet.JUPITER else null),
                houses = listOf(rahuPos.house),
                description = "Rahu sits in one of your money houses${if (jupiterAspect) " with Jupiter watching it" else ""}: " +
                    "the income is unorthodox.",
                effects = "Money here comes from directions other people have not got to yet — " +
                    "technology, foreign markets, speculation, anything where being early is the " +
                    "whole advantage. It arrives suddenly and it can leave the same way. ${if (jupiterAspect) "Jupiter watching it supplies the judgement this needs, which is the difference between a fortune and a story." else "Without Jupiter involved, the appetite outruns the judgement — that is the one thing to fix."}",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = jupiterAspect,
                activationPeriod = YogaVoice.window(Planet.RAHU, "the unconventional money is available"),
                cancellationFactors = listOf(
                    if (jupiterAspect) "Jupiter watching Rahu is what keeps the ambition from becoming the problem."
                    else "Jupiter's aspect is what this is missing — without it, size the bets so a wrong one does not end you.",
                    "Foreign and technology income is the usual shape this takes."
                )
            ))
        }

        return yogas
    }

    // ==================== BUSINESS YOGAS ====================

    private fun evaluateBusinessYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val lord3 = houseLords[3]  // Enterprise, courage
        val lord7 = houseLords[7]  // Partnerships, business
        val lord10 = houseLords[10] // Career

        val lord3Pos = if (lord3 != null) chart.planetPositions.find { it.planet == lord3 } else null
        val lord7Pos = if (lord7 != null) chart.planetPositions.find { it.planet == lord7 } else null
        val lord10Pos = if (lord10 != null) chart.planetPositions.find { it.planet == lord10 } else null

        // 3rd and 10th lord connection - Enterprise success
        if (lord3Pos != null && lord10Pos != null) {
            val connected = YogaHelpers.areConjunct(lord3Pos, lord10Pos) ||
                    YogaHelpers.isAspecting(lord3Pos, lord10Pos)

            if (connected) {
                yogas.add(Yoga(
                    name = "Parakrama Karma Yoga",
                    sanskritName = "पराक्रम कर्म योग",
                    category = YogaCategory.DHANA_YOGA,
                    planets = listOfNotNull(lord3, lord10).distinct(),
                    houses = listOf(lord3Pos.house, lord10Pos.house).distinct(),
                    description = "Your third and tenth lords are linked: you built the career yourself, " +
                        "out of nerve.",
                    effects = "This is the self-employment pattern — the work exists because you " +
                        "started it, and communication, media or writing is usually how. Siblings " +
                        "and near-peers often end up in it with you. What it does not give is the " +
                        "security of someone else's payroll, and you will not take it anyway.",
                    strength = YogaStrength.STRONG,
                    strengthPercentage = 75.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lord3!!, lord10!!, "the venture you started starts paying"),
                    cancellationFactors = listOf(
                        "Courage feeds the career directly here, which is why working for yourself suits it."
                    )
                ))
            }
        }

        // 7th lord well-placed - Partnership business
        if (lord7Pos != null && lord7Pos.house in listOf(1, 2, 5, 9, 10, 11)) {
            yogas.add(Yoga(
                name = "Vyapara Yoga",
                sanskritName = "व्यापार योग",
                category = YogaCategory.DHANA_YOGA,
                planets = listOf(lord7!!),
                houses = listOf(lord7Pos.house),
                description = "Your seventh lord is well-placed: the money comes through other people.",
                effects = "Partnerships, clients, contracts and trade are the mechanism — you are good " +
                    "in the room and the agreements hold. Your spouse often supports the business " +
                    "directly. The exposure is dependency: almost nothing in this pattern earns " +
                    "without a counterparty.",
                strength = YogaStrength.MODERATE,
                strengthPercentage = 70.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lord7, "the partnerships and contracts pay off"),
                cancellationFactors = listOf(
                    "The seventh house governs partnership and trade, so public dealings genuinely favour you.",
                    "This earns through other people, which is both the strength and the risk."
                )
            ))
        }

        // Mercury + Saturn combination - Business discipline
        val mercuryPos = chart.planetPositions.find { it.planet == Planet.MERCURY }
        val saturnPos = chart.planetPositions.find { it.planet == Planet.SATURN }

        if (mercuryPos != null && saturnPos != null && YogaHelpers.areConjunct(mercuryPos, saturnPos)) {
            val inGoodHouse = mercuryPos.house in listOf(2, 3, 6, 10, 11)
            val strength = if (inGoodHouse) 75.0 else 60.0

            yogas.add(Yoga(
                name = "Budha-Shani Vyapara Yoga",
                sanskritName = "बुध-शनि व्यापार योग",
                category = YogaCategory.DHANA_YOGA,
                planets = listOf(Planet.MERCURY, Planet.SATURN),
                houses = listOf(mercuryPos.house),
                description = "Mercury sits with Saturn: you are the one who reads the contract before " +
                    "signing it.",
                effects = "Systems, accounts, long-term planning and detail are where you are " +
                    "strongest, and businesses built this way survive longer than faster ones. " +
                    "Service work suits you. The cost is speed — you will be thorough past the " +
                    "point where thoroughness was the deciding factor, and lose the deal to " +
                    "someone less careful.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = inGoodHouse,
                activationPeriod = YogaVoice.window(Planet.MERCURY, Planet.SATURN, "the structure you built starts carrying weight"),
                cancellationFactors = listOf(
                    "Intellect plus discipline is a genuinely durable commercial combination.",
                    "Slow and thorough — the risk is being outrun rather than being wrong."
                )
            ))
        }

        return yogas
    }

    // ==================== PROPERTY YOGAS ====================

    private fun evaluatePropertyYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val lord4 = houseLords[4]
        val lord4Pos = if (lord4 != null) chart.planetPositions.find { it.planet == lord4 } else null
        val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }

        // 4th lord well-placed - Property yoga
        if (lord4Pos != null && lord4Pos.house in listOf(1, 2, 4, 5, 9, 10, 11)) {
            val isDignified = YogaHelpers.isExalted(lord4Pos) || YogaHelpers.isInOwnSign(lord4Pos)
            val strength = if (isDignified) 85.0 else 75.0

            yogas.add(Yoga(
                name = "Bhumi Yoga",
                sanskritName = "भूमि योग",
                category = YogaCategory.DHANA_YOGA,
                planets = listOf(lord4!!),
                houses = listOf(lord4Pos.house),
                description = "Your fourth lord is well-placed, so land and a home you own are part of the " +
                    "plan.",
                effects = "Property is where your money settles here — houses, land, vehicles, " +
                    "sometimes agriculture or what is under the ground. Your mother's side often " +
                    "contributes. The home itself is genuinely comfortable. What this pattern " +
                    "does not do is liquidity: the wealth is real and slow to convert.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lord4, "the property actually gets bought"),
                cancellationFactors = listOf(
                    "The fourth house governs property and land, so this reads literally more often than not."
                )
            ))
        }

        // Mars in 4th - Property through effort
        if (marsPos?.house == 4) {
            val isDignified = YogaHelpers.isExalted(marsPos) || YogaHelpers.isInOwnSign(marsPos)
            val strength = if (isDignified) 80.0 else 65.0

            yogas.add(Yoga(
                name = "Kuja Bhumi Yoga",
                sanskritName = "कुज भूमि योग",
                category = YogaCategory.DHANA_YOGA,
                planets = listOf(Planet.MARS),
                houses = listOf(4),
                description = "Mars sits in your house of home: you get the property by taking it.",
                effects = "Land comes to you through competition rather than inheritance — an auction " +
                    "won, a dispute settled your way, something built rather than bought. " +
                    "Construction and machinery recur. There will be arguments over property in " +
                    "this life, and you tend to win them; the question is what they cost while " +
                    "they run.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = isDignified,
                activationPeriod = YogaVoice.window(Planet.MARS, "the property fight happens, and usually goes your way"),
                cancellationFactors = listOf(
                    "Mars gives property through effort rather than gift.",
                    "Expect disputes and expect to win them — budget for the interim."
                )
            ))
        }

        // 4th and 10th connection - Property and career linked
        val lord10 = houseLords[10]
        val lord10Pos = if (lord10 != null) chart.planetPositions.find { it.planet == lord10 } else null

        if (lord4Pos != null && lord10Pos != null) {
            val exchange = lord4Pos.house == 10 && lord10Pos.house == 4
            val conjunct = YogaHelpers.areConjunct(lord4Pos, lord10Pos)

            if (exchange || conjunct) {
                yogas.add(Yoga(
                    name = "Griha-Karma Yoga",
                    sanskritName = "गृह-कर्म योग",
                    category = YogaCategory.DHANA_YOGA,
                    planets = listOfNotNull(lord4, lord10).distinct(),
                    houses = listOf(4, 10),
                    description = "Your home and career lords are joined: where you live and what you do " +
                        "are the same question.",
                    effects = "This is the pattern behind working from home, family businesses, owning " +
                        "your premises, and careers in property itself. It removes the wall " +
                        "between the two, which is efficient right up until one goes badly and " +
                        "takes the other with it. Keeping a genuine boundary is the one piece of " +
                        "maintenance this needs.",
                    strength = YogaStrength.STRONG,
                    strengthPercentage = 80.0,
                    isAuspicious = true,
                    activationPeriod = "The periods of your fourth and tenth lords are when home and career move " +
                        "together.",
                    cancellationFactors = listOf(
                        "Home and career are structurally linked here — a real estate profession is a common form.",
                        "No separation between the two means no firebreak either."
                    )
                ))
            }
        }

        return yogas
    }

    // ==================== MULTIPLE INCOME YOGAS ====================

    private fun evaluateMultipleIncomeYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Count planets in income houses (2, 6, 10, 11)
        val incomeHouses = listOf(2, 6, 10, 11)
        val planetsInIncomeHouses = chart.planetPositions.filter { it.house in incomeHouses }

        if (planetsInIncomeHouses.size >= 5) {
            val beneficCount = planetsInIncomeHouses.count {
                it.planet in listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)
            }
            val strength = 70.0 + beneficCount * 3 + planetsInIncomeHouses.size * 2

            yogas.add(Yoga(
                name = "Bahu Artha Yoga",
                sanskritName = "बहु अर्थ योग",
                category = YogaCategory.DHANA_YOGA,
                planets = planetsInIncomeHouses.map { it.planet },
                houses = incomeHouses,
                description = "${planetsInIncomeHouses.size} planets sit in your earning houses: income " +
                    "comes from several places at once.",
                effects = "Service, business and gains all active at the same time means the money is " +
                    "diversified without you having planned it — no single loss takes out the " +
                    "whole picture. That is the definition of financial security in a chart. The " +
                    "cost is focus: several earning lines each get a fraction of your attention.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceAtMost(95.0)),
                strengthPercentage = strength.coerceAtMost(95.0),
                isAuspicious = true,
                activationPeriod = YogaVoice.alwaysOn("several earning houses stay active throughout, varying in which one leads"),
                cancellationFactors = listOf(
                    "Security here comes from spread rather than from size."
                )
            ))
        }

        // 2nd, 9th, 11th lords all strong
        val lord2 = houseLords[2]
        val lord9 = houseLords[9]
        val lord11 = houseLords[11]

        val lord2Pos = if (lord2 != null) chart.planetPositions.find { it.planet == lord2 } else null
        val lord9Pos = if (lord9 != null) chart.planetPositions.find { it.planet == lord9 } else null
        val lord11Pos = if (lord11 != null) chart.planetPositions.find { it.planet == lord11 } else null

        val allThreeStrong = lord2Pos != null && lord9Pos != null && lord11Pos != null &&
                lord2Pos.house in listOf(1, 2, 4, 5, 9, 10, 11) &&
                lord9Pos.house in listOf(1, 4, 5, 7, 9, 10) &&
                lord11Pos.house in listOf(1, 2, 5, 9, 10, 11)

        if (allThreeStrong) {
            yogas.add(Yoga(
                name = "Tridha Dhana Yoga",
                sanskritName = "त्रिधा धन योग",
                category = YogaCategory.DHANA_YOGA,
                planets = listOfNotNull(lord2, lord9, lord11).distinct(),
                houses = listOf(lord2Pos!!.house, lord9Pos!!.house, lord11Pos!!.house).distinct(),
                description = "Your savings, fortune and income lords are all well-placed — three kinds of " +
                    "money at once.",
                effects = "What you keep, what comes to you, and what you gain are all independently " +
                    "supported, which is rarer than any one of them being strong. Money arrives " +
                    "as accumulation, as fortune, and as fulfilled ambition in different decades. " +
                    "The only real risk is assuming it was always going to be this way.",
                strength = YogaStrength.VERY_STRONG,
                strengthPercentage = 85.0,
                isAuspicious = true,
                activationPeriod = "Each of the three lords brings a different kind of money in its own period.",
                cancellationFactors = listOf(
                    "Three separate wealth indicators strong at once is a comprehensive rather than a narrow blessing."
                )
            ))
        }

        return yogas
    }

    // ==================== RARE WEALTH YOGAS ====================

    private fun evaluateRareWealthYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>,
        ascendantSign: ZodiacSign
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Mahalakshmi Yoga - Venus exalted/own sign aspected by Jupiter
        val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }

        if (venusPos != null && jupiterPos != null) {
            val venusStrong = YogaHelpers.isExalted(venusPos) || YogaHelpers.isInOwnSign(venusPos)
            val jupiterAspects = YogaHelpers.isAspecting(jupiterPos, venusPos)

            if (venusStrong && jupiterAspects) {
                yogas.add(Yoga(
                    name = "Mahalakshmi Yoga",
                    sanskritName = "महालक्ष्मी योग",
                    category = YogaCategory.DHANA_YOGA,
                    planets = listOf(Planet.VENUS, Planet.JUPITER),
                    houses = listOf(venusPos.house, jupiterPos.house),
                    description = "Venus is dignified with Jupiter watching it — the strongest wealth " +
                        "pairing in the classical list.",
                    effects = "Taste and judgement in the same place is what produces large, lasting " +
                        "money: beautiful things that hold value, a partner who improves your " +
                        "position, and a creative or aesthetic line that pays properly. It is " +
                        "rare. What it asks is that the money keeps being spent on something " +
                        "other than itself.",
                    strength = YogaStrength.EXTREMELY_STRONG,
                    strengthPercentage = 95.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.VENUS, Planet.JUPITER, "the wealth reaches its peak"),
                    cancellationFactors = listOf(
                        "Venus dignified plus Jupiter's blessing is a rare and powerful combination — little offsets it."
                    )
                ))
            }
        }

        // Chandika Yoga - Moon exalted in 10th
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        if (moonPos != null && moonPos.house == 10 && YogaHelpers.isExalted(moonPos)) {
            yogas.add(Yoga(
                name = "Chandika Yoga",
                sanskritName = "चण्डिका योग",
                category = YogaCategory.DHANA_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(10),
                description = "Your Moon is exalted at the top of your chart: the public actually likes " +
                    "you.",
                effects = "This is mass appeal as a financial asset — people respond to you, and the " +
                    "work that pays is the work where being cared for matters. Food, hospitality, " +
                    "health and anything nurturing recur literally. The exposure is that " +
                    "everything you feel is visible, so a bad stretch is a public one.",
                strength = YogaStrength.VERY_STRONG,
                strengthPercentage = 90.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MOON, "the public recognition and the income from it arrive"),
                cancellationFactors = listOf(
                    "An exalted Moon at the top of the chart is as strong as public appeal gets.",
                    "It is also entirely public — there is no private version of this."
                )
            ))
        }

        // Kubera Yoga - Mercury, Jupiter, Venus in kendras
        val mercuryPos = chart.planetPositions.find { it.planet == Planet.MERCURY }
        val kendras = listOf(1, 4, 7, 10)

        val mercuryInKendra = mercuryPos?.house in kendras
        val jupiterInKendra = jupiterPos?.house in kendras
        val venusInKendra = venusPos?.house in kendras

        if (mercuryInKendra && jupiterInKendra && venusInKendra) {
            yogas.add(Yoga(
                name = "Kubera Yoga",
                sanskritName = "कुबेर योग",
                category = YogaCategory.DHANA_YOGA,
                planets = listOf(Planet.MERCURY, Planet.JUPITER, Planet.VENUS),
                houses = listOfNotNull(mercuryPos?.house, jupiterPos?.house, venusPos?.house).distinct(),
                description = "Mercury, Jupiter and Venus all hold corners of your chart — the treasurer's " +
                    "configuration.",
                effects = "Calculation, judgement and taste each holding a structural house is an " +
                    "unusual amount of the right kind of intelligence: this is the chart of " +
                    "someone who ends up looking after money, their own or other people's. " +
                    "Commerce and beauty combine here rather than competing. It is genuinely " +
                    "rare, and it rewards being aimed at something specific.",
                strength = YogaStrength.EXTREMELY_STRONG,
                strengthPercentage = 95.0,
                isAuspicious = true,
                activationPeriod = "All three of these planets' periods bring money, each in its own way.",
                cancellationFactors = listOf(
                    "Three benefics holding the corners is rare and powerful — check each for dignity to read the strength."
                )
            ))
        }

        // Indu Lagna based wealth - If 9th from Moon lord is strong
        if (moonPos != null) {
            val ninthFromMoon = ((moonPos.house - 1 + 8) % 12) + 1
            val ninthFromMoonSign = ZodiacSign.entries[(ZodiacSign.fromLongitude(moonPos.longitude).ordinal + 8) % 12]
            val lordOfNinthFromMoon = YogaHelpers.getSignLord(ninthFromMoonSign)
            val lordPos = chart.planetPositions.find { it.planet == lordOfNinthFromMoon }

            if (lordPos != null && (YogaHelpers.isExalted(lordPos) || YogaHelpers.isInOwnSign(lordPos))) {
                yogas.add(Yoga(
                    name = "Indu Lagna Dhana Yoga",
                    sanskritName = "इन्दु लग्न धन योग",
                    category = YogaCategory.DHANA_YOGA,
                    planets = listOf(Planet.MOON, lordOfNinthFromMoon),
                    houses = listOf(moonPos.house, lordPos.house),
                    description = "The ninth lord counted from your Moon is dignified — the wealth " +
                        "ascendant is strong.",
                    effects = "Indu Lagna is the point classical texts read family and inherited wealth " +
                        "from, and a strong one means money that predates you: your mother's " +
                        "side, an intuition about prosperity, and a tendency to be right about " +
                        "money without being able to explain why. It is the least effortful of " +
                        "the wealth patterns and the least controllable.",
                    strength = YogaStrength.STRONG,
                    strengthPercentage = 80.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.MOON, lordOfNinthFromMoon, "the family money and the good instincts both come forward"),
                    cancellationFactors = listOf(
                        "Indu Lagna is a specialised wealth indicator — read it alongside the ordinary money houses, not instead of them.",
                        "Family wealth is the usual shape this takes."
                    )
                ))
            }
        }

        return yogas
    }
}
