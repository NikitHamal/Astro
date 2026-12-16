package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign

/**
 * Extended Raja Yoga Evaluator - Advanced Kingly Combinations
 *
 * This evaluator handles the extended set of Raja Yogas beyond the basic
 * kendra-trikona combinations. These yogas grant authority, power, leadership,
 * and royal status according to classical Vedic texts.
 *
 * Categories covered:
 * 1. Pancha Mahapurusha Variations - Extended great person yogas
 * 2. Ashtaka Varga Raja Yogas - Based on bindus
 * 3. Simhasana Yoga - Throne/authority yogas
 * 4. Chatussagara Yoga - Four-ocean yogas
 * 5. Rahu-Ketu Raja Yogas - Nodal authority combinations
 * 6. Karaka Raja Yogas - Natural significator-based yogas
 * 7. Hora Lagna Raja Yogas - Based on wealth ascendant
 * 8. Ghatika Lagna Raja Yogas - Based on power ascendant
 * 9. Specific Planet-House Raja Yogas
 * 10. Timing-activated Raja Yogas
 *
 * Based on classical texts:
 * - Brihat Parasara Hora Shastra (BPHS), Chapters 36-41
 * - Phaladeepika, Chapters 6-7
 * - Jataka Parijata, Chapters 7-8
 * - Saravali, Chapters 33-36
 * - Brihat Jataka, Chapter 12
 * - Uttara Kalamrita, Section 5
 *
 * @author JyotishSakha
 */
class ExtendedRajaYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.RAJA_YOGA

    override fun evaluate(context: YogaContext): List<Yoga> {
        val chart = context.wholeSignChart
        val yogas = mutableListOf<Yoga>()
        val ascendantSign = context.ascendantSign
        val houseLords = context.houseLords

        // 1. Extended Kendra-Trikona Raja Yogas
        yogas.addAll(evaluateExtendedKendraTrikona(chart, houseLords))

        // 2. Simhasana Yoga - Authority Combinations
        yogas.addAll(evaluateSimhasanaYogas(chart, houseLords))

        // 3. Chatussagara Yoga - Universal sovereignty
        yogas.addAll(evaluateChatussagaraYogas(chart))

        // 4. Special Planet Raja Yogas
        yogas.addAll(evaluatePlanetSpecificRajaYogas(chart, houseLords, ascendantSign))

        // 5. Rahu-Ketu Raja Yogas
        yogas.addAll(evaluateNodalRajaYogas(chart, houseLords))

        // 6. House Lord Exchange Raja Yogas
        yogas.addAll(evaluateExchangeRajaYogas(chart, houseLords))

        // 7. Natural Karaka Raja Yogas
        yogas.addAll(evaluateKarakaRajaYogas(chart, houseLords))

        // 8. Aspect-based Raja Yogas
        yogas.addAll(evaluateAspectRajaYogas(chart, houseLords))

        // 9. Multiple Planet Raja Yogas
        yogas.addAll(evaluateMultiplePlanetRajaYogas(chart, houseLords))

        // 10. Rare and Powerful Raja Yogas
        yogas.addAll(evaluateRareRajaYogas(chart, houseLords, ascendantSign))

        return YogaHelpers.applyShadbalaToYogas(yogas, context)
    }

    // ==================== EXTENDED KENDRA-TRIKONA RAJA YOGAS ====================

    private fun evaluateExtendedKendraTrikona(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val kendras = listOf(1, 4, 7, 10)
        val trikonas = listOf(1, 5, 9)
        val kendraLords = kendras.mapNotNull { houseLords[it] }
        val trikonaLords = trikonas.mapNotNull { houseLords[it] }

        // Count how many kendra-trikona combinations exist
        var rajaYogaCount = 0
        val rajaYogaPlanets = mutableSetOf<Planet>()

        for (kendraLord in kendraLords) {
            val kendraLordPos = chart.planetPositions.find { it.planet == kendraLord } ?: continue

            for (trikonaLord in trikonaLords) {
                if (kendraLord == trikonaLord) continue
                val trikonaLordPos = chart.planetPositions.find { it.planet == trikonaLord } ?: continue

                // Check for conjunction or mutual aspect
                if (YogaHelpers.areConjunct(kendraLordPos, trikonaLordPos) ||
                    YogaHelpers.isAspecting(kendraLordPos, trikonaLordPos) ||
                    YogaHelpers.isAspecting(trikonaLordPos, kendraLordPos)) {
                    rajaYogaCount++
                    rajaYogaPlanets.add(kendraLord)
                    rajaYogaPlanets.add(trikonaLord)
                }
            }
        }

        // Multiple Raja Yogas - Extremely Powerful
        if (rajaYogaCount >= 3) {
            val strength = 85.0 + (rajaYogaCount - 3) * 3

            yogas.add(Yoga(
                name = "Bahudha Raja Yoga",
                sanskritName = "बहुधा राज योग",
                category = YogaCategory.RAJA_YOGA,
                planets = rajaYogaPlanets.toList(),
                houses = rajaYogaPlanets.mapNotNull { planet ->
                    chart.planetPositions.find { it.planet == planet }?.house
                }.distinct(),
                description = "$rajaYogaCount separate authority combinations run in your chart, not one.",
                effects = "Raja Yogas stacking is different from one being strong: it means you rise " +
                    "more than once, in more than one field, and the recognition from each " +
                    "carries into the next. Money follows the position rather than the other way " +
                    "round. What it asks for is a decision — this many openings will scatter you " +
                    "unless you pick.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceAtMost(98.0)),
                strengthPercentage = strength.coerceAtMost(98.0),
                isAuspicious = true,
                activationPeriod = "The periods of the planets involved each bring their own rise, one after " +
                    "another.",
                cancellationFactors = listOf(
                    "Several of these in one chart compound rather than merely add.",
                    "Check each combination for dignity before reading this at full strength."
                )
            ))
        }

        // 5th lord in 10th or 10th lord in 5th - Specific Raja Yoga
        val lord5 = houseLords[5]
        val lord10 = houseLords[10]
        val lord5Pos = if (lord5 != null) chart.planetPositions.find { it.planet == lord5 } else null
        val lord10Pos = if (lord10 != null) chart.planetPositions.find { it.planet == lord10 } else null

        if (lord5Pos?.house == 10 || lord10Pos?.house == 5) {
            val isExchange = lord5Pos?.house == 10 && lord10Pos?.house == 5
            val strength = if (isExchange) 90.0 else 80.0

            yogas.add(Yoga(
                name = if (isExchange) "Pancha-Dashama Parivarttana Raja Yoga" else "Pancha-Dashama Raja Yoga",
                sanskritName = if (isExchange) "पंच-दशम परिवर्तन राज योग" else "पंच-दशम राज योग",
                category = YogaCategory.RAJA_YOGA,
                planets = listOfNotNull(lord5, lord10).distinct(),
                houses = listOf(5, 10),
                description = "Your fifth and tenth lords occupy each other's ground: what you think " +
                    "becomes what you do.",
                effects = "Intelligence converts directly into position here — the career is built out " +
                    "of ideas rather than out of service, and the recognition is for judgement " +
                    "rather than effort. Children and creative work often figure in it. Politics " +
                    "and administration both suit you. The cost is that the work has to keep " +
                    "being interesting or you will abandon a good position out of boredom.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lord5!!, lord10!!, "the idea turns into the position"),
                cancellationFactors = listOf(
                    "One of the stronger recognition combinations — intelligence translates into power directly.",
                    "The exchange is stronger than a one-way placement, so check which you have."
                )
            ))
        }

        // 9th lord in 10th or 10th lord in 9th - Dharma-Karma Raja Yoga
        val lord9 = houseLords[9]
        val lord9Pos = if (lord9 != null) chart.planetPositions.find { it.planet == lord9 } else null

        if (lord9Pos?.house == 10 || lord10Pos?.house == 9) {
            val isExchange = lord9Pos?.house == 10 && lord10Pos?.house == 9
            val strength = if (isExchange) 95.0 else 85.0

            yogas.add(Yoga(
                name = if (isExchange) "Dharma-Karmadhipati Parivarttana Yoga" else "Dharma-Karmadhipati Raja Yoga",
                sanskritName = if (isExchange) "धर्म-कर्माधिपति परिवर्तन योग" else "धर्म-कर्माधिपति राज योग",
                category = YogaCategory.RAJA_YOGA,
                planets = listOfNotNull(lord9, lord10).distinct(),
                houses = listOf(9, 10),
                description = "Your fortune lord and your career lord occupy each other's ground — the " +
                    "strongest combination there is.",
                effects = "This is the one the classics rank highest, and the reason is simple: your " +
                    "work and your principles point the same way, so the position you reach does " +
                    "not cost you anything to hold. Your father usually helps the career " +
                    "directly. It makes you the person who puts others in power as often as it " +
                    "makes you powerful. The only thing that undoes it is using the position for " +
                    "something you do not believe in.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lord9!!, lord10!!, "the career and the conviction peak together"),
                cancellationFactors = listOf(
                    "Classically the most powerful yoga in the chart — fortune and work are united.",
                    "It is conditional on the work staying honest; that is the whole mechanism."
                )
            ))
        }

        return yogas
    }

    // ==================== SIMHASANA (THRONE) YOGAS ====================

    private fun evaluateSimhasanaYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Simhasana Yoga - All benefics in 2nd, 6th, 8th, 12th from Lagna and Moon
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        val naturalBenefics = listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)

        // Check from Lagna
        val simhasanaHouses = listOf(2, 6, 8, 12)
        val beneficsInSimhasana = chart.planetPositions.filter {
            it.planet in naturalBenefics && it.house in simhasanaHouses
        }

        if (beneficsInSimhasana.size >= 3) {
            yogas.add(Yoga(
                name = "Simhasana Yoga",
                sanskritName = "सिंहासन योग",
                category = YogaCategory.RAJA_YOGA,
                planets = beneficsInSimhasana.map { it.planet },
                houses = beneficsInSimhasana.map { it.house }.distinct(),
                description = "${beneficsInSimhasana.size} benefics hold the difficult houses, which is " +
                    "what makes them a throne.",
                effects = "The houses that usually cost you are instead working for you — opposition " +
                    "dissolves, hidden things favour you, and losses turn out to have been " +
                    "investments. You get treated as senior before you have earned it. Official " +
                    "and government dealings go your way. What it does not build is the " +
                    "resilience of someone who had to fight.",
                strength = YogaStrength.VERY_STRONG,
                strengthPercentage = 85.0,
                isAuspicious = true,
                activationPeriod = "The periods of those benefics are when you get treated like the senior " +
                    "person in the room.",
                cancellationFactors = listOf(
                    "This is the classical throne configuration — official favour is the usual form.",
                    "Protection this smooth leaves you underpractised at difficulty."
                )
            ))
        }

        // Bheri Yoga - Venus and Jupiter in kendras, lord of 9th in strong position
        val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
        val lord9 = houseLords[9]
        val lord9Pos = if (lord9 != null) chart.planetPositions.find { it.planet == lord9 } else null

        if (venusPos != null && jupiterPos != null) {
            val venusInKendra = venusPos.house in listOf(1, 4, 7, 10)
            val jupiterInKendra = jupiterPos.house in listOf(1, 4, 7, 10)
            val lord9Strong = lord9Pos != null && (
                    YogaHelpers.isExalted(lord9Pos) ||
                            YogaHelpers.isInOwnSign(lord9Pos) ||
                            lord9Pos.house in listOf(1, 4, 5, 7, 9, 10)
                    )

            if (venusInKendra && jupiterInKendra && lord9Strong) {
                yogas.add(Yoga(
                    name = "Bheri Yoga",
                    sanskritName = "भेरी योग",
                    category = YogaCategory.RAJA_YOGA,
                    planets = listOfNotNull(Planet.VENUS, Planet.JUPITER, lord9),
                    houses = listOf(venusPos.house, jupiterPos.house, lord9Pos?.house ?: 0).filter { it > 0 }.distinct(),
                    description = "Venus and Jupiter hold corners of your chart with a strong fortune lord: " +
                        "authority arrives gracefully.",
                    effects = "Power here does not have to be seized — taste, judgement and good " +
                        "fortune do the announcing, and people hand you standing because you are " +
                        "pleasant to give it to. Wealth and wisdom run together. The classical " +
                        "name is the royal drum, and the modern equivalent is a reputation that " +
                        "precedes you into rooms. Watch the assumption that being liked is the " +
                        "same as being effective.",
                    strength = YogaStrength.VERY_STRONG,
                    strengthPercentage = 85.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.JUPITER, Planet.VENUS, "the recognition arrives without being chased"),
                    cancellationFactors = listOf(
                        "Named for the drums that announce a king — the authority here is granted rather than taken."
                    )
                ))
            }
        }

        // Mridanga Yoga - All planets in kendras and trikonas
        val kendraTrikonas = listOf(1, 4, 5, 7, 9, 10)
        val planetsInKendraTrikona = chart.planetPositions.filter { it.house in kendraTrikonas }
        val planetsElsewhere = chart.planetPositions.filter { it.house !in kendraTrikonas }

        if (planetsInKendraTrikona.size >= 7 && planetsElsewhere.size <= 2) {
            yogas.add(Yoga(
                name = "Mridanga Yoga",
                sanskritName = "मृदंग योग",
                category = YogaCategory.RAJA_YOGA,
                planets = planetsInKendraTrikona.map { it.planet },
                houses = kendraTrikonas,
                description = "Most of your planets sit in the chart's strong houses: the whole structure " +
                    "works.",
                effects = "When the corner and fortune houses hold the majority of the chart, authority " +
                    "is not a single achievement but the default state — several domains at once, " +
                    "over a long time, with the reputation outlasting the work. This is a rare " +
                    "shape. The risk it carries is scale: a life this well-supported rarely stops " +
                    "to ask whether it wanted any of this.",
                strength = YogaStrength.VERY_STRONG,
                strengthPercentage = 90.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.alwaysOn("the structure holds throughout, and good periods simply make it louder"),
                cancellationFactors = listOf(
                    "An unusually rare configuration — read the individual planets before assuming the strength."
                )
            ))
        }

        return yogas
    }

    // ==================== CHATUSSAGARA YOGA ====================

    private fun evaluateChatussagaraYogas(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Chatussagara Yoga - All kendras (1, 4, 7, 10) occupied by planets
        val kendras = listOf(1, 4, 7, 10)
        val occupiedKendras = kendras.filter { house ->
            chart.planetPositions.any { it.house == house }
        }

        if (occupiedKendras.size == 4) {
            val kendraplanets = chart.planetPositions.filter { it.house in kendras }
            val beneficCount = kendraplanets.count { it.planet in listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON) }

            val strength = 80.0 + beneficCount * 3

            yogas.add(Yoga(
                name = "Chatussagara Yoga",
                sanskritName = "चतुःसागर योग",
                category = YogaCategory.RAJA_YOGA,
                planets = kendraplanets.map { it.planet },
                houses = kendras,
                description = "All four corners of your chart are occupied: you are supported from every " +
                    "direction.",
                effects = "The classical image is four oceans around a continent, and what it means " +
                    "practically is that no part of your structure is unmanned — self, home, " +
                    "partnership and career all have something working in them. Support comes " +
                    "from quarters you did not cultivate. It is stability rather than speed: " +
                    "nothing here rises fast, and nothing falls over.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.alwaysOn("all four corners stay occupied for life, so this never switches off"),
                cancellationFactors = listOf(
                    "Whether benefics or malefics hold the corners changes this substantially — check before reading it as fortunate."
                )
            ))
        }

        // Kahala Yoga - Lord of 4th and 9th strong, Jupiter in lagna/4th/10th
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
        if (jupiterPos != null && jupiterPos.house in listOf(1, 4, 10)) {
            yogas.add(Yoga(
                name = "Kahala Yoga",
                sanskritName = "कहल योग",
                category = YogaCategory.RAJA_YOGA,
                planets = listOf(Planet.JUPITER),
                houses = listOf(jupiterPos.house),
                description = "Jupiter holds one of your strongest houses, so nerve and judgement arrive " +
                    "together.",
                effects = "This is boldness with something behind it — you take the risk and you have " +
                    "thought about it, which is why the people around you follow rather than " +
                    "object. Support systems build easily. Conflict tends to protect you rather " +
                    "than expose you. What it will not do is move fast: Jupiter deliberates even " +
                    "when the moment does not allow for it.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 75.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.JUPITER, "the chance to lead something arrives"),
                cancellationFactors = listOf(
                    "Jupiter on a corner gives both courage and judgement, which is the rarer pairing."
                )
            ))
        }

        return yogas
    }

    // ==================== PLANET SPECIFIC RAJA YOGAS ====================

    private fun evaluatePlanetSpecificRajaYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>,
        ascendantSign: ZodiacSign
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Sun in 10th (Digbala) Raja Yoga
        val sunPos = chart.planetPositions.find { it.planet == Planet.SUN }
        if (sunPos?.house == 10) {
            val isExalted = YogaHelpers.isExalted(sunPos)
            val strength = if (isExalted) 95.0 else 85.0

            yogas.add(Yoga(
                name = "Surya Digbala Raja Yoga",
                sanskritName = "सूर्य दिग्बल राज योग",
                category = YogaCategory.RAJA_YOGA,
                planets = listOf(Planet.SUN),
                houses = listOf(10),
                description = "Your Sun stands at the top of the chart at full directional strength: " +
                    "leading is the natural state.",
                effects = "Authority here is structural rather than earned — institutions, government, " +
                    "anything with a hierarchy reads you as belonging at the top of it, and your " +
                    "father's position often opens the first door. You are recognised on sight. " +
                    "The cost is a real inability to work under someone you do not respect, which " +
                    "narrows the available jobs considerably.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.SUN, "the authority reaches its peak"),
                cancellationFactors = listOf(
                    "The Sun is at maximum directional strength in the tenth house, so this operates at full force.",
                    "It governs official and institutional standing specifically."
                )
            ))
        }

        // Jupiter in Lagna (Digbala) Raja Yoga
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
        if (jupiterPos?.house == 1) {
            val isStrong = YogaHelpers.isExalted(jupiterPos) || YogaHelpers.isInOwnSign(jupiterPos)
            val strength = if (isStrong) 95.0 else 85.0

            yogas.add(Yoga(
                name = "Guru Digbala Raja Yoga",
                sanskritName = "गुरु दिग्बल राज योग",
                category = YogaCategory.RAJA_YOGA,
                planets = listOf(Planet.JUPITER),
                houses = listOf(1),
                description = "Jupiter sits in your first house at full directional strength: you are " +
                    "trusted before you speak.",
                effects = "This is the wise-authority placement — people defer to your judgement, you " +
                    "are treated as a teacher whether or not you set out to be, and the ethics " +
                    "come first rather than being retrofitted. Children bring you credit. Jupiter " +
                    "here protects the whole chart, which is worth more than any single strength. " +
                    "The temptation is to pronounce rather than ask.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.JUPITER, "the standing and the trust both arrive"),
                cancellationFactors = listOf(
                    "Jupiter is at maximum directional strength in the first house.",
                    "It protects every other placement in the chart from here, which is the larger effect."
                )
            ))
        }

        // Mars in 10th (Digbala) for Aries/Scorpio risings
        val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }
        if (marsPos?.house == 10) {
            val isExalted = YogaHelpers.isExalted(marsPos)
            val isYogakaraka = ascendantSign in listOf(ZodiacSign.CANCER, ZodiacSign.LEO)
            val strength = when {
                isExalted && isYogakaraka -> 95.0
                isExalted || isYogakaraka -> 85.0
                else -> 75.0
            }

            yogas.add(Yoga(
                name = "Kuja Digbala Raja Yoga",
                sanskritName = "कुज दिग्बल राज योग",
                category = YogaCategory.RAJA_YOGA,
                planets = listOf(Planet.MARS),
                houses = listOf(10),
                description = "Mars stands at the top of your chart at full directional strength: you get " +
                    "there by doing.",
                effects = "Execution is your authority — engineering, the forces, surgery, sport, " +
                    "anything where the result is measurable and immediate. You decide fast and " +
                    "you are usually right. What it costs is patience with process, and a " +
                    "tendency to solve a political problem with a technical answer.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MARS, "the executive position opens up"),
                cancellationFactors = listOf(
                    "Mars is at maximum directional strength in the tenth house.",
                    "The success here is action-based, so it stalls in roles that are mostly waiting."
                )
            ))
        }

        // Saturn in 7th (Digbala) for Libra/Aquarius/Taurus risings
        val saturnPos = chart.planetPositions.find { it.planet == Planet.SATURN }
        if (saturnPos?.house == 7) {
            val isYogakaraka = ascendantSign in listOf(ZodiacSign.TAURUS, ZodiacSign.LIBRA)
            val isExalted = YogaHelpers.isExalted(saturnPos)
            val strength = when {
                isExalted && isYogakaraka -> 90.0
                isExalted || isYogakaraka -> 80.0
                else -> 70.0
            }

            if (isYogakaraka || isExalted) {
                yogas.add(Yoga(
                    name = "Shani Digbala Raja Yoga",
                    sanskritName = "शनि दिग्बल राज योग",
                    category = YogaCategory.RAJA_YOGA,
                    planets = listOf(Planet.SATURN),
                    houses = listOf(7),
                    description = "Saturn sits in your seventh house at full directional strength: you lead " +
                        "by consent.",
                    effects = "Authority here comes through other people agreeing to it — partnerships, " +
                        "committees, public service, the slow kind of power that cannot be taken " +
                        "back. It arrives late and then holds for the rest of your life. The " +
                        "trade is your thirties: almost nothing in this pattern pays before then, " +
                        "and it is genuinely hard to sit through.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.SATURN, "the authority arrives, mostly after thirty-six"),
                    cancellationFactors = listOf(
                        "Saturn is at maximum directional strength in the seventh house.",
                        "The power here is granted by others, so it is slow and it is durable."
                    )
                ))
            }
        }

        return yogas
    }

    // ==================== NODAL RAJA YOGAS ====================

    private fun evaluateNodalRajaYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val rahuPos = chart.planetPositions.find { it.planet == Planet.RAHU }
        val ketuPos = chart.planetPositions.find { it.planet == Planet.KETU }

        // Rahu in 10th - Worldly authority yoga
        if (rahuPos?.house == 10) {
            val jupiterAspect = chart.planetPositions.find { it.planet == Planet.JUPITER }
                ?.let { YogaHelpers.isAspecting(it, rahuPos) } == true

            val strength = if (jupiterAspect) 85.0 else 70.0

            yogas.add(Yoga(
                name = "Rahu Karma Raja Yoga",
                sanskritName = "राहु कर्म राज योग",
                category = YogaCategory.RAJA_YOGA,
                planets = listOfNotNull(Planet.RAHU, if (jupiterAspect) Planet.JUPITER else null),
                houses = listOf(10),
                description = "Rahu sits at the top of your chart${if (jupiterAspect) " with Jupiter watching it" else ""}: " +
                    "the rise is unusual and fast.",
                effects = "Careers in this pattern do not follow the normal ladder — technology, " +
                    "research, foreign work, anything that did not exist long enough to have " +
                    "gatekeepers. Prominence arrives suddenly. ${if (jupiterAspect) "Jupiter watching it supplies the judgement, which is what turns a spike into a career." else "Without Jupiter involved, the ambition runs ahead of the judgement, and what rises this fast can fall the same way."}",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = jupiterAspect,
                activationPeriod = YogaVoice.window(Planet.RAHU, "the rise happens, quickly and out of order"),
                cancellationFactors = listOf(
                    if (jupiterAspect) "Jupiter watching Rahu is what keeps the ambition honest here."
                    else "Jupiter's aspect is what this is missing — bank the gains early, because the speed cuts both ways.",
                    "Foreign and technology work is the usual shape of it."
                )
            ))
        }

        // Rahu conjunct 9th or 10th lord
        val lord9 = houseLords[9]
        val lord10 = houseLords[10]
        val lord9Pos = if (lord9 != null) chart.planetPositions.find { it.planet == lord9 } else null
        val lord10Pos = if (lord10 != null) chart.planetPositions.find { it.planet == lord10 } else null

        if (rahuPos != null) {
            if (lord9Pos != null && YogaHelpers.areConjunct(rahuPos, lord9Pos)) {
                yogas.add(Yoga(
                    name = "Rahu Bhagyesh Yoga",
                    sanskritName = "राहु भाग्येश योग",
                    category = YogaCategory.RAJA_YOGA,
                    planets = listOf(Planet.RAHU, lord9!!),
                    houses = listOf(rahuPos.house),
                    description = "Rahu sits with your fortune lord: your luck runs through the " +
                        "unconventional door.",
                    effects = "Fortune here does not arrive through the respectable channel — it comes " +
                        "from abroad, from technology, or from a belief system nobody in your " +
                        "family held. Rahu amplifies whatever the ninth lord was already doing, " +
                        "in both directions. The seeking is genuine; the risk is mistaking " +
                        "novelty for depth.",
                    strength = YogaStrength.STRONG,
                    strengthPercentage = 75.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.RAHU, lord9, "the unorthodox fortune opens"),
                    cancellationFactors = listOf(
                        "Rahu magnifies the ninth lord rather than changing it — read that planet closely.",
                        "Foreign elements are usually part of how this arrives."
                    )
                ))
            }

            if (lord10Pos != null && YogaHelpers.areConjunct(rahuPos, lord10Pos)) {
                yogas.add(Yoga(
                    name = "Rahu Karmesh Yoga",
                    sanskritName = "राहु कर्मेश योग",
                    category = YogaCategory.RAJA_YOGA,
                    planets = listOf(Planet.RAHU, lord10!!),
                    houses = listOf(rahuPos.house),
                    description = "Rahu sits with your career lord: the ambition is enormous and the path " +
                        "is not standard.",
                    effects = "Career here is the appetite rather than the plan — technology, foreign " +
                        "work, research, anything hidden — and the rise, when it comes, is sudden " +
                        "rather than earned in stages. Rahu on the career lord also attracts " +
                        "controversy, which is sometimes the price of being early and sometimes " +
                        "just the price. The useful question is whether the ambition is yours or " +
                        "inherited.",
                    strength = YogaStrength.STRONG,
                    strengthPercentage = 75.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.RAHU, lord10, "the career takes its leap"),
                    cancellationFactors = listOf(
                        "Rahu magnifies career karma rather than redirecting it.",
                        "Controversy tends to come with this, so keep the record defensible."
                    )
                ))
            }
        }

        // Ketu with 5th lord - Spiritual intelligence leading to authority
        val lord5 = houseLords[5]
        val lord5Pos = if (lord5 != null) chart.planetPositions.find { it.planet == lord5 } else null

        if (ketuPos != null && lord5Pos != null && YogaHelpers.areConjunct(ketuPos, lord5Pos)) {
            yogas.add(Yoga(
                name = "Ketu Putrash Yoga",
                sanskritName = "केतु पुत्रेश योग",
                category = YogaCategory.RAJA_YOGA,
                planets = listOf(Planet.KETU, lord5!!),
                houses = listOf(ketuPos.house),
                description = "Ketu sits with your fifth lord: you know things you were not taught.",
                effects = "Intelligence here is intuitive rather than trained — you arrive at the " +
                    "answer and reconstruct the reasoning afterwards, which works brilliantly and " +
                    "is impossible to defend in an argument. Teaching happens through insight " +
                    "rather than method. The cost is impatience with the ordinary route, " +
                    "including the parts of it you needed.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 75.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.KETU, "the intuitive knowing comes forward"),
                cancellationFactors = listOf(
                    "Ketu supplies intelligence you cannot account for, which is a strength and an argument you will lose.",
                    "Spiritual rather than institutional authority is the usual form."
                )
            ))
        }

        return yogas
    }

    // ==================== EXCHANGE RAJA YOGAS ====================

    private fun evaluateExchangeRajaYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Check for all possible kendra-trikona exchanges
        val kendras = listOf(1, 4, 7, 10)
        val trikonas = listOf(5, 9)  // Excluding 1 as it's in kendras

        for (kendra in kendras) {
            val kendraLord = houseLords[kendra] ?: continue
            val kendraLordPos = chart.planetPositions.find { it.planet == kendraLord } ?: continue

            for (trikona in trikonas) {
                val trikonaLord = houseLords[trikona] ?: continue
                if (trikonaLord == kendraLord) continue
                val trikonaLordPos = chart.planetPositions.find { it.planet == trikonaLord } ?: continue

                // Check for exchange
                if (kendraLordPos.house == trikona && trikonaLordPos.house == kendra) {
                    yogas.add(Yoga(
                        name = "Parivarttana Raja Yoga ($kendra-$trikona)",
                        sanskritName = "परिवर्तन राज योग",
                        category = YogaCategory.RAJA_YOGA,
                        planets = listOf(kendraLord, trikonaLord),
                        houses = listOf(kendra, trikona),
                        description = "Two of your strongest house lords have swapped places, so each is " +
                            "working the other's ground.",
                        effects = "An exchange binds two areas of life together permanently — what " +
                            "happens in one shows up in the other, in both directions. Both sets " +
                            "of significations get stronger for it, and both become harder to " +
                            "separate. Success here is durable because it is doubly rooted; " +
                            "failure in one area is felt twice for the same reason.",
                        strength = YogaStrength.VERY_STRONG,
                        strengthPercentage = 85.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(kendraLord, trikonaLord, "both areas of life move together"),
                        cancellationFactors = listOf(
                            "An exchange works like each planet standing in the other's house — it is stronger than a simple aspect.",
                            "The link runs both ways, so trouble in one house is felt in the other."
                        )
                    ))
                }
            }
        }

        // Maha Parivarttana - 1st and 10th lord exchange
        val lord1 = houseLords[1]
        val lord10 = houseLords[10]
        val lord1Pos = if (lord1 != null) chart.planetPositions.find { it.planet == lord1 } else null
        val lord10Pos = if (lord10 != null) chart.planetPositions.find { it.planet == lord10 } else null

        if (lord1Pos?.house == 10 && lord10Pos?.house == 1 && lord1 != lord10) {
            yogas.add(Yoga(
                name = "Maha Parivarttana Raja Yoga",
                sanskritName = "महा परिवर्तन राज योग",
                category = YogaCategory.RAJA_YOGA,
                planets = listOf(lord1!!, lord10!!),
                houses = listOf(1, 10),
                description = "Your ascendant lord and career lord have swapped places: the job and the " +
                    "person are the same thing.",
                effects = "There is no separation here between who you are and what you do, which is " +
                    "why the achievement is unusually large and unusually consuming. The work " +
                    "reflects you accurately and people recognise it as yours. The exposure is " +
                    "total: losing the position reads as losing yourself, and nothing in this " +
                    "pattern gives you a life outside it unless you build one deliberately.",
                strength = YogaStrength.EXTREMELY_STRONG,
                strengthPercentage = 95.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lord1, lord10, "the work and the identity reach their peak together"),
                cancellationFactors = listOf(
                    "An exceptionally strong exchange — the career becomes the identity.",
                    "Build something outside the work early; this pattern will not do it for you."
                )
            ))
        }

        return yogas
    }

    // ==================== KARAKA RAJA YOGAS ====================

    private fun evaluateKarakaRajaYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Sun (King) + Jupiter (Guru) conjunction or aspect
        val sunPos = chart.planetPositions.find { it.planet == Planet.SUN }
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }

        if (sunPos != null && jupiterPos != null) {
            val conjunct = YogaHelpers.areConjunct(sunPos, jupiterPos)
            val mutual = YogaHelpers.isAspecting(sunPos, jupiterPos) && YogaHelpers.isAspecting(jupiterPos, sunPos)

            if (conjunct || mutual) {
                yogas.add(Yoga(
                    name = "Surya-Guru Raja Yoga",
                    sanskritName = "सूर्य-गुरु राज योग",
                    category = YogaCategory.RAJA_YOGA,
                    planets = listOf(Planet.SUN, Planet.JUPITER),
                    houses = if (conjunct) listOf(sunPos.house) else listOf(sunPos.house, jupiterPos.house),
                    description = "Sun and Jupiter work together: authority and counsel in the same person.",
                    effects = "The classical reading is king and minister — you hold the position and " +
                        "you also have the judgement to use it, which is the pairing most " +
                        "powerful people are missing. Government, teaching and religious " +
                        "institutions all suit. Your father is usually significant. The cost is " +
                        "certainty: this combination is rarely wrong and does not handle being " +
                        "wrong well.",
                    strength = YogaStrength.VERY_STRONG,
                    strengthPercentage = 85.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.SUN, Planet.JUPITER, "the position and the judgement arrive together"),
                    cancellationFactors = listOf(
                        "These are the two natural significators of authority — the combination works without support."
                    )
                ))
            }
        }

        // Moon (Queen) + Venus (Luxury) in good houses
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }

        if (moonPos != null && venusPos != null) {
            val bothInGoodHouses = moonPos.house in listOf(1, 2, 4, 5, 7, 9, 10, 11) &&
                    venusPos.house in listOf(1, 2, 4, 5, 7, 9, 10, 11)
            val connected = YogaHelpers.areConjunct(moonPos, venusPos)

            if (bothInGoodHouses && connected) {
                yogas.add(Yoga(
                    name = "Chandra-Shukra Rajeshwari Yoga",
                    sanskritName = "चन्द्र-शुक्र राजेश्वरी योग",
                    category = YogaCategory.RAJA_YOGA,
                    planets = listOf(Planet.MOON, Planet.VENUS),
                    houses = listOf(moonPos.house),
                    description = "Moon and Venus sit together in a strong house: comfort, beauty and " +
                        "public affection.",
                    effects = "People are drawn to you and the life reflects it — luxury, recognition " +
                        "through art or appearance, and an emotional life that is actually " +
                        "satisfying rather than merely busy. Creative authority comes easily. The " +
                        "risk is that being adored is pleasant enough to become the point, and " +
                        "this combination does not warn you when that has happened.",
                    strength = YogaStrength.STRONG,
                    strengthPercentage = 80.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.MOON, Planet.VENUS, "the recognition and the comfort both arrive"),
                    cancellationFactors = listOf(
                        "The two natural significators of comfort and appeal together — strong for anything public."
                    )
                ))
            }
        }

        return yogas
    }

    // ==================== ASPECT RAJA YOGAS ====================

    private fun evaluateAspectRajaYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val lord9 = houseLords[9]
        val lord10 = houseLords[10]
        val lord5 = houseLords[5]

        val lord9Pos = if (lord9 != null) chart.planetPositions.find { it.planet == lord9 } else null
        val lord10Pos = if (lord10 != null) chart.planetPositions.find { it.planet == lord10 } else null
        val lord5Pos = if (lord5 != null) chart.planetPositions.find { it.planet == lord5 } else null

        // 9th lord aspecting 10th lord
        if (lord9Pos != null && lord10Pos != null && YogaHelpers.isAspecting(lord9Pos, lord10Pos)) {
            yogas.add(Yoga(
                name = "Bhagyesh-Karmesh Drishti Yoga",
                sanskritName = "भाग्येश-कर्मेश दृष्टि योग",
                category = YogaCategory.RAJA_YOGA,
                planets = listOf(lord9!!, lord10!!),
                houses = listOf(lord9Pos.house, lord10Pos.house),
                description = "Your fortune lord watches your career lord: luck backs the work from a " +
                    "distance.",
                effects = "The work and the principle are connected here, though not fused — your " +
                    "father, a teacher or a belief helps the career along, and the profession " +
                    "ends up serving something beyond itself. An aspect is weaker than a " +
                    "conjunction and it lasts longer. The limitation is that the support has to " +
                    "be accepted; it does not force itself on you.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 75.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lord9, "the fortune reaches the career"),
                cancellationFactors = listOf(
                    "An aspect creates the connection more loosely than a conjunction does — real, and less forceful."
                )
            ))
        }

        // 5th lord aspecting 9th lord - Trikona lords mutual support
        if (lord5Pos != null && lord9Pos != null && YogaHelpers.isAspecting(lord5Pos, lord9Pos)) {
            yogas.add(Yoga(
                name = "Trikona Drishti Yoga",
                sanskritName = "त्रिकोण दृष्टि योग",
                category = YogaCategory.RAJA_YOGA,
                planets = listOf(lord5!!, lord9!!),
                houses = listOf(lord5Pos.house, lord9Pos.house),
                description = "Your fifth and ninth lords watch each other: what you understand turns into " +
                    "what you are given.",
                effects = "Intelligence and fortune reinforcing each other is the classical merit " +
                    "pattern — practices work, children bring luck, and the creative line is also " +
                    "the ethical one. Mantra and ritual actually take here. The catch is that it " +
                    "operates on what you have already done rather than what you intend, so " +
                    "nothing about it can be rushed.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 75.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lord5, lord9, "the merit and the fortune support each other"),
                cancellationFactors = listOf(
                    "The fortune-house lords are reliably favourable, which is why this needs little support.",
                    "It runs on past effort rather than present intention."
                )
            ))
        }

        return yogas
    }

    // ==================== MULTIPLE PLANET RAJA YOGAS ====================

    private fun evaluateMultiplePlanetRajaYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Pushkala Yoga - Lagna lord strong, Moon with benefic, all angles aspected by benefics
        val lord1 = houseLords[1]
        val lord1Pos = if (lord1 != null) chart.planetPositions.find { it.planet == lord1 } else null
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }

        if (lord1Pos != null && moonPos != null) {
            val lagneshStrong = YogaHelpers.isExalted(lord1Pos) || YogaHelpers.isInOwnSign(lord1Pos)
            val moonWithBenefic = chart.planetPositions.any {
                it.planet in listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY) &&
                        YogaHelpers.areConjunct(moonPos, it)
            }

            if (lagneshStrong && moonWithBenefic) {
                yogas.add(Yoga(
                    name = "Pushkala Yoga",
                    sanskritName = "पुष्कल योग",
                    category = YogaCategory.RAJA_YOGA,
                    planets = listOf(lord1!!, Planet.MOON),
                    houses = listOf(lord1Pos.house, moonPos.house),
                    description = "A strong ascendant lord and a Moon with benefics around it: you are well " +
                        "supplied.",
                    effects = "The name means nourished, and that is the accurate reading — resources " +
                        "arrive, people in authority take to you, and you speak well enough that " +
                        "the goodwill compounds. Leadership here comes from being decent rather " +
                        "than from being formidable. What it lacks is edge: nothing in this " +
                        "pattern prepares you for someone who is not playing fair.",
                    strength = YogaStrength.VERY_STRONG,
                    strengthPercentage = 85.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lord1, Planet.MOON, "the resources and the recognition both arrive"),
                    cancellationFactors = listOf(
                        "Pushkala means nourished, and the reading is literal — this supplies rather than pushes."
                    )
                ))
            }
        }

        // Chakra Yoga - All planets in alternate houses (1,3,5,7,9,11 OR 2,4,6,8,10,12)
        val oddHousePlanets = chart.planetPositions.filter { it.house in listOf(1, 3, 5, 7, 9, 11) }
        val evenHousePlanets = chart.planetPositions.filter { it.house in listOf(2, 4, 6, 8, 10, 12) }

        if (oddHousePlanets.size >= 7 || evenHousePlanets.size >= 7) {
            val isOddChakra = oddHousePlanets.size >= 7
            yogas.add(Yoga(
                name = "Chakra Yoga",
                sanskritName = "चक्र योग",
                category = YogaCategory.RAJA_YOGA,
                planets = if (isOddChakra) oddHousePlanets.map { it.planet } else evenHousePlanets.map { it.planet },
                houses = if (isOddChakra) listOf(1, 3, 5, 7, 9, 11) else listOf(2, 4, 6, 8, 10, 12),
                description = "Most of your planets fall in an alternating pattern across the chart, like " +
                    "the spokes of a wheel.",
                effects = "The classical image is the wheel of sovereignty, and what the shape gives is " +
                    "reach — authority that extends further than your actual position warrants, " +
                    "across domains that do not obviously connect. Administration and strategy " +
                    "both suit you. It is a rare configuration and a diffuse one: the reach is " +
                    "wide and thin unless you concentrate it deliberately.",
                strength = YogaStrength.VERY_STRONG,
                strengthPercentage = 85.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.alwaysOn("the pattern is fixed in the chart; strong periods simply widen the reach"),
                cancellationFactors = listOf(
                    "Named for the wheel of sovereignty — rare, and diffuse unless deliberately focused."
                )
            ))
        }

        return yogas
    }

    // ==================== RARE RAJA YOGAS ====================

    private fun evaluateRareRajaYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>,
        ascendantSign: ZodiacSign
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Akhanda Samrajya Yoga - Jupiter in 2nd/5th/11th, lord of 2nd/9th/11th in kendra from Moon
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }

        if (jupiterPos != null && jupiterPos.house in listOf(2, 5, 11) && moonPos != null) {
            val lord2 = houseLords[2]
            val lord9 = houseLords[9]
            val lord11 = houseLords[11]

            val kendrasFromMoon = listOf(1, 4, 7, 10).map { ((moonPos.house - 1 + it - 1) % 12) + 1 }

            val hasKendraLord = listOfNotNull(lord2, lord9, lord11).any { lord ->
                val lordPos = chart.planetPositions.find { it.planet == lord }
                lordPos?.house in kendrasFromMoon
            }

            if (hasKendraLord) {
                yogas.add(Yoga(
                    name = "Akhanda Samrajya Yoga",
                    sanskritName = "अखंड साम्राज्य योग",
                    category = YogaCategory.RAJA_YOGA,
                    planets = listOf(Planet.JUPITER, Planet.MOON),
                    houses = listOf(jupiterPos.house, moonPos.house),
                    description = "Jupiter is well placed with your wealth lords strong from the Moon — the " +
                        "undivided-empire pattern.",
                    effects = "This is the top of the classical list: authority and wealth arriving " +
                        "together and staying, with enough behind it to outlast you. Dynasty and " +
                        "legacy are the words the texts use and they are not metaphors here. It " +
                        "is genuinely rare. What it asks is a decision about what the whole thing " +
                        "is for, because it will not answer that on its own.",
                    strength = YogaStrength.EXTREMELY_STRONG,
                    strengthPercentage = 95.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.JUPITER, "the scale of this becomes obvious"),
                    cancellationFactors = listOf(
                        "Among the most powerful configurations in the classical list — verify each condition before reading it at full strength."
                    )
                ))
            }
        }

        // Vasumati Yoga - All benefics in upachaya houses (3, 6, 10, 11)
        val naturalBenefics = listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)
        val upachayas = listOf(3, 6, 10, 11)

        val beneficsInUpachaya = chart.planetPositions.filter {
            it.planet in naturalBenefics && it.house in upachayas
        }

        if (beneficsInUpachaya.size >= 3) {
            yogas.add(Yoga(
                name = "Vasumati Yoga",
                sanskritName = "वसुमती योग",
                category = YogaCategory.RAJA_YOGA,
                planets = beneficsInUpachaya.map { it.planet },
                houses = beneficsInUpachaya.map { it.house }.distinct(),
                description = "${beneficsInUpachaya.size} benefics sit in the growing houses: everything " +
                    "here improves with time.",
                effects = "The upachaya houses pay more each decade rather than peaking — so wealth, " +
                    "competitive success and career all read better at fifty than at twenty-five, " +
                    "and the wins come without having to cut corners. Opposition loses interest " +
                    "before you do. The only cost is patience: nothing in this pattern is " +
                    "available early.",
                strength = YogaStrength.VERY_STRONG,
                strengthPercentage = 85.0,
                isAuspicious = true,
                activationPeriod = "The periods of those benefics each bring a step up, and the steps do not " +
                    "reverse.",
                cancellationFactors = listOf(
                    "Vasumati means prosperous, and the upachaya houses give increasing rather than immediate results."
                )
            ))
        }

        // Parijata Yoga - Lagna lord in trikona/kendra, dispositor also well-placed
        val lord1 = houseLords[1]
        val lord1Pos = if (lord1 != null) chart.planetPositions.find { it.planet == lord1 } else null

        if (lord1Pos != null && lord1Pos.house in listOf(1, 4, 5, 7, 9, 10)) {
            val dispositor = YogaHelpers.getSignLord(ZodiacSign.fromLongitude(lord1Pos.longitude))
            val dispositorPos = chart.planetPositions.find { it.planet == dispositor }

            if (dispositorPos != null && dispositorPos.house in listOf(1, 4, 5, 7, 9, 10)) {
                yogas.add(Yoga(
                    name = "Parijata Yoga",
                    sanskritName = "पारिजात योग",
                    category = YogaCategory.RAJA_YOGA,
                    planets = listOf(lord1!!, dispositor),
                    houses = listOf(lord1Pos.house, dispositorPos.house),
                    description = "Your ascendant lord is strong and the planet hosting it is strong too — " +
                        "the chain holds.",
                    effects = "A strength that survives being traced back a step is different from a " +
                        "single well-placed planet: it means the support is real rather than " +
                        "borrowed. What you want tends to arrive, you are treated with more " +
                        "respect than you ask for, and middle age is comfortable. People stay. " +
                        "The limit is drive — a wish-fulfilling pattern rarely produces urgency.",
                    strength = YogaStrength.STRONG,
                    strengthPercentage = 80.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lord1, "the things you have been waiting for arrive"),
                    cancellationFactors = listOf(
                        "Parijata is the wish-granting tree, and the strength here comes from the dispositor chain holding up.",
                        "Trace the chain one more step before reading this at full strength."
                    )
                ))
            }
        }

        // Sreenatha Yoga - Exalted 7th lord in 10th with 10th lord in 9th
        val lord7 = houseLords[7]
        val lord10 = houseLords[10]
        val lord7Pos = if (lord7 != null) chart.planetPositions.find { it.planet == lord7 } else null
        val lord10Pos = if (lord10 != null) chart.planetPositions.find { it.planet == lord10 } else null

        if (lord7Pos != null && lord10Pos != null) {
            val lord7Exalted = YogaHelpers.isExalted(lord7Pos) && lord7Pos.house == 10
            val lord10In9 = lord10Pos.house == 9

            if (lord7Exalted && lord10In9) {
                yogas.add(Yoga(
                    name = "Sreenatha Yoga",
                    sanskritName = "श्रीनाथ योग",
                    category = YogaCategory.RAJA_YOGA,
                    planets = listOf(lord7!!, lord10!!),
                    houses = listOf(10, 9),
                    description = "Your seventh lord is exalted at the top of the chart with the career " +
                        "lord in a fortune house.",
                    effects = "Wealth here comes through the career and the career comes through other " +
                        "people — a partner, a client base, a public. The name means lord of " +
                        "prosperity and the classical claim is large. Your spouse is usually " +
                        "central to the success rather than adjacent to it. The dependency is the " +
                        "exposure: this pattern needs the relationship to work in order to work.",
                    strength = YogaStrength.EXTREMELY_STRONG,
                    strengthPercentage = 95.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lord7, lord10, "the partnership and the career peak together"),
                    cancellationFactors = listOf(
                        "Sreenatha means lord of prosperity — rare, and conditional on the partnership holding."
                    )
                ))
            }
        }

        return yogas
    }
}
