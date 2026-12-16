package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import kotlin.math.abs

/**
 * Nabhasa Yoga Evaluator - Pattern-Based Planetary Combinations
 *
 * Nabhasa (celestial/sky) Yogas are based on the overall pattern of planets
 * in the chart rather than specific house lords. They are divided into:
 * 1. Akriti (shape) yogas based on planetary distribution
 * 2. Sankhya (number) yogas based on planet counts in houses
 * 3. Ashraya (base) yogas based on sign/element distribution
 *
 * Types evaluated:
 * - Yava (Barley) - Planets spread with gap in middle
 * - Shringataka (Triangle) - Planets in 1, 5, 9 or 4, 8, 12
 * - Gada (Mace) - Planets in two adjacent Kendras
 * - Shakata (Cart) - Planets only in 1 and 7
 * - Rajju (Rope) - Planets only in movable signs
 * - Musala (Pestle) - Planets only in fixed signs
 * - Nala (Reed) - Planets only in dual signs
 * - Kedara (Field) - Planets in 4 houses
 * - Shoola (Trident) - Planets in 3 consecutive houses
 * - Yuga (Age) - Planets in 2 houses
 * - Gola (Sphere) - Planets in 1 house
 * - Veena (Lute) - Planets in 7 consecutive houses
 *
 * Based on:
 * - Brihat Parasara Hora Shastra (BPHS), Chapter 35
 * - Saravali
 *
 * @author JyotishSakha
 */
class NabhasaYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.NABHASA_YOGA

    override fun evaluate(context: YogaContext): List<Yoga> {
        val chart = context.wholeSignChart
        val yogas = mutableListOf<Yoga>()

        // Get occupied houses (excluding Rahu/Ketu for some calculations)
        val mainPlanets = listOf(Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY,
            Planet.JUPITER, Planet.VENUS, Planet.SATURN)
        val occupiedHouses = chart.planetPositions
            .filter { it.planet in mainPlanets }
            .map { it.house }
            .distinct()
            .sorted()

        // Check Sankhya Yogas (based on number of occupied houses)
        evaluateSankhyaYoga(chart, occupiedHouses)?.let { yogas.add(it) }

        // Check Akriti (shape) Yogas
        evaluateYavaYoga(chart, occupiedHouses)?.let { yogas.add(it) }
        evaluateShringatakaYoga(chart, occupiedHouses)?.let { yogas.add(it) }
        evaluateGadaYoga(chart, occupiedHouses)?.let { yogas.add(it) }
        evaluateShakatYoga(chart, occupiedHouses)?.let { yogas.add(it) }
        evaluateShoolaYoga(chart, occupiedHouses)?.let { yogas.add(it) }
        evaluateVeenaYoga(chart, occupiedHouses)?.let { yogas.add(it) }

        // Check Ashraya (sign quality) Yogas
        yogas.addAll(evaluateAshrayaYogas(chart))

        return YogaHelpers.applyShadbalaToYogas(yogas, context)
    }

    /**
     * Sankhya Yogas based on number of occupied houses (1 to 7)
     */
    private fun evaluateSankhyaYoga(chart: VedicChart, occupiedHouses: List<Int>): Yoga? {
        val count = occupiedHouses.size
        if (count < 1 || count > 7) return null
        
        val baseStrength = 50.0 + (12 - count) * 3.0

        return when (count) {
            1 -> Yoga(
                name = "Gola Sankhya Yoga",
                sanskritName = "Gola Yoga",
                category = YogaCategory.NABHASA_YOGA,
                planets = emptyList(),
                houses = occupiedHouses,
                description = "Every planet you have is packed into a single house, so your whole life " +
                    "pushes on one point.",
                effects = "One area of life carries everything: your talent, your attention and your " +
                    "difficulty are all in the same place. That makes you formidable there and " +
                    "oddly absent everywhere else, and early life is usually hard because nothing " +
                    "is spread out enough to cushion a setback. What rescues this chart is " +
                    "choosing that house deliberately instead of being dragged around by it.",
                strength = YogaHelpers.strengthFromPercentage(baseStrength),
                strengthPercentage = baseStrength,
                isAuspicious = occupiedHouses.first() in listOf(1, 2, 5, 9, 10, 11),
                activationPeriod = "Not a window you wait for: every period returns you to the same ground, " +
                    "because every planet is standing on it.",
                cancellationFactors = listOf(
                    "Everything turns on which house this is and whether its lord is strong."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_SANKHYA_GOLA,
                descriptionKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_CAT_NABHASA, // Placeholder or specific
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_SANKHYA_GOLA
            )
            2 -> Yoga(
                name = "Yuga Sankhya Yoga",
                sanskritName = "Yuga Yoga",
                category = YogaCategory.NABHASA_YOGA,
                planets = emptyList(),
                houses = occupiedHouses,
                description = "All seven planets sit in just two houses, so life narrows to two themes and " +
                    "ignores the rest.",
                effects = "Two areas take up all the room and the remainder of the chart stays quiet, " +
                    "which makes your life unconventional almost by default — the ordinary spread " +
                    "of concerns is simply not there, and people find you hard to place. " +
                    "Religion, philosophy or a single consuming interest usually fills the gap. " +
                    "The cost is a narrow base: when both of these areas are strained at once " +
                    "there is nothing else to stand on.",
                strength = YogaHelpers.strengthFromPercentage(baseStrength),
                strengthPercentage = baseStrength,
                isAuspicious = true,
                activationPeriod = "Not a window you wait for: the narrowing is permanent, and each period " +
                    "intensifies one of the two themes rather than adding a third.",
                cancellationFactors = listOf(
                    "Which two houses these are decides whether the narrowness is a strength or a trap."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_SANKHYA_YUGA,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_SANKHYA_YUGA
            )
            3 -> Yoga(
                name = "Shoola Sankhya Yoga",
                sanskritName = "Shoola Yoga",
                category = YogaCategory.NABHASA_YOGA,
                planets = emptyList(),
                houses = occupiedHouses,
                description = "Your planets occupy three houses, which gives your life a point and a sharp " +
                    "edge.",
                effects = "Concentration like this makes you effective in a fight and impatient outside " +
                    "one: you push where other people hesitate, you win through direct " +
                    "competition, and you accumulate more opposition than you notice. The cost is " +
                    "bluntness, because the same force that gets the result makes enemies of " +
                    "people who would have helped.",
                strength = YogaHelpers.strengthFromPercentage(baseStrength),
                strengthPercentage = baseStrength,
                isAuspicious = true,
                activationPeriod = "Not a window you wait for: the force is always on, and the periods of the " +
                    "planets involved are when it is hardest to restrain.",
                cancellationFactors = listOf(
                    "Benefic aspects on these three houses soften the edge without dulling the drive."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_SANKHYA_SHOOLA,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_SANKHYA_SHOOLA
            )
            4 -> Yoga(
                name = "Kedara Sankhya Yoga",
                sanskritName = "Kedara Yoga",
                category = YogaCategory.NABHASA_YOGA,
                planets = emptyList(),
                houses = occupiedHouses,
                description = "Four houses hold all your planets, which makes for steady, unspectacular " +
                    "progress.",
                effects = "Your life builds slowly on ground you can actually work — property, land, " +
                    "food, trade, anything that produces something tangible — and you are useful " +
                    "to people and mostly honest about it. The cost is pace: nothing here arrives " +
                    "quickly, so you will watch flashier people pass you and have to keep working " +
                    "anyway.",
                strength = YogaHelpers.strengthFromPercentage(baseStrength),
                strengthPercentage = baseStrength,
                isAuspicious = true,
                activationPeriod = "Not a window you wait for: this is a slow accumulation rather than an event, " +
                    "and the good periods add to it rather than announce it.",
                cancellationFactors = listOf(
                    "An afflicted lord of any of the four houses slows an already slow build."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_SANKHYA_KEDARA,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_SANKHYA_KEDARA
            )
            5 -> Yoga(
                name = "Pasa Sankhya Yoga",
                sanskritName = "Pasa Yoga",
                category = YogaCategory.NABHASA_YOGA,
                planets = emptyList(),
                houses = occupiedHouses,
                description = "Your planets sit in five houses, so you are held in place by the people " +
                    "around you.",
                effects = "Family, friends and obligations surround you, and your income comes through " +
                    "them by legitimate and slightly laborious means; you are rarely alone. The " +
                    "cost is the one the name warns about, since pasa means a noose: the network " +
                    "that supports you also ties you, and leaving any part of it is harder than " +
                    "it should be.",
                strength = YogaHelpers.strengthFromPercentage(baseStrength),
                strengthPercentage = baseStrength,
                isAuspicious = true,
                activationPeriod = "Not a window you wait for: the ties are constant, and the periods of these " +
                    "planets tighten or loosen them rather than cut them.",
                cancellationFactors = listOf(
                    "How free this feels depends entirely on whether the people around you are worth it."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_SANKHYA_PASA,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_SANKHYA_PASA
            )
            6 -> Yoga(
                name = "Damini Sankhya Yoga",
                sanskritName = "Damini Yoga",
                category = YogaCategory.NABHASA_YOGA,
                planets = emptyList(),
                houses = occupiedHouses,
                description = "Six houses hold your planets, and what you have tends to end up with other " +
                    "people.",
                effects = "You are generous in a way people remember, you are useful, and a reputation " +
                    "builds out of that rather than out of ambition, with your intelligence going " +
                    "mostly towards other people's problems. The cost is that the giving does not " +
                    "track what you can afford, so you are known for being helpful more often " +
                    "than you are comfortable.",
                strength = YogaHelpers.strengthFromPercentage(baseStrength),
                strengthPercentage = baseStrength,
                isAuspicious = true,
                activationPeriod = "Not a window you wait for: the disposition is permanent, and the good " +
                    "periods simply give you more to hand out.",
                cancellationFactors = listOf(
                    "Nothing here limits the generosity for you, so the limit has to be set deliberately."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_SANKHYA_DAMINI,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_SANKHYA_DAMINI
            )
            7 -> Yoga(
                name = "Vallaki Sankhya Yoga",
                sanskritName = "Vallaki Yoga",
                category = YogaCategory.NABHASA_YOGA,
                planets = emptyList(),
                houses = occupiedHouses,
                description = "Your planets are spread across seven houses, so life is varied and rarely " +
                    "lands heavily.",
                effects = "Wide distribution gives you a light temperament and genuine artistic feeling " +
                    "— music, movement, performance, anything where enjoyment is the point — and " +
                    "nothing hits hard enough to flatten you. The cost is dispersal: attention is " +
                    "spread thin enough that depth is difficult, and you would usually rather " +
                    "enjoy something than master it.",
                strength = YogaHelpers.strengthFromPercentage(baseStrength),
                strengthPercentage = baseStrength,
                isAuspicious = true,
                activationPeriod = "Not a window you wait for: the spread is the chart's shape, and each period " +
                    "lights a different part of it.",
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_SANKHYA_VALLAKI,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_SANKHYA_VALLAKI
            )
            else -> null
        }
    }

    /**
     * Yava Yoga - Barley shape, planets concentrated at ends
     */
    private fun evaluateYavaYoga(chart: VedicChart, occupiedHouses: List<Int>): Yoga? {
        if (occupiedHouses.size < 5) return null

        // Check for barley shape: more planets at the edges, fewer in middle
        val firstQuarter = occupiedHouses.count { it in 1..3 }
        val lastQuarter = occupiedHouses.count { it in 10..12 }
        val middleTwo = occupiedHouses.count { it in 4..9 }

        if (firstQuarter >= 2 && lastQuarter >= 2 && middleTwo < (firstQuarter + lastQuarter)) {
            val strength = 55.0
            return Yoga(
                name = "Yava Yoga",
                sanskritName = "Yava Yoga",
                category = YogaCategory.NABHASA_YOGA,
                planets = emptyList(),
                houses = occupiedHouses,
                description = "Your chart is thin at both ends and full in the middle, and so is the life.",
                effects = "The middle years carry the substance: early life is modest, the productive " +
                    "stretch is genuinely productive, and the later part thins out again, with " +
                    "much of what you earn going outward because generosity is natural to you. " +
                    "The cost is that the good years have to fund the ones on either side of " +
                    "them, and they are easy to spend as though they were permanent.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = "Not a window you wait for: the shape is fixed, and the middle of life is " +
                    "where it pays.",
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_YAVA,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_YAVA
            )
        }

        return null
    }

    /**
     * Shringataka Yoga - Triangle pattern (1,5,9 or 4,8,12)
     */
    private fun evaluateShringatakaYoga(chart: VedicChart, occupiedHouses: List<Int>): Yoga? {
        val trikona = setOf(1, 5, 9)
        val dusthana = setOf(4, 8, 12)

        val trikonaCount = occupiedHouses.count { it in trikona }
        val dusthanaCount = occupiedHouses.count { it in dusthana }

        if (trikonaCount >= 3 && trikonaCount == occupiedHouses.size) {
            return Yoga(
                name = "Shringataka Yoga (Trikona)",
                sanskritName = "Shringataka Yoga",
                category = YogaCategory.NABHASA_YOGA,
                planets = emptyList(),
                houses = occupiedHouses,
                description = "All your planets sit in the three houses of fortune, which is about as clean " +
                    "as a chart gets.",
                effects = "Self, creativity and belief hold everything between them, so effort turns " +
                    "into result with less friction than most people meet and older credit " +
                    "appears to be paying out. The cost is the cost of easy ground: nothing has " +
                    "forced you to build resilience, so the first real reversal lands harder on " +
                    "you than it would on someone who has been losing all along.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 75.0,
                isAuspicious = true,
                activationPeriod = "Not a window you wait for: the fortune is structural, and the periods of " +
                    "these planets are when it is most obvious.",
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_SHRINGATAKA,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_SHRINGATAKA
            )
        }

        if (dusthanaCount >= 3) {
            return Yoga(
                name = "Shringataka Yoga (Dusthana)",
                sanskritName = "Shringataka Yoga",
                category = YogaCategory.NABHASA_YOGA,
                planets = emptyList(),
                houses = occupiedHouses,
                description = "All your planets sit in the three hardest houses, which is a difficult start " +
                    "and a deep one.",
                effects = "Home, upheaval and loss hold the whole chart, so early life is genuinely " +
                    "testing and security arrives late if it arrives. What it buys is depth, " +
                    "because you understand what most people are protected from, and medicine, " +
                    "research, institutional work and contemplative life fit you properly. The " +
                    "cost is that the lesson keeps being re-taught, and comfort feels suspect " +
                    "even when it is real.",
                strength = YogaStrength.MODERATE,
                strengthPercentage = 45.0,
                isAuspicious = false,
                activationPeriod = "Not a window you wait for: this is the ground you stand on, and the hardest " +
                    "periods are also the ones that teach.",
                cancellationFactors = listOf(
                    "A strong benefic aspecting these houses takes real weight off without changing the shape of the life."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_SHRINGATAKA,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_SHRINGATAKA
            )
        }

        return null
    }

    /**
     * Gada Yoga - Mace shape, planets in two adjacent Kendras
     */
    private fun evaluateGadaYoga(chart: VedicChart, occupiedHouses: List<Int>): Yoga? {
        val kendraPairs = listOf(
            setOf(1, 4), setOf(4, 7), setOf(7, 10), setOf(10, 1)
        )

        kendraPairs.forEach { pair ->
            val inPair = occupiedHouses.filter { it in pair }
            if (inPair.size >= 4) { // At least 4 planets in adjacent kendras
                return Yoga(
                    name = "Gada Yoga",
                    sanskritName = "Gada Yoga",
                    category = YogaCategory.NABHASA_YOGA,
                    planets = emptyList(),
                    houses = inPair,
                    description = "Your planets are massed in two adjoining angles, which gives you weight " +
                        "to swing.",
                    effects = "Force concentrated in the structural houses of the chart: you get things " +
                        "done by applying pressure, you do well with organised effort and formal " +
                        "occasions, and wealth follows persistence rather than cleverness. The " +
                        "cost is that a mace is not a precise instrument, so you keep pushing in " +
                        "situations that were asking for a lighter hand.",
                    strength = YogaStrength.STRONG,
                    strengthPercentage = 70.0,
                    isAuspicious = true,
                    activationPeriod = "Not a window you wait for: the weight is always there, and the periods " +
                        "of these planets are when you swing it hardest.",
                    cancellationFactors = emptyList(),
                    nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_GADA,
                    effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_GADA
                )
            }
        }

        return null
    }

    /**
     * Shakata Yoga - Cart shape, planets only in 1 and 7 (opposites)
     */
    private fun evaluateShakatYoga(chart: VedicChart, occupiedHouses: List<Int>): Yoga? {
        if (occupiedHouses.containsAll(listOf(1, 7)) && occupiedHouses.all { it == 1 || it == 7 }) {
            return Yoga(
                name = "Shakata Yoga",
                sanskritName = "Shakata Yoga",
                category = YogaCategory.NABHASA_YOGA,
                planets = emptyList(),
                houses = occupiedHouses,
                description = "Everything you have is split between you and whoever you deal with, with " +
                    "nothing in between.",
                effects = "Life turns like a cart wheel, a stretch up and a stretch down, and the " +
                    "rhythm is set by relationships rather than by your own effort: when the " +
                    "partnership is right things move, and when it is not they stop. The cost is " +
                    "that you never fully hold the controls, which makes the low stretches easier " +
                    "to blame on other people than to fix.",
                strength = YogaStrength.MODERATE,
                strengthPercentage = 50.0,
                isAuspicious = false,
                activationPeriod = "Not a window you wait for: the cycle runs continuously, and periods of the " +
                    "seventh-house planets are when the wheel turns fastest.",
                cancellationFactors = listOf(
                    "A Jupiter aspect steadies the swing, so the low stretches stop being the ones that undo you."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_SHAKATA,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_SHAKATA_NABHASA
            )
        }

        return null
    }

    /**
     * Shoola Yoga - Trident, planets in 3 consecutive houses
     */
    private fun evaluateShoolaYoga(chart: VedicChart, occupiedHouses: List<Int>): Yoga? {
        if (occupiedHouses.size != 3) return null

        // Check if all three are consecutive
        val sorted = occupiedHouses.sorted()
        val isConsecutive = (sorted[1] == sorted[0] + 1 && sorted[2] == sorted[1] + 1) ||
                (sorted == listOf(1, 11, 12)) || (sorted == listOf(1, 2, 12))

        if (isConsecutive) {
            return Yoga(
                name = "Shoola Yoga",
                sanskritName = "Shoola Yoga",
                category = YogaCategory.NABHASA_YOGA,
                planets = emptyList(),
                houses = occupiedHouses,
                description = "Your planets sit in three consecutive houses, giving you one direction and " +
                    "real force in it.",
                effects = "A trident is narrow, sharp and effective in a single domain, and that is how " +
                    "you work: you go deep where you go at all, and you are difficult to move " +
                    "once committed. The cost is that everything outside those three houses gets " +
                    "neglected until it turns into a problem, and you can mistake intensity for " +
                    "judgement.",
                strength = YogaStrength.MODERATE,
                strengthPercentage = 55.0,
                isAuspicious = true,
                activationPeriod = "Not a window you wait for: the focus is permanent, and these planets' " +
                    "periods are when it is least negotiable.",
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_SHOOLA,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_SHOOLA
            )
        }

        return null
    }

    /**
     * Veena Yoga - Lute, planets in 7 consecutive houses
     */
    private fun evaluateVeenaYoga(chart: VedicChart, occupiedHouses: List<Int>): Yoga? {
        if (occupiedHouses.size != 7) return null

        val sorted = occupiedHouses.sorted()
        var consecutive = true
        for (i in 0 until sorted.size - 1) {
            if (sorted[i + 1] != sorted[i] + 1) {
                consecutive = false
                break
            }
        }

        if (consecutive) {
            return Yoga(
                name = "Veena Yoga",
                sanskritName = "Veena Yoga",
                category = YogaCategory.NABHASA_YOGA,
                planets = emptyList(),
                houses = occupiedHouses,
                description = "Your planets span seven houses in a row, so the chart has range rather than " +
                    "concentration.",
                effects = "Like a stringed instrument this gives you many notes: real feeling for music " +
                    "and the arts, ease with people, and a temperament most people enjoy being " +
                    "around. The cost is that range is not force, so you can do many things well " +
                    "and will be pressed, repeatedly, to pick one.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 70.0,
                isAuspicious = true,
                activationPeriod = "Not a window you wait for: the range is always available, and different " +
                    "periods bring different parts of it forward.",
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_VEENA,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_VEENA
            )
        }

        return null
    }

    /**
     * Ashraya Yogas - Based on sign qualities (Movable/Fixed/Dual)
     */
    private fun evaluateAshrayaYogas(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val mainPlanets = listOf(Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY,
            Planet.JUPITER, Planet.VENUS, Planet.SATURN)

        val positions = chart.planetPositions.filter { it.planet in mainPlanets }

        // Movable signs: Aries, Cancer, Libra, Capricorn
        val movable = listOf(
            com.jyotish.sakha.core.model.ZodiacSign.ARIES,
            com.jyotish.sakha.core.model.ZodiacSign.CANCER,
            com.jyotish.sakha.core.model.ZodiacSign.LIBRA,
            com.jyotish.sakha.core.model.ZodiacSign.CAPRICORN
        )

        // Fixed signs: Taurus, Leo, Scorpio, Aquarius
        val fixed = listOf(
            com.jyotish.sakha.core.model.ZodiacSign.TAURUS,
            com.jyotish.sakha.core.model.ZodiacSign.LEO,
            com.jyotish.sakha.core.model.ZodiacSign.SCORPIO,
            com.jyotish.sakha.core.model.ZodiacSign.AQUARIUS
        )

        // Dual signs: Gemini, Virgo, Sagittarius, Pisces
        val dual = listOf(
            com.jyotish.sakha.core.model.ZodiacSign.GEMINI,
            com.jyotish.sakha.core.model.ZodiacSign.VIRGO,
            com.jyotish.sakha.core.model.ZodiacSign.SAGITTARIUS,
            com.jyotish.sakha.core.model.ZodiacSign.PISCES
        )

        val movableCount = positions.count { it.sign in movable }
        val fixedCount = positions.count { it.sign in fixed }
        val dualCount = positions.count { it.sign in dual }

        // Rajju Yoga - All planets in movable signs
        if (movableCount == positions.size && positions.isNotEmpty()) {
            yogas.add(Yoga(
                name = "Rajju Yoga",
                sanskritName = "Rajju Yoga",
                category = YogaCategory.NABHASA_YOGA,
                planets = emptyList(),
                houses = positions.map { it.house }.distinct(),
                description = "Every planet you have is in a movable sign, so nothing in this life stays " +
                    "put.",
                effects = "You start things, you travel, you change cities and roles and get away with " +
                    "it, and you adapt faster than people with more stability to protect. The " +
                    "cost is the missing base: you leave before things mature, and the " +
                    "restlessness reads as freedom for a long time before it starts reading as " +
                    "avoidance.",
                strength = YogaStrength.MODERATE,
                strengthPercentage = 55.0,
                isAuspicious = true,
                activationPeriod = "Not a window you wait for: movement is the chart's default, and every period " +
                    "arrives as a change of scene.",
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_RAJJU,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_RAJJU
            ))
        }

        // Musala Yoga - All planets in fixed signs
        if (fixedCount == positions.size && positions.isNotEmpty()) {
            yogas.add(Yoga(
                name = "Musala Yoga",
                sanskritName = "Musala Yoga",
                category = YogaCategory.NABHASA_YOGA,
                planets = emptyList(),
                houses = positions.map { it.house }.distinct(),
                description = "Every planet is in a fixed sign, so what you build stays built and what you " +
                    "decide stays decided.",
                effects = "Durability is the whole character here: wealth accumulates, positions hold, " +
                    "and people rely on you precisely because you do not move. The cost is the " +
                    "same fact seen from inside, since you hold on to what has stopped working " +
                    "and being talked out of anything is nearly impossible.",
                strength = YogaStrength.MODERATE,
                strengthPercentage = 55.0,
                isAuspicious = true,
                activationPeriod = "Not a window you wait for: the steadiness is constant, and periods change " +
                    "what you are holding rather than whether you hold on.",
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_MUSALA,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_MUSALA
            ))
        }

        // Nala Yoga - All planets in dual signs
        if (dualCount == positions.size && positions.isNotEmpty()) {
            yogas.add(Yoga(
                name = "Nala Yoga",
                sanskritName = "Nala Yoga",
                category = YogaCategory.NABHASA_YOGA,
                planets = emptyList(),
                houses = positions.map { it.house }.distinct(),
                description = "Every planet is in a dual sign, so you work by adjusting rather than by " +
                    "forcing.",
                effects = "Versatility is real: you do several things competently, you read a room and " +
                    "adapt to it, and you get further by negotiation than by pressure. The cost " +
                    "is that adapting is also how you avoid deciding, so commitments get deferred " +
                    "and your best work stays unfinished while you keep the options open.",
                strength = YogaStrength.MODERATE,
                strengthPercentage = 55.0,
                isAuspicious = true,
                activationPeriod = "Not a window you wait for: the adaptability is always on, and each period " +
                    "offers a different thing to adapt to.",
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_NALA,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_NALA
            ))
        }

        return yogas
    }
}
