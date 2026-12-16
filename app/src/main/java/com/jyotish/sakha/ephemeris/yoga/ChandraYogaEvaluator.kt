package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.KemadrumaYogaCalculator

/**
 * Chandra (Moon) Yoga Evaluator - Lunar Combinations
 *
 * Chandra Yogas are formed based on the Moon's position and its relationship
 * with other planets. The Moon represents mind, emotions, and public life.
 *
 * This evaluator integrates with the detailed [KemadrumaYogaCalculator]
 * for exhaustive Moon isolation analysis.
 *
 * Types evaluated:
 * 1. Sunafa Yoga - Planet (not Sun) in 2nd from Moon
 * 2. Anafa Yoga - Planet (not Sun) in 12th from Moon
 * 3. Durudhara Yoga - Planets in both 2nd and 12th from Moon
 * 4. Kemadruma Yoga - No planets in 2nd and 12th from Moon (with exhaustive Bhanga analysis)
 * 5. Gaja-Kesari Yoga - Jupiter in Kendra from Moon
 * 6. Adhi Yoga - Benefics in 6, 7, 8 from Moon
 *
 * Based on:
 * - Brihat Parasara Hora Shastra (BPHS), Chapter 36
 * - Phaladeepika, Chapter 4
 *
 * @author JyotishSakha
 */
class ChandraYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.CHANDRA_YOGA

    override fun evaluate(context: YogaContext): List<Yoga> {
        val chart = context.wholeSignChart
        val yogas = mutableListOf<Yoga>()

        val moonPos = context.positionOf(Planet.MOON) ?: return yogas

        // 1-4. Lunar Position Yogas (Sunafa, Anafa, Durudhara, Kemadruma)
        evaluateLunarPositionYogas(chart, moonPos, yogas)

        // 5. Gaja-Kesari Yoga
        evaluateGajaKesariYoga(chart, moonPos)?.let { yogas.add(it) }

        // 6. Adhi Yoga
        evaluateAdhiYoga(chart, moonPos)?.let { yogas.add(it) }

        return YogaHelpers.applyShadbalaToYogas(yogas, context)
    }

    private fun evaluateLunarPositionYogas(chart: VedicChart, moonPos: PlanetPosition, yogas: MutableList<Yoga>) {
        val kemadrumaAnalysis = KemadrumaYogaCalculator.analyzeKemadruma(chart) ?: return

        // Map Kemadruma from detailed calculator
        if (kemadrumaAnalysis.isKemadrumaFormed) {
            val isFullyCancelled = kemadrumaAnalysis.effectiveStatus == KemadrumaYogaCalculator.KemadrumaStatus.FULLY_CANCELLED ||
                                   kemadrumaAnalysis.effectiveStatus == KemadrumaYogaCalculator.KemadrumaStatus.NOT_PRESENT

            val severity = kemadrumaAnalysis.effectiveStatus.severity * 20.0

            yogas.add(Yoga(
                name = if (isFullyCancelled) "Kemadruma Bhanga" else "Kemadruma Yoga",
                sanskritName = "Kemadruma Yoga",
                category = YogaCategory.CHANDRA_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = if (isFullyCancelled)
                    "The Moon stands alone in your chart, but the chart itself answers it."
                else
                    "The Moon stands alone in your chart, with nothing on either side of it.",
                effects = if (isFullyCancelled)
                    "Kemadruma would have left you unsupported at exactly the moments support " +
                        "matters, and other factors in your chart cancel it. What remains is a " +
                        "self-sufficiency you earned rather than inherited, which makes you harder " +
                        "to knock over than people who have always had somebody. The residue is a " +
                        "reluctance to ask, long after asking became easy."
                else
                    "With no planet on either side of the Moon you face things without a buffer: " +
                        "help arrives late, money is unsteady early on, and there is a loneliness " +
                        "here that does not depend on how many people are around. It makes you " +
                        "independent because nothing else was on offer. The cost is that you stop " +
                        "expecting support and then stop noticing it when it is offered.",
                strength = YogaHelpers.strengthFromPercentage(severity.coerceIn(10.0, 100.0)),
                strengthPercentage = severity.coerceIn(10.0, 100.0),
                isAuspicious = isFullyCancelled,
                activationPeriod = "Moon periods are when the isolation, or the strength that came out of it, is " +
                    "most pronounced.",
                cancellationFactors = kemadrumaAnalysis.cancellations.map { it.description },
                detailedResult = kemadrumaAnalysis,
                
                // Add high-precision keys
                nameKey = if (isFullyCancelled) com.jyotish.sakha.core.common.StringKeyMatch.YOGA_KEMADRUMA_BHANGA else com.jyotish.sakha.core.common.StringKeyMatch.YOGA_KEMADRUMA,
                effectsKey = if (isFullyCancelled) com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_KEMADRUMA_BHANGA else com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_KEMADRUMA
            ))
        }

        // Calculate houses from Moon for Sunafa, Anafa, Durudhara
        val houseFromMoon = { pos: PlanetPosition ->
            YogaHelpers.getHouseFrom(pos.sign, moonPos.sign)
        }

        val eligiblePlanets = listOf(Planet.MARS, Planet.MERCURY, Planet.JUPITER, Planet.VENUS, Planet.SATURN)
        val positions = chart.planetPositions.filter { it.planet in eligiblePlanets }

        val planetsIn2nd = positions.filter { houseFromMoon(it) == 2 }
        val planetsIn12th = positions.filter { houseFromMoon(it) == 12 }

        // 1. Sunafa Yoga - Planet in 2nd from Moon
        if (planetsIn2nd.isNotEmpty() && planetsIn12th.isEmpty()) {
            yogas.add(createSunafaYoga(planetsIn2nd, moonPos, chart))
        }

        // 2. Anafa Yoga - Planet in 12th from Moon
        if (planetsIn12th.isNotEmpty() && planetsIn2nd.isEmpty()) {
            yogas.add(createAnafaYoga(planetsIn12th, moonPos, chart))
        }

        // 3. Durudhara Yoga - Planets in both 2nd and 12th
        if (planetsIn2nd.isNotEmpty() && planetsIn12th.isNotEmpty()) {
            yogas.add(createDurudharaYoga(planetsIn2nd, planetsIn12th, moonPos, chart))
        }
    }

    private fun createSunafaYoga(
        planetsIn2nd: List<PlanetPosition>,
        moonPos: PlanetPosition,
        chart: VedicChart
    ): Yoga {
        val planets = planetsIn2nd.map { it.planet }
        val strength = YogaHelpers.calculateYogaStrength(chart, planetsIn2nd + moonPos)

        val effectDetail = when {
            Planet.JUPITER in planets -> "wisdom and wealth"
            Planet.VENUS in planets -> "luxury and relationships"
            Planet.MERCURY in planets -> "business acumen"
            Planet.MARS in planets -> "courage and enterprise"
            Planet.SATURN in planets -> "perseverance and discipline"
            else -> "general prosperity"
        }

        return Yoga(
            name = "Sunafa Yoga",
            sanskritName = "Sunafa Yoga",
            category = YogaCategory.CHANDRA_YOGA,
            planets = planets,
            houses = planetsIn2nd.map { it.house },
            description = "${YogaVoice.names(planets)} sit just after your Moon, so what you build, you " +
                "build yourself.",
            effects = "Support from your own side of the ledger. This is the classical marker of " +
                "self-made standing, where the money and the position come through $effectDetail " +
                "rather than through family or patronage, and people take you seriously without " +
                "being told to. The cost is that you never learn to accept help, so you will do " +
                "the hard version of a task because the easy version required asking.",
            strength = YogaHelpers.strengthFromPercentage(strength),
            strengthPercentage = strength,
            isAuspicious = true,
            activationPeriod = "Moon periods, and the periods of ${YogaVoice.names(planets)}, are when the " +
                "self-made part pays.",
            cancellationFactors = emptyList(),
            nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_SUNAFA,
            effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_SUNAFA
        )
    }

    private fun createAnafaYoga(
        planetsIn12th: List<PlanetPosition>,
        moonPos: PlanetPosition,
        chart: VedicChart
    ): Yoga {
        val planets = planetsIn12th.map { it.planet }
        val strength = YogaHelpers.calculateYogaStrength(chart, planetsIn12th + moonPos)

        val effectDetail = when {
            Planet.JUPITER in planets -> "spiritual wisdom"
            Planet.VENUS in planets -> "artistic refinement"
            Planet.MERCURY in planets -> "intellectual depth"
            Planet.MARS in planets -> "physical strength"
            Planet.SATURN in planets -> "organizational ability"
            else -> "general prosperity"
        }

        return Yoga(
            name = "Anafa Yoga",
            sanskritName = "Anafa Yoga",
            category = YogaCategory.CHANDRA_YOGA,
            planets = planets,
            houses = planetsIn12th.map { it.house },
            description = "${YogaVoice.names(planets)} sit just before your Moon, which quietly protects " +
                "your name.",
            effects = "This is the gentler of the two lunar supports: health holds, the mind stays " +
                "reasonably steady, and a good reputation builds through $effectDetail without " +
                "you working at it, because people describe you well when you are not in the " +
                "room. The cost is a certain passivity, since the protection arrives unasked and " +
                "you can end up trusting it to keep arriving.",
            strength = YogaHelpers.strengthFromPercentage(strength),
            strengthPercentage = strength,
            isAuspicious = true,
            activationPeriod = "Moon periods, and the periods of ${YogaVoice.names(planets)}, are when the good " +
                "name does the work.",
            cancellationFactors = emptyList(),
            nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_ANAFA,
            effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_ANAFA
        )
    }

    private fun createDurudharaYoga(
        planetsIn2nd: List<PlanetPosition>,
        planetsIn12th: List<PlanetPosition>,
        moonPos: PlanetPosition,
        chart: VedicChart
    ): Yoga {
        val allPlanets = (planetsIn2nd + planetsIn12th).map { it.planet }
        val strength = YogaHelpers.calculateYogaStrength(chart, planetsIn2nd + planetsIn12th + moonPos) * 1.2

        return Yoga(
            name = "Durudhara Yoga",
            sanskritName = "Durudhara Yoga",
            category = YogaCategory.CHANDRA_YOGA,
            planets = allPlanets,
            houses = (planetsIn2nd + planetsIn12th).map { it.house }.distinct(),
            description = "Your Moon has support on both sides, which is as protected as the mind gets.",
            effects = "Planets flanking the Moon mean help from more than one direction: income from " +
                "several sources, comfort that holds, and people who actually turn up. The " +
                "classical texts put this close to royalty and they are not far wrong about the " +
                "ease of it. The cost is the ease itself, because very little here forces you to " +
                "develop, and a life this cushioned can stay small without ever feeling small.",
            strength = YogaHelpers.strengthFromPercentage(strength.coerceAtMost(100.0)),
            strengthPercentage = strength.coerceAtMost(100.0),
            isAuspicious = true,
            activationPeriod = "Moon periods especially, and the periods of either flanking planet.",
            cancellationFactors = emptyList(),
            nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_DURUDHARA,
            effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_DURUDHARA
        )
    }

    private fun evaluateGajaKesariYoga(chart: VedicChart, moonPos: PlanetPosition): Yoga? {
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER } ?: return null

        if (YogaHelpers.isInKendraFrom(jupiterPos, moonPos)) {
            val positions = listOf(jupiterPos, moonPos)
            val (strength, cancellationReasons) = YogaHelpers.calculateYogaStrengthWithReasons(chart, positions)

            // Boost for Jupiter in good dignity
            var adjustedStrength = strength
            if (YogaHelpers.isExalted(jupiterPos) || YogaHelpers.isInOwnSign(jupiterPos)) {
                adjustedStrength *= 1.2
            }

            // Reduce for weak Moon
            val moonStrength = YogaHelpers.getMoonPhaseStrength(moonPos, chart)
            if (moonStrength < 0.5) {
                adjustedStrength *= 0.8
            }

            return Yoga(
                name = "Gaja-Kesari Yoga",
                sanskritName = "Gaja-Kesari Yoga",
                category = YogaCategory.CHANDRA_YOGA,
                planets = listOf(Planet.JUPITER, Planet.MOON),
                houses = listOf(jupiterPos.house, moonPos.house),
                description = "Jupiter stands in an angle from your Moon, which is the classical signature " +
                    "of a good name.",
                effects = "Wisdom attached to feeling: you judge situations well, people trust you with " +
                    "more than they intended to, and your reputation outlasts any individual " +
                    "success. It works slowly and it does not fail suddenly. The cost is that it " +
                    "rewards being respectable, so you can choose the well-regarded option over " +
                    "the interesting one for thirty years without noticing you did.",
                strength = YogaHelpers.strengthFromPercentage(adjustedStrength.coerceIn(10.0, 100.0)),
                strengthPercentage = adjustedStrength.coerceIn(10.0, 100.0),
                isAuspicious = true,
                activationPeriod = "Jupiter and Moon periods are when the reputation converts into something " +
                    "concrete.",
                cancellationFactors = cancellationReasons.ifEmpty {
                    listOf("Nothing in this chart is currently cutting into it.")
                },
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_GAJA_KESARI,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_GAJA_KESARI
            )
        }

        return null
    }

    private fun evaluateAdhiYoga(chart: VedicChart, moonPos: PlanetPosition): Yoga? {
        val benefics = listOf(Planet.MERCURY, Planet.JUPITER, Planet.VENUS)
        val adhiHouses = listOf(6, 7, 8)

        val beneficsInAdhiHouses = chart.planetPositions.filter { pos ->
            pos.planet in benefics &&
                    YogaHelpers.getHouseFrom(pos.sign, moonPos.sign) in adhiHouses
        }

        if (beneficsInAdhiHouses.size >= 2) {
            val strength = YogaHelpers.calculateYogaStrength(chart, beneficsInAdhiHouses + moonPos) * 1.1

            val yogaType = when (beneficsInAdhiHouses.size) {
                3 -> "Complete Adhi Yoga"
                else -> "Partial Adhi Yoga"
            }

            return Yoga(
                name = yogaType,
                sanskritName = "Adhi Yoga",
                category = YogaCategory.CHANDRA_YOGA,
                planets = beneficsInAdhiHouses.map { it.planet },
                houses = beneficsInAdhiHouses.map { it.house },
                description = "Benefics fill the houses that handle trouble for your Moon, so difficulty is " +
                    "absorbed before it reaches you.",
                effects = "Adhi Yoga puts helpful planets in the three houses from your Moon that " +
                    "problems normally come through, which is why the classical texts assign it " +
                    "ministers and commanders: you end up in charge because you stay level when " +
                    "other people do not, and opposition tends to underperform against you. The " +
                    "cost is that authority arrives whether or not you asked for it, and " +
                    "declining it gets read as weakness.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceAtMost(100.0)),
                strengthPercentage = strength.coerceAtMost(100.0),
                isAuspicious = true,
                activationPeriod = "Moon periods, and the periods of the benefics involved, are when the " +
                    "authority is handed over.",
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_ADHI,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_ADHI
            )
        }

        return null
    }
}
