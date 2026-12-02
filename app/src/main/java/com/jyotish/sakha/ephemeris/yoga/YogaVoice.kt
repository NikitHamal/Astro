package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Planet

/**
 * The shared voice of the yoga engine.
 *
 * Every evaluator used to write its own version of the same two fields. The
 * period a yoga runs in was "Mars dasha/antardasha" in one file, "Mars dasha
 * brings fortune" in the next, "Dashas of lagna planets" in a third — three
 * spellings of one idea, none of them a sentence a reader could use. The
 * conditions that blunt a yoga were worse: the literal strings "Best results
 * when unafflicted" and "Dignity enhances effects" appear dozens of times
 * across the corpus, which tells a reader nothing except that we had a field
 * to fill.
 *
 * So the phrasing lives here once, and the caller supplies only the part that
 * is actually specific to its yoga: what happens in that window, or what goes
 * wrong when the planet carrying it is weak. That is the difference between
 * boilerplate and a template — the output varies because the meaning varies,
 * not because twenty authors phrased the same sentence twenty ways.
 *
 * Register is the one set in [com.jyotish.sakha.ephemeris.inference.AstrologicalNarrativeRenderer]:
 * second person, plain words, the meaning before the mechanism, and no
 * technical term the sentence does not need.
 */
internal object YogaVoice {

    /** "Jupiter, Venus and Mercury" — an English list, not a comma dump. */
    fun names(planets: List<Planet>): String = when (planets.size) {
        0 -> ""
        1 -> planets[0].displayName
        else -> planets.dropLast(1).joinToString(", ") { it.displayName } +
            " and " + planets.last().displayName
    }

    /**
     * When one planet's periods carry the yoga.
     *
     * [whatHappens] completes "…are when __", so it is a clause in the
     * present tense: "the career you are known for gets built".
     */
    fun window(planet: Planet, whatHappens: String): String =
        "Your ${planet.displayName} periods, the long one or a short stretch of it inside another, " +
            "are when $whatHappens."

    /** When the yoga needs both planets running, which is rarer and worth saying. */
    fun window(first: Planet, second: Planet, whatHappens: String): String =
        "The stretches where ${first.displayName} and ${second.displayName} run together, in either " +
            "order, are when $whatHappens."

    /** When several planets each open the same door. */
    fun window(planets: List<Planet>, whatHappens: String): String =
        "The periods of ${names(planets)} are when $whatHappens."

    /**
     * For the yogas that are not periods at all — a degree, a division, a
     * fixed shape of the chart. Saying "throughout life" in a field labelled
     * as a period is how readers end up waiting for something that already
     * arrived.
     */
    fun alwaysOn(whatShows: String): String = "Not a window you wait for: $whatShows."

    /** A cancellation line that names the damage instead of the doctrine. */
    fun weak(planet: Planet, result: String): String =
        "If ${planet.displayName} is debilitated, combust or hemmed in by malefics, $result."

    /** The same, upward: what dignity actually buys. */
    fun strong(planet: Planet, result: String): String =
        "If ${planet.displayName} is exalted or in its own sign, $result."
}
