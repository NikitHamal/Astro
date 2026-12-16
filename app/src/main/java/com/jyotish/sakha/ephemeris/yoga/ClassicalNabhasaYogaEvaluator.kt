package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign

/**
 * Classical Nabhasa Yoga Evaluator - Complete 32 Nabhasa Yogas
 *
 * Nabhasa means "celestial" or "heavenly". These yogas are formed by the pattern
 * of planetary distribution across the chart, independent of house lordship.
 * They are among the most important yogas in Vedic astrology.
 *
 * The 32 Nabhasa Yogas are classified into 4 categories (per Hora Sara):
 *
 * 1. AKRITI YOGAS (20 yogas) - Based on geometric patterns of planets
 *    - Rajju (rope), Musala (pestle), Nala (reed), Mala (garland), Sarpa (serpent)
 *    - Gada (mace), Sakata (cart), Vihaga (bird), Shringataka (peak)
 *    - Hala (plough), Vajra (thunderbolt), Yava (barley), Kamala (lotus)
 *    - Vapi (well), Yupa (sacrificial post), Shara (arrow), Shakti (spear)
 *    - Danda (staff), Nauka (boat), Kuta (peak)
 *
 * 2. SANKHYA YOGAS (7 yogas) - Based on number of occupied houses
 *    - Vallaki/Veena, Dama, Pasha, Kedara, Shoola, Yuga, Gola
 *
 * 3. DALA YOGAS (2 yogas) - Based on planetary concentration
 *    - Mala (Srik), Sarpa (Bhujanga)
 *
 * 4. AKRITI YOGAS - Additional geometric patterns
 *
 * Based on classical texts:
 * - Brihat Jataka, Chapter 12
 * - Hora Sara, Chapter 10
 * - Phaladeepika, Chapter 7
 * - Saravali, Chapter 21
 *
 * @author JyotishSakha
 */
class ClassicalNabhasaYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.NABHASA_YOGA

    // We consider only the 7 classical planets (exclude Rahu/Ketu for Nabhasa)
    private val classicalPlanets = listOf(
        Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY,
        Planet.JUPITER, Planet.VENUS, Planet.SATURN
    )

    override fun evaluate(context: YogaContext): List<Yoga> {
        val chart = context.wholeSignChart
        val yogas = mutableListOf<Yoga>()

        // Get classical planet positions only
        val planetPositions = chart.planetPositions.filter { it.planet in classicalPlanets }
        val occupiedHouses = planetPositions.map { it.house }.distinct().sorted()
        val houseCount = occupiedHouses.size

        // 1. Sankhya Yogas (based on number of occupied houses)
        yogas.addAll(evaluateSankhyaYogas(planetPositions, occupiedHouses, houseCount))

        // 2. Akriti Yogas (based on geometric patterns)
        yogas.addAll(evaluateAkritiYogas(planetPositions, occupiedHouses))

        // 3. Dala Yogas (based on concentration patterns)
        yogas.addAll(evaluateDalaYogas(planetPositions, occupiedHouses))

        // 4. Ashraya Yogas (based on movable/fixed/dual signs)
        yogas.addAll(evaluateAshrayaYogas(planetPositions, chart))

        return YogaHelpers.applyShadbalaToYogas(yogas, context)
    }

    // ==================== SANKHYA YOGAS ====================
    // Based on how many houses are occupied by the 7 classical planets

    private fun evaluateSankhyaYogas(
        planetPositions: List<PlanetPosition>,
        occupiedHouses: List<Int>,
        houseCount: Int
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        when (houseCount) {
            1 -> {
                // Gola Yoga - All 7 planets in one house
                yogas.add(Yoga(
                    name = "Gola Yoga",
                    sanskritName = "गोल योग",
                    category = YogaCategory.NABHASA_YOGA,
                    planets = planetPositions.map { it.planet },
                    houses = occupiedHouses,
                    description = "Every classical planet is crammed into one house — your whole chart " +
                        "points one way.",
                    effects = "This is rare enough that most astrologers never see it: seven drives in " +
                        "one room, with nothing to balance them. It produces either remarkable " +
                        "force in a single direction or a life that cannot get out of its own " +
                        "way, and which one depends almost entirely on the house they are sitting " +
                        "in. Nothing here is moderate.",
                    strength = YogaStrength.EXTREMELY_STRONG,
                    strengthPercentage = 95.0,
                    isAuspicious = false, // Mixed depending on house
                    activationPeriod = YogaVoice.alwaysOn("this is the permanent shape of your chart, not a phase"),
                    cancellationFactors = listOf(
                        "Read the occupied house and sign before anything else — they decide the whole outcome here."
                    )
                ))
            }
            2 -> {
                // Yuga Yoga - All planets in two houses
                yogas.add(Yoga(
                    name = "Yuga Yoga",
                    sanskritName = "युग योग",
                    category = YogaCategory.NABHASA_YOGA,
                    planets = planetPositions.map { it.planet },
                    houses = occupiedHouses,
                    description = "All seven planets sit in just two houses, so your life runs between two " +
                        "poles.",
                    effects = "Two areas of life take everything and the rest get nothing, which is why " +
                        "the classics read this harshly — the missing houses are missing support. " +
                        "In practice it produces someone whose life is genuinely divided between " +
                        "two things, alternating rather than blending them. The strength is depth " +
                        "in both; the cost is that everything else has to be borrowed.",
                    strength = YogaStrength.STRONG,
                    strengthPercentage = 75.0,
                    isAuspicious = false,
                    activationPeriod = "Your life keeps alternating between the two occupied houses rather than " +
                        "settling in one.",
                    cancellationFactors = listOf(
                        "Which two houses these are decides almost everything — a pair of fortune houses reads nothing like a pair of difficult ones."
                    )
                ))
            }
            3 -> {
                // Shoola Yoga - All planets in three houses
                yogas.add(Yoga(
                    name = "Shoola Yoga",
                    sanskritName = "शूल योग",
                    category = YogaCategory.NABHASA_YOGA,
                    planets = planetPositions.map { it.planet },
                    houses = occupiedHouses,
                    description = "Seven planets in three houses: your energy is concentrated to a point, " +
                        "like a trident.",
                    effects = "Concentration this narrow cuts — it gives real penetrating force in " +
                        "three areas and very little patience for anything outside them. The " +
                        "classics warn about cruelty and forbidden appetites, which is what " +
                        "unaimed concentration does. Aimed, it is the signature of people who go " +
                        "deeper into three things than anyone around them.",
                    strength = YogaStrength.STRONG,
                    strengthPercentage = 70.0,
                    isAuspicious = false,
                    activationPeriod = "The three occupied houses carry your life; their lords' periods are the " +
                        "live ones.",
                    cancellationFactors = listOf(
                        "In the fortune or corner houses this reads far better than the classical warning suggests.",
                        "Benefics among the three take the edge off the sharpness."
                    )
                ))
            }
            4 -> {
                // Kedara Yoga - All planets in four houses
                yogas.add(Yoga(
                    name = "Kedara Yoga",
                    sanskritName = "केदार योग",
                    category = YogaCategory.NABHASA_YOGA,
                    planets = planetPositions.map { it.planet },
                    houses = occupiedHouses,
                    description = "Your planets spread across four houses like a worked field — productive " +
                        "rather than dramatic.",
                    effects = "This is the yoga of steady yield: you are useful to other people, honest " +
                        "about what you can deliver, and comfortable rather than spectacular. " +
                        "Land, food and anything that grows recur in the classical reading and " +
                        "often literally. The limit is ambition — this shape does not push you " +
                        "past what is already working.",
                    strength = YogaStrength.STRONG,
                    strengthPercentage = 75.0,
                    isAuspicious = true,
                    activationPeriod = "The periods of the planets in those four houses are when the yield comes " +
                        "in.",
                    cancellationFactors = listOf(
                        "Nothing blunts this — it is a moderate, durable configuration by design."
                    )
                ))
            }
            5 -> {
                // Pasha Yoga - All planets in five houses
                yogas.add(Yoga(
                    name = "Pasha Yoga",
                    sanskritName = "पाश योग",
                    category = YogaCategory.NABHASA_YOGA,
                    planets = planetPositions.map { it.planet },
                    houses = occupiedHouses,
                    description = "Seven planets in five houses: you are held by more obligations than you " +
                        "chose.",
                    effects = "The name means noose, and what it describes is a life with many ties — " +
                        "dependents, staff, debts, commitments that accumulated rather than being " +
                        "decided on. You talk your way through most of it, and the classics warn " +
                        "that the earning can get careless when the obligations outrun the " +
                        "income. The same bonds, chosen deliberately, become the thing you are " +
                        "known for.",
                    strength = YogaStrength.MODERATE,
                    strengthPercentage = 60.0,
                    isAuspicious = false,
                    activationPeriod = "Malefic periods are when the obligations tighten rather than loosen.",
                    cancellationFactors = listOf(
                        "Benefics here turn the bondage into devotion — same ties, opposite experience.",
                        "Which five houses are occupied decides how heavy this actually is."
                    )
                ))
            }
            6 -> {
                // Dama Yoga - All planets in six houses
                yogas.add(Yoga(
                    name = "Dama Yoga",
                    sanskritName = "दम योग",
                    category = YogaCategory.NABHASA_YOGA,
                    planets = planetPositions.map { it.planet },
                    houses = occupiedHouses,
                    description = "Seven planets across six houses: your energy is spread widely enough to " +
                        "stay under control.",
                    effects = "This is the restrained version of concentration — you give away more " +
                        "than you need to, think before you commit, and end up better off for " +
                        "both. Family life tends to go well. It is a generous, unhurried " +
                        "configuration whose only real cost is that nothing about it is urgent, " +
                        "so ambitious moves get postponed.",
                    strength = YogaStrength.MODERATE,
                    strengthPercentage = 70.0,
                    isAuspicious = true,
                    activationPeriod = "Progress here is steady rather than staged, and self-discipline is what " +
                        "releases it.",
                    cancellationFactors = listOf(
                        "A balanced configuration with moderate effects in both directions."
                    )
                ))
            }
            7 -> {
                // Veena/Vallaki Yoga - All planets in seven houses
                yogas.add(Yoga(
                    name = "Veena Yoga (Vallaki)",
                    sanskritName = "वीणा योग",
                    category = YogaCategory.NABHASA_YOGA,
                    planets = planetPositions.map { it.planet },
                    houses = occupiedHouses,
                    description = "Your seven planets sit in seven separate houses, tuned like the strings " +
                        "of an instrument.",
                    effects = "This is the most evenly distributed of the classical configurations: you " +
                        "have range, you are good company, and you are usually the one relatives " +
                        "defer to. Music and performance appear literally often enough to be " +
                        "worth mentioning. The cost of even distribution is that no single area " +
                        "gets overwhelming force — you are broad rather than obsessive.",
                    strength = YogaStrength.MODERATE,
                    strengthPercentage = 75.0,
                    isAuspicious = true,
                    activationPeriod = "Most planets' periods deliver something here, which is the point of the " +
                        "configuration.",
                    cancellationFactors = listOf(
                        "The most balanced of the Sankhya yogas — little here needs offsetting."
                    )
                ))
            }
        }

        return yogas
    }

    // ==================== AKRITI (GEOMETRIC) YOGAS ====================

    private fun evaluateAkritiYogas(
        planetPositions: List<PlanetPosition>,
        occupiedHouses: List<Int>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Check for various geometric patterns
        yogas.addAll(evaluateRajjuMusalaYogas(planetPositions))
        yogas.addAll(evaluateGadaSakataYogas(planetPositions, occupiedHouses))
        yogas.addAll(evaluateShringatakaNaukaYogas(planetPositions, occupiedHouses))
        yogas.addAll(evaluateYupaShaktiYogas(planetPositions, occupiedHouses))
        yogas.addAll(evaluateVajraYavaYogas(planetPositions, occupiedHouses))
        yogas.addAll(evaluateKamalaVapiYogas(planetPositions, occupiedHouses))

        return yogas
    }

    private fun evaluateRajjuMusalaYogas(planetPositions: List<PlanetPosition>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Group planets by sign modality
        val movableSigns = listOf(ZodiacSign.ARIES, ZodiacSign.CANCER, ZodiacSign.LIBRA, ZodiacSign.CAPRICORN)
        val fixedSigns = listOf(ZodiacSign.TAURUS, ZodiacSign.LEO, ZodiacSign.SCORPIO, ZodiacSign.AQUARIUS)
        val dualSigns = listOf(ZodiacSign.GEMINI, ZodiacSign.VIRGO, ZodiacSign.SAGITTARIUS, ZodiacSign.PISCES)

        val planetsInMovable = planetPositions.filter {
            ZodiacSign.fromLongitude(it.longitude) in movableSigns
        }
        val planetsInFixed = planetPositions.filter {
            ZodiacSign.fromLongitude(it.longitude) in fixedSigns
        }
        val planetsInDual = planetPositions.filter {
            ZodiacSign.fromLongitude(it.longitude) in dualSigns
        }

        // Rajju Yoga - All planets in movable signs
        if (planetsInMovable.size == 7 && planetsInFixed.isEmpty() && planetsInDual.isEmpty()) {
            yogas.add(Yoga(
                name = "Rajju Yoga",
                sanskritName = "रज्जु योग",
                category = YogaCategory.NABHASA_YOGA,
                planets = planetsInMovable.map { it.planet },
                houses = planetsInMovable.map { it.house }.distinct(),
                description = "Every planet sits in a movable sign: you cannot stay still and you should " +
                    "stop trying.",
                effects = "Movement is how you function — travel, new starts, changing cities, changing " +
                    "your mind. You are quick and persuasive and you lose money to your own " +
                    "restlessness, because the thing you leave is often the thing that was about " +
                    "to work. Careers built on movement suit you completely; careers that require " +
                    "sitting still do not.",
                strength = YogaStrength.MODERATE,
                strengthPercentage = 65.0,
                isAuspicious = false,
                activationPeriod = "Almost every period here brings movement of some kind — the question is " +
                    "whether you chose it.",
                cancellationFactors = listOf(
                    "In work that requires travel or constant starting-over, this stops being a fault entirely.",
                    "The restlessness is the mechanism, not a flaw to fix."
                )
            ))
        }

        // Musala Yoga - All planets in fixed signs
        if (planetsInFixed.size == 7 && planetsInMovable.isEmpty() && planetsInDual.isEmpty()) {
            yogas.add(Yoga(
                name = "Musala Yoga",
                sanskritName = "मुसल योग",
                category = YogaCategory.NABHASA_YOGA,
                planets = planetsInFixed.map { it.planet },
                houses = planetsInFixed.map { it.house }.distinct(),
                description = "Every planet sits in a fixed sign: you do not move, and eventually the world " +
                    "comes to you.",
                effects = "Reputation, wealth and standing all accumulate here by simply not going " +
                    "away, and people in power tend to trust you because you are predictable. " +
                    "Family life is usually solid. The cost is real: when a situation needs " +
                    "abandoning you will keep working it, and you read a change of plan as a " +
                    "failure of character.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 75.0,
                isAuspicious = true,
                activationPeriod = "Progress arrives by accumulation rather than in steps, so most periods add " +
                    "rather than change.",
                cancellationFactors = listOf(
                    "Very stable — the risk here is resisting a change that was necessary."
                )
            ))
        }

        // Nala Yoga - All planets in dual signs
        if (planetsInDual.size == 7 && planetsInMovable.isEmpty() && planetsInFixed.isEmpty()) {
            yogas.add(Yoga(
                name = "Nala Yoga",
                sanskritName = "नल योग",
                category = YogaCategory.NABHASA_YOGA,
                planets = planetsInDual.map { it.planet },
                houses = planetsInDual.map { it.house }.distinct(),
                description = "Every planet sits in a dual sign: you adapt faster than you commit.",
                effects = "Skill comes easily here, particularly in anything made or performed, and so " +
                    "does changing direction — which is why the fortunes in this configuration " +
                    "are mixed rather than poor. You are close to your relatives and inconsistent " +
                    "with almost everything else. The fix is external structure, because the " +
                    "discipline is not going to come from inside.",
                strength = YogaStrength.MODERATE,
                strengthPercentage = 65.0,
                isAuspicious = true,
                activationPeriod = "You adapt to whatever the period brings, which is both the strength and the " +
                    "problem.",
                cancellationFactors = listOf(
                    "Flexible, and short on direction — a chosen constraint does more here than more options do.",
                    "In versatile work this reads as range rather than drift."
                )
            ))
        }

        return yogas
    }

    private fun evaluateGadaSakataYogas(
        planetPositions: List<PlanetPosition>,
        occupiedHouses: List<Int>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Gada Yoga - All planets in two adjacent kendras (1-4 or 4-7 or 7-10 or 10-1)
        val adjacentKendraPairs = listOf(
            setOf(1, 4), setOf(4, 7), setOf(7, 10), setOf(10, 1)
        )

        for (pair in adjacentKendraPairs) {
            val planetsInPair = planetPositions.filter { it.house in pair }
            if (planetsInPair.size == 7) {
                yogas.add(Yoga(
                    name = "Gada Yoga",
                    sanskritName = "गदा योग",
                    category = YogaCategory.NABHASA_YOGA,
                    planets = planetsInPair.map { it.planet },
                    houses = pair.toList(),
                    description = "Your planets are massed in two adjacent corners of the chart, weighted " +
                        "like a mace.",
                    effects = "Wealth here comes through straight dealing and usually alongside " +
                        "something religious or scholarly — you are the person who did it " +
                        "properly and can prove it. The concentration in the chart's structural " +
                        "houses gives real weight. Watch the righteousness: being correct is not " +
                        "the same as being effective, and this configuration confuses them.",
                    strength = YogaStrength.STRONG,
                    strengthPercentage = 80.0,
                    isAuspicious = true,
                    activationPeriod = "The periods of the planets in those two corners are when the weight " +
                        "tells.",
                    cancellationFactors = listOf(
                        "Concentrated structural power — the caution is about tone, not outcome."
                    )
                ))
            }
        }

        // Sakata Yoga (Nabhasa version) - Planets in 1st and 7th only, or 4th and 10th only
        val oppositeKendraPairs = listOf(setOf(1, 7), setOf(4, 10))

        for (pair in oppositeKendraPairs) {
            val planetsInPair = planetPositions.filter { it.house in pair }
            val planetsElsewhere = planetPositions.filter { it.house !in pair }

            if (planetsInPair.size >= 5 && planetsElsewhere.size <= 2) {
                yogas.add(Yoga(
                    name = "Sakata Yoga (Nabhasa)",
                    sanskritName = "शकट योग (नभस)",
                    category = YogaCategory.NABHASA_YOGA,
                    planets = planetsInPair.map { it.planet },
                    houses = pair.toList(),
                    description = "Your planets sit in opposite corners of the chart, so your fortunes rock " +
                        "like a cart.",
                    effects = "What this describes is a life of losing and regaining rather than " +
                        "climbing steadily: money goes and comes back, position goes and comes " +
                        "back, and the recovery is as reliable as the fall. Knowing that changes " +
                        "how you handle the down half. What it costs is the ability to plan more " +
                        "than a few years ahead.",
                    strength = YogaStrength.MODERATE,
                    strengthPercentage = 60.0,
                    isAuspicious = false,
                    activationPeriod = "Loss and recovery alternate here rather than resolving — expect both, in " +
                        "order.",
                    cancellationFactors = listOf(
                        "Jupiter present or aspecting shortens the down half considerably.",
                        "The recovery in this pattern is as structural as the loss — it is not luck."
                    )
                ))
            }
        }

        return yogas
    }

    private fun evaluateShringatakaNaukaYogas(
        planetPositions: List<PlanetPosition>,
        occupiedHouses: List<Int>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Shringataka Yoga - Planets in trikonas only (1, 5, 9)
        val trikonas = setOf(1, 5, 9)
        val planetsInTrikonas = planetPositions.filter { it.house in trikonas }

        if (planetsInTrikonas.size >= 5 && occupiedHouses.all { it in trikonas }) {
            yogas.add(Yoga(
                name = "Shringataka Yoga",
                sanskritName = "शृंगाटक योग",
                category = YogaCategory.NABHASA_YOGA,
                planets = planetsInTrikonas.map { it.planet },
                houses = trikonas.toList(),
                description = "Your planets cluster in the three fortune houses: the chart is built to " +
                    "favour you.",
                effects = "This is one of the genuinely good configurations — you are well liked, " +
                    "trusted with other people's protection, and effective in a fight you did not " +
                    "start. Marriage usually goes well. It carries real Raja Yoga potential, and " +
                    "the trap that comes with it: fortune this reliable makes you a poor judge of " +
                    "how much of it was your own doing.",
                strength = YogaStrength.VERY_STRONG,
                strengthPercentage = 85.0,
                isAuspicious = true,
                activationPeriod = "The periods of the planets in your fortune houses are when this delivers.",
                cancellationFactors = listOf(
                    "The trinal houses are the most favourable placement in the chart — little offsets this.",
                    "Strong planets here build toward genuine Raja Yoga; check them individually."
                )
            ))
        }

        // Nauka Yoga - All planets in 7 consecutive houses starting from lagna
        val consecutiveFrom1 = (1..7).toSet()
        val planetsInConsecutive = planetPositions.filter { it.house in consecutiveFrom1 }

        if (planetsInConsecutive.size >= 6 && occupiedHouses.all { it in consecutiveFrom1 }) {
            yogas.add(Yoga(
                name = "Nauka Yoga",
                sanskritName = "नौका योग",
                category = YogaCategory.NABHASA_YOGA,
                planets = planetsInConsecutive.map { it.planet },
                houses = occupiedHouses,
                description = "Your planets run in a row from the ascendant, pointed one way like a boat.",
                effects = "There is clear direction here and a first half of life that does most of the " +
                    "work — the classics attach water, shipping and travel to it, often " +
                    "literally. Wealth accumulates. The old texts are blunt about the methods, " +
                    "and the honest modern version is that this configuration will take the " +
                    "available route rather than the correct one unless you decide otherwise.",
                strength = YogaStrength.MODERATE,
                strengthPercentage = 65.0,
                isAuspicious = false,
                activationPeriod = "The first half of your life carries the momentum in this configuration.",
                cancellationFactors = listOf(
                    "Shipping, travel and trade turn this into a straightforward asset.",
                    "The method is the thing to watch here, not the outcome."
                )
            ))
        }

        // Kuta Yoga - All planets in the last 7 houses (6-12)
        val lastHalf = (6..12).toSet()
        val planetsInLastHalf = planetPositions.filter { it.house in lastHalf }

        if (planetsInLastHalf.size >= 6 && occupiedHouses.all { it in lastHalf }) {
            yogas.add(Yoga(
                name = "Kuta Yoga",
                sanskritName = "कूट योग",
                category = YogaCategory.NABHASA_YOGA,
                planets = planetsInLastHalf.map { it.planet },
                houses = occupiedHouses,
                description = "Your planets are massed in the back half of the chart, so the second half of " +
                    "life is heavier.",
                effects = "The classical reading of this is severe — prisons, forts, isolation, " +
                    "estrangement — and what survives translation is a life weighted toward " +
                    "institutions, distance from family, and difficulty that arrives later rather " +
                    "than earlier. It suits people who work where others will not. The warning " +
                    "worth keeping is about isolation becoming a habit rather than a " +
                    "circumstance.",
                strength = YogaStrength.WEAK,
                strengthPercentage = 45.0,
                isAuspicious = false,
                activationPeriod = "Later periods are the demanding ones here, and worth preparing for while " +
                    "they are still ahead.",
                cancellationFactors = listOf(
                    "Benefics among those houses change this substantially.",
                    "Institutional and remote work converts most of it into a career rather than a hardship."
                )
            ))
        }

        return yogas
    }

    private fun evaluateYupaShaktiYogas(
        planetPositions: List<PlanetPosition>,
        occupiedHouses: List<Int>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Yupa Yoga - All planets in houses 1, 2, 3, 4
        val yupaHouses = setOf(1, 2, 3, 4)
        if (occupiedHouses.all { it in yupaHouses } && occupiedHouses.size >= 3) {
            val planetsInYupa = planetPositions.filter { it.house in yupaHouses }
            yogas.add(Yoga(
                name = "Yupa Yoga",
                sanskritName = "यूप योग",
                category = YogaCategory.NABHASA_YOGA,
                planets = planetsInYupa.map { it.planet },
                houses = occupiedHouses,
                description = "Your planets cluster in the first four houses: self, money, courage and home " +
                    "carry your life.",
                effects = "Everything here is built from the base up — your own body, your own savings, " +
                    "your own family. It produces discipline, an interest in what things mean " +
                    "rather than what they pay, and a genuinely settled domestic life. The " +
                    "limitation is reach: the outward-facing houses are empty, so recognition has " +
                    "to be sought rather than arriving.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 75.0,
                isAuspicious = true,
                activationPeriod = "Home, family and inner life stay prominent throughout rather than peaking " +
                    "once.",
                cancellationFactors = listOf(
                    "The emphasis is on self, wealth, courage and home — read those four houses closely.",
                    "Regular practice suits this configuration unusually well."
                )
            ))
        }

        // Shara Yoga - All planets in houses 4, 5, 6, 7
        val sharaHouses = setOf(4, 5, 6, 7)
        if (occupiedHouses.all { it in sharaHouses } && occupiedHouses.size >= 3) {
            val planetsInShara = planetPositions.filter { it.house in sharaHouses }
            yogas.add(Yoga(
                name = "Shara Yoga",
                sanskritName = "शर योग",
                category = YogaCategory.NABHASA_YOGA,
                planets = planetsInShara.map { it.planet },
                houses = occupiedHouses,
                description = "Your planets are massed in the houses of home, illness and others, aimed " +
                    "like an arrow.",
                effects = "The classical wording is about hunters and dealing in animals, and what it " +
                    "is pointing at is a life organised around conflict and pursuit — competition " +
                    "is where your energy goes, whether or not you chose the fight. You are " +
                    "effective at it. The cost the old texts name is real: this configuration " +
                    "will cause other people pain and not notice in time.",
                strength = YogaStrength.MODERATE,
                strengthPercentage = 55.0,
                isAuspicious = false,
                activationPeriod = "Competition and conflict stay prominent rather than arriving in one window.",
                cancellationFactors = listOf(
                    "Competitive fields and work with animals both use this well.",
                    "Benefics among these houses moderate the hardness considerably."
                )
            ))
        }

        // Shakti Yoga - All planets in houses 7, 8, 9, 10
        val shaktiHouses = setOf(7, 8, 9, 10)
        if (occupiedHouses.all { it in shaktiHouses } && occupiedHouses.size >= 3) {
            val planetsInShakti = planetPositions.filter { it.house in shaktiHouses }
            yogas.add(Yoga(
                name = "Shakti Yoga",
                sanskritName = "शक्ति योग",
                category = YogaCategory.NABHASA_YOGA,
                planets = planetsInShakti.map { it.planet },
                houses = occupiedHouses,
                description = "Your planets are massed between the seventh and tenth houses, where the " +
                    "chart asks most of you.",
                effects = "The classics read this as obstruction — poverty, lethargy, a long life spent " +
                    "pushing uphill — and the usable version is that partnership and career both " +
                    "take more effort here than they do for others, and start late. Persistence " +
                    "is not advice in this configuration, it is the only mechanism that works. " +
                    "What it builds, it keeps.",
                strength = YogaStrength.WEAK,
                strengthPercentage = 45.0,
                isAuspicious = false,
                activationPeriod = "Partnership and career are where the resistance sits, and where the periods " +
                    "land.",
                cancellationFactors = listOf(
                    "Benefics in these houses change the outlook markedly.",
                    "The returns here are late rather than absent — that distinction is the whole reading."
                )
            ))
        }

        // Danda Yoga - All planets in houses 10, 11, 12, 1
        val dandaHouses = setOf(10, 11, 12, 1)
        if (occupiedHouses.all { it in dandaHouses } && occupiedHouses.size >= 3) {
            val planetsInDanda = planetPositions.filter { it.house in dandaHouses }
            yogas.add(Yoga(
                name = "Danda Yoga",
                sanskritName = "दण्ड योग",
                category = YogaCategory.NABHASA_YOGA,
                planets = planetsInDanda.map { it.planet },
                houses = occupiedHouses,
                description = "Your planets run from the career house round to the ascendant: authority " +
                    "without a support system.",
                effects = "The classical reading is harsh — cut off from relatives, without children, " +
                    "serving others — and the recognisable modern shape is someone who holds real " +
                    "position and has nobody at home to tell about it. Work absorbs what family " +
                    "would have. It is the loneliest of these configurations and the most " +
                    "correctable, because the cost is in a choice rather than in the chart.",
                strength = YogaStrength.WEAK,
                strengthPercentage = 50.0,
                isAuspicious = false,
                activationPeriod = "Career periods deliver here while the personal ones ask questions — expect " +
                    "the split.",
                cancellationFactors = listOf(
                    "Strong planets in these houses give genuine authority, which is the upside of the same shape.",
                    "The family strain is the part that responds to deliberate effort."
                )
            ))
        }

        return yogas
    }

    private fun evaluateVajraYavaYogas(
        planetPositions: List<PlanetPosition>,
        occupiedHouses: List<Int>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Vajra Yoga - Benefics in 1st and 7th, Malefics in 4th and 10th
        val beneficPlanets = listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)
        val maleficPlanets = listOf(Planet.SUN, Planet.MARS, Planet.SATURN)

        val beneficsIn1And7 = planetPositions.filter {
            it.planet in beneficPlanets && it.house in listOf(1, 7)
        }
        val maleficsIn4And10 = planetPositions.filter {
            it.planet in maleficPlanets && it.house in listOf(4, 10)
        }

        if (beneficsIn1And7.isNotEmpty() && maleficsIn4And10.isNotEmpty() &&
            beneficsIn1And7.size >= 2 && maleficsIn4And10.size >= 2) {
            yogas.add(Yoga(
                name = "Vajra Yoga",
                sanskritName = "वज्र योग",
                category = YogaCategory.NABHASA_YOGA,
                planets = (beneficsIn1And7 + maleficsIn4And10).map { it.planet },
                houses = listOf(1, 4, 7, 10),
                description = "Benefics hold the ends of your chart and malefics the middle: good start, " +
                    "hard middle, good finish.",
                effects = "Youth goes well, the middle years are where the bills arrive, and the last " +
                    "stretch is comfortable again — that shape is worth knowing in advance, " +
                    "because the middle is survivable if you were expecting it. Courage and " +
                    "appearance both come easily here. Most of what this configuration costs is " +
                    "spent between about thirty and fifty.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 70.0,
                isAuspicious = true,
                activationPeriod = "The beginning and end of life run easily; the middle stretch is the " +
                    "demanding one.",
                cancellationFactors = listOf(
                    "The difficult middle is timed rather than permanent — plan the finances around it.",
                    "Benefic periods falling in the middle years shorten the hard stretch considerably."
                )
            ))
        }

        // Yava Yoga - Malefics in 1st and 7th, Benefics in 4th and 10th
        val maleficsIn1And7 = planetPositions.filter {
            it.planet in maleficPlanets && it.house in listOf(1, 7)
        }
        val beneficsIn4And10 = planetPositions.filter {
            it.planet in beneficPlanets && it.house in listOf(4, 10)
        }

        if (maleficsIn1And7.isNotEmpty() && beneficsIn4And10.isNotEmpty() &&
            maleficsIn1And7.size >= 2 && beneficsIn4And10.size >= 2) {
            yogas.add(Yoga(
                name = "Yava Yoga",
                sanskritName = "यव योग",
                category = YogaCategory.NABHASA_YOGA,
                planets = (maleficsIn1And7 + beneficsIn4And10).map { it.planet },
                houses = listOf(1, 4, 7, 10),
                description = "Malefics hold the ends of your chart and benefics the middle: hard start, " +
                    "good middle, quiet finish.",
                effects = "The peak of this life is in the middle — that is when the money, the " +
                    "position and the generosity all arrive, and it is the window to build in. " +
                    "Early years are lean and the last stretch asks for care. You give away a lot " +
                    "when you have it, which is both the best thing about this configuration and " +
                    "the reason the end needs planning.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 70.0,
                isAuspicious = true,
                activationPeriod = "The middle years are the prosperous stretch here — the beginning and end are " +
                    "leaner.",
                cancellationFactors = listOf(
                    "This is the mirror of Vajra: the good stretch is the middle rather than the ends.",
                    "What gets saved during the peak decides how the last stretch reads."
                )
            ))
        }

        return yogas
    }

    private fun evaluateKamalaVapiYogas(
        planetPositions: List<PlanetPosition>,
        occupiedHouses: List<Int>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Kamala Yoga - All planets in 4 kendras only
        val kendras = setOf(1, 4, 7, 10)
        if (occupiedHouses.all { it in kendras } && occupiedHouses.size >= 3) {
            val planetsInKendras = planetPositions.filter { it.house in kendras }
            yogas.add(Yoga(
                name = "Kamala Yoga",
                sanskritName = "कमल योग",
                category = YogaCategory.NABHASA_YOGA,
                planets = planetsInKendras.map { it.planet },
                houses = occupiedHouses,
                description = "All four corners of your chart are occupied: the structure of your life is " +
                    "complete.",
                effects = "This is one of the strongest configurations in the classical list — visible " +
                    "achievement, a lot of it, and a reputation that holds. All four structural " +
                    "houses working means nothing important in your life is unsupported. What it " +
                    "does not supply is modesty, and a chart this well-founded rarely produces " +
                    "someone who knows how unusual it is.",
                strength = YogaStrength.VERY_STRONG,
                strengthPercentage = 90.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.alwaysOn("the four corners hold the whole way through, and most periods deliver something"),
                cancellationFactors = listOf(
                    "The corners are the pillars of the chart — check whether benefics or malefics hold them before reading this at full strength."
                )
            ))
        }

        // Vapi Yoga - All planets in houses other than kendras (2,3,5,6,8,9,11,12)
        val nonKendras = setOf(2, 3, 5, 6, 8, 9, 11, 12)
        if (occupiedHouses.all { it in nonKendras } && occupiedHouses.size >= 5) {
            val planetsInNonKendras = planetPositions.filter { it.house in nonKendras }
            yogas.add(Yoga(
                name = "Vapi Yoga",
                sanskritName = "वापी योग",
                category = YogaCategory.NABHASA_YOGA,
                planets = planetsInNonKendras.map { it.planet },
                houses = occupiedHouses,
                description = "Every planet avoids the four corners, so your strength is held rather than " +
                    "displayed.",
                effects = "You accumulate — money, skill, comfort — and you do it without being the " +
                    "visible one, which is exactly why it accumulates. The supporting roles suit " +
                    "you and pay better than the front-facing ones would. The cost is " +
                    "recognition: this configuration builds real depth and almost never gets " +
                    "credited for it.",
                strength = YogaStrength.MODERATE,
                strengthPercentage = 65.0,
                isAuspicious = true,
                activationPeriod = "Wealth builds steadily here rather than arriving in one visible period.",
                cancellationFactors = listOf(
                    "No corner strength, but the supporting houses are active — this is quiet success rather than none.",
                    "Recognition has to be asked for in this configuration; it does not arrive."
                )
            ))
        }

        return yogas
    }

    // ==================== DALA YOGAS ====================

    private fun evaluateDalaYogas(
        planetPositions: List<PlanetPosition>,
        occupiedHouses: List<Int>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val beneficPlanets = listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)
        val maleficPlanets = listOf(Planet.SUN, Planet.MARS, Planet.SATURN)

        // Mala/Srik Yoga - All benefics in kendras
        val beneficsInKendras = planetPositions.filter {
            it.planet in beneficPlanets && it.house in listOf(1, 4, 7, 10)
        }

        if (beneficsInKendras.size >= 3) {
            yogas.add(Yoga(
                name = "Mala Yoga (Srik)",
                sanskritName = "माला योग (स्रिक्)",
                category = YogaCategory.NABHASA_YOGA,
                planets = beneficsInKendras.map { it.planet },
                houses = beneficsInKendras.map { it.house }.distinct(),
                description = "${beneficsInKendras.size} benefics hold the corners of your chart, strung " +
                    "across it like a garland.",
                effects = "Comfort is structural here rather than earned: vehicles, clothes, food, a " +
                    "good marriage, and a general absence of the emergencies other people spend " +
                    "their twenties on. It is a pleasant chart to live in. The risk is exactly " +
                    "that — you have had less practice at difficulty than your peers, and the " +
                    "first real one lands hard.",
                strength = YogaStrength.VERY_STRONG,
                strengthPercentage = 85.0,
                isAuspicious = true,
                activationPeriod = "The periods of the benefics in your corners are when the comfort is most " +
                    "obvious.",
                cancellationFactors = listOf(
                    "Benefics in the corners is among the most favourable placements there is.",
                    "What this does not build is tolerance for difficulty."
                )
            ))
        }

        // Sarpa/Bhujanga Yoga - All malefics in kendras
        val maleficsInKendras = planetPositions.filter {
            it.planet in maleficPlanets && it.house in listOf(1, 4, 7, 10)
        }

        if (maleficsInKendras.size >= 3) {
            yogas.add(Yoga(
                name = "Sarpa Yoga (Bhujanga)",
                sanskritName = "सर्प योग (भुजंग)",
                category = YogaCategory.NABHASA_YOGA,
                planets = maleficsInKendras.map { it.planet },
                houses = maleficsInKendras.map { it.house }.distinct(),
                description = "${maleficsInKendras.size} malefics hold the corners of your chart, so the " +
                    "structure itself is hostile.",
                effects = "The classics are unsparing about this one, and the honest reading is that " +
                    "the four houses that usually provide a floor are instead providing pressure " +
                    "— you depend on other people more than you want to, and the obstacles are " +
                    "structural rather than episodic. What it builds in the people who get " +
                    "through it is a will that nothing later can dent. Jupiter's involvement is " +
                    "the thing to look for.",
                strength = YogaStrength.WEAK,
                strengthPercentage = 40.0,
                isAuspicious = false,
                activationPeriod = "The periods of the malefics in your corners are the demanding stretches.",
                cancellationFactors = listOf(
                    "Jupiter's aspect on the corners is the single biggest relief available here.",
                    "Malefics in the corners also produce endurance — this is not only a cost."
                )
            ))
        }

        return yogas
    }

    // ==================== ASHRAYA YOGAS ====================

    private fun evaluateAshrayaYogas(
        planetPositions: List<PlanetPosition>,
        chart: VedicChart
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val ascendantSign = ZodiacSign.fromLongitude(chart.ascendant)
        val moonSign = planetPositions.find { it.planet == Planet.MOON }
            ?.let { ZodiacSign.fromLongitude(it.longitude) }

        // Check all planets' signs
        val planetSigns = planetPositions.map { ZodiacSign.fromLongitude(it.longitude) }

        val movableSigns = listOf(ZodiacSign.ARIES, ZodiacSign.CANCER, ZodiacSign.LIBRA, ZodiacSign.CAPRICORN)
        val fixedSigns = listOf(ZodiacSign.TAURUS, ZodiacSign.LEO, ZodiacSign.SCORPIO, ZodiacSign.AQUARIUS)
        val dualSigns = listOf(ZodiacSign.GEMINI, ZodiacSign.VIRGO, ZodiacSign.SAGITTARIUS, ZodiacSign.PISCES)

        // Count planets by sign type
        val inMovable = planetSigns.count { it in movableSigns }
        val inFixed = planetSigns.count { it in fixedSigns }
        val inDual = planetSigns.count { it in dualSigns }

        // Bhagya Yoga - Majority in movable with lagna/Moon also movable
        if (inMovable >= 5 && (ascendantSign in movableSigns || moonSign in movableSigns)) {
            yogas.add(Yoga(
                name = "Chara Bhagya Yoga",
                sanskritName = "चर भाग्य योग",
                category = YogaCategory.NABHASA_YOGA,
                planets = planetPositions.filter {
                    ZodiacSign.fromLongitude(it.longitude) in movableSigns
                }.map { it.planet },
                houses = emptyList(),
                description = "Most of your planets, your ascendant and your Moon are all in movable signs: " +
                    "you move for a living.",
                effects = "Fortune here follows movement — new places, new ventures, new starts — and " +
                    "staying put costs you money rather than saving it. You act before you have " +
                    "finished thinking and you are usually right. The cost is the count of " +
                    "unfinished things behind you, some of which would have worked with another " +
                    "six months.",
                strength = YogaStrength.MODERATE,
                strengthPercentage = 70.0,
                isAuspicious = true,
                activationPeriod = "Movement is what opens things up here, so the periods that look disruptive " +
                    "are the productive ones.",
                cancellationFactors = listOf(
                    "Cardinal energy dominates the chart — travel and change genuinely favour you.",
                    "What is missing is follow-through, and only an external commitment supplies it."
                )
            ))
        }

        // Sthira Bhagya Yoga - Majority in fixed with lagna/Moon also fixed
        if (inFixed >= 5 && (ascendantSign in fixedSigns || moonSign in fixedSigns)) {
            yogas.add(Yoga(
                name = "Sthira Bhagya Yoga",
                sanskritName = "स्थिर भाग्य योग",
                category = YogaCategory.NABHASA_YOGA,
                planets = planetPositions.filter {
                    ZodiacSign.fromLongitude(it.longitude) in fixedSigns
                }.map { it.planet },
                houses = emptyList(),
                description = "Most of your planets, your ascendant and your Moon are all in fixed signs: " +
                    "you build slowly.",
                effects = "Wealth arrives here by accumulation rather than in events, and the " +
                    "foundations you lay outlast the people who laid faster ones. Determination " +
                    "is not something you have to summon. The cost is timing: you will hold a " +
                    "position past the point where holding it helps, because letting go feels " +
                    "like losing.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 75.0,
                isAuspicious = true,
                activationPeriod = "Patience is what releases this — the returns are late and they hold.",
                cancellationFactors = listOf(
                    "Fixed energy dominates the chart, so persistence is genuinely rewarded here.",
                    "Knowing when to stop is the one thing this configuration does not supply."
                )
            ))
        }

        // Dwiswabhava Bhagya Yoga - Majority in dual with lagna/Moon also dual
        if (inDual >= 5 && (ascendantSign in dualSigns || moonSign in dualSigns)) {
            yogas.add(Yoga(
                name = "Dwiswabhava Bhagya Yoga",
                sanskritName = "द्विस्वभाव भाग्य योग",
                category = YogaCategory.NABHASA_YOGA,
                planets = planetPositions.filter {
                    ZodiacSign.fromLongitude(it.longitude) in dualSigns
                }.map { it.planet },
                houses = emptyList(),
                description = "Most of your planets, your ascendant and your Moon are all in dual signs: " +
                    "you change shape to fit.",
                effects = "Several skills, several directions and a fortune that rises and falls with " +
                    "which one you are currently pursuing — that is the pattern here. You are " +
                    "genuinely resourceful and hard to corner. What it costs is accumulation: " +
                    "nothing compounds because nothing runs long enough, and that is the only " +
                    "thing worth fixing.",
                strength = YogaStrength.MODERATE,
                strengthPercentage = 70.0,
                isAuspicious = true,
                activationPeriod = "Adaptability is what opens things up here, period by period.",
                cancellationFactors = listOf(
                    "Mutable energy dominates the chart, so versatility is the real strength.",
                    "Picking one thing for five years would change the whole reading."
                )
            ))
        }

        return yogas
    }
}
