package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.PanchMahapurushaYogaCalculator

/**
 * Mahapurusha Yoga Evaluator - Five Great Person Combinations
 *
 * The Pancha (Five) Mahapurusha Yogas are formed when a planet is in its own
 * or exalted sign AND in a Kendra house (1, 4, 7, 10).
 *
 * This evaluator leverages the detailed [PanchMahapurushaYogaCalculator]
 * to provide highly precise analysis and integration with the main yoga system.
 *
 * Types evaluated:
 * 1. Ruchaka Yoga - Mars
 * 2. Bhadra Yoga - Mercury
 * 3. Hamsa Yoga - Jupiter
 * 4. Malavya Yoga - Venus
 * 5. Sasa Yoga - Saturn
 *
 * Based on:
 * - Brihat Parasara Hora Shastra (BPHS), Chapter 75
 * - Phaladeepika, Chapter 6
 *
 * @author JyotishSakha
 */
class MahapurushaYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.MAHAPURUSHA_YOGA

    override fun evaluate(context: YogaContext): List<Yoga> {
        val chart = context.wholeSignChart
        val analysis = PanchMahapurushaYogaCalculator.analyzePanchMahapurushaYogas(chart)

        val yogas = analysis.yogas.map { detailedYoga ->
            Yoga(
                name = detailedYoga.type.displayName,
                sanskritName = detailedYoga.type.displayName, // Already contains sanskritized names like Ruchaka
                category = YogaCategory.MAHAPURUSHA_YOGA,
                planets = listOf(detailedYoga.planet),
                houses = listOf(detailedYoga.house),
                description = detailedYoga.type.description,
                effects = meaningOf(detailedYoga.type) + " " + detailedYoga.effects.manifestationStrength,
                strength = YogaHelpers.strengthFromPercentage(detailedYoga.strength.toDouble()),
                strengthPercentage = detailedYoga.strength.toDouble(),
                isAuspicious = true,
                activationPeriod = YogaVoice.window(detailedYoga.planet, "the whole pattern is at its most visible"),
                cancellationFactors = emptyList(), // Detailed calculator doesn't currently provide explicit cancellations, but handles strength
                detailedResult = detailedYoga,
                
                // Add high-precision keys
                nameKey = detailedYoga.type.nameKey,
                descriptionKey = detailedYoga.type.descKey
            )
        }
        return YogaHelpers.applyShadbalaToYogas(yogas, context)
    }

    /**
     * The five Mahapurusha yogas each describe a whole temperament, not a list of
     * traits. The detailed calculator carries the classical attributes — build,
     * complexion, gemstone, deity — which belong in the detail view. What belongs
     * here is what it is like to live with, including the part that costs you.
     */
    private fun meaningOf(type: PanchMahapurushaYogaCalculator.MahapurushaYogaType): String =
        when (type) {
            PanchMahapurushaYogaCalculator.MahapurushaYogaType.RUCHAKA ->
                "A great deal of this life runs on physical courage and the willingness to go " +
                    "first: you are direct, you recover from conflict quickly, and competitive " +
                    "work suits you — anything with an opponent in it. People read you as " +
                    "someone in charge before you have said anything. The cost is that the same " +
                    "force does not scale down, so you bring full pressure to small problems " +
                    "and damage relationships that were never opposing you."
            PanchMahapurushaYogaCalculator.MahapurushaYogaType.BHADRA ->
                "Intelligence here is practical rather than ornamental: you explain things well, " +
                    "you find the flaw in an argument early, and commerce, writing, teaching and " +
                    "analysis all pay you. You stay youthful in manner longer than the people " +
                    "around you. The cost is that the mind moves faster than the commitment — " +
                    "you can argue any side, so working out which one you actually hold takes " +
                    "you longer than it should."
            PanchMahapurushaYogaCalculator.MahapurushaYogaType.HAMSA ->
                "Judgement is the gift. People bring you their decisions, you take the long view " +
                    "without being asked to, and law, teaching, finance and counsel all fit. " +
                    "There is a real moral centre here and others can feel it. The cost is the " +
                    "certainty that grows on top of it: you become the one who advises and stop " +
                    "being advised, and the blind spot that develops is invisible precisely " +
                    "because everyone defers."
            PanchMahapurushaYogaCalculator.MahapurushaYogaType.MALAVYA ->
                "Comfort, taste and relationship are structural in this life rather than " +
                    "decorative: you attract what you need, you make things pleasant for the " +
                    "people around you, and art, design, hospitality and luxury reward you " +
                    "properly. Marriage usually goes well. The cost is a low tolerance for " +
                    "ugliness of any kind, including the necessary kind, so you put off the " +
                    "hard conversation and pay for having put it off."
            PanchMahapurushaYogaCalculator.MahapurushaYogaType.SASHA ->
                "This is the endurance yoga: you outlast people, you build things that hold, and " +
                    "authority arrives through accumulated work rather than charm — government, " +
                    "construction, management, anything where time favours whoever keeps " +
                    "showing up. The cost is that it is paid for out of the early years, which " +
                    "are colder and lonelier than they needed to be, and the discipline that got " +
                    "you here has no idea how to stop."
        }
}
