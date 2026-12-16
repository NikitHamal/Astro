package com.jyotish.sakha.ephemeris.inference

/**
 * Why a ten-card report used to read like one card printed ten times.
 *
 * Every paragraph in this engine is composed, not looked up, and each one was
 * composed from a single skeleton with one phrase-table slot swapped. Ten life
 * areas went through the same skeleton, so the reader got *"Over the next few
 * years, this grows by X rather than by waiting for an opening. The deeper
 * layers of the chart agree…"* ten times with X changed. Worse, two areas
 * driven by the same planet produced the same clause twice verbatim, and the
 * Overview tab reprinted the Life Areas paragraphs under different headings.
 *
 * This class fixes both halves of that, and it has to be both:
 *
 * - **Say different things.** [fresh] hands out a fact once. The second area
 *   whose strongest driver is Saturn does not get the Saturn clause; it drops
 *   to its next real driver, which is also true and has not been said yet.
 * - **Say them differently.** [frame] picks a sentence shape per card from a
 *   number derived from the chart and the card's own name, so the ordering and
 *   the connective words differ between cards rather than being a template.
 *
 * Both are deterministic. The same chart opened twice gives the same reading —
 * a report that reshuffled itself on every launch would be worse than a
 * repetitive one, because then none of it would mean anything.
 *
 * One instance covers one report. Sharing it across the whole run is the point:
 * that is what lets a card know what an earlier card already spent.
 */
internal class NarrativeVoice(private val seed: Int) {

    private val spoken = HashSet<String>()

    /** True the first time this fact is used in the report, false after. */
    fun claim(fact: String): Boolean = spoken.add(fact)

    fun isSpent(fact: String): Boolean = fact in spoken

    /**
     * Which sentence shape this card gets, in `0 until count`. Stable for a
     * given chart and salt; different for two salts, which is what stops
     * neighbouring cards sharing a shape.
     */
    fun frame(count: Int, salt: String): Int {
        if (count <= 1) return 0
        var h = seed
        for (c in salt) h = h * 31 + c.code
        h = h xor (h ushr 15)
        return ((h % count) + count) % count
    }

    /**
     * The best candidate nobody has used yet, claimed on the way out.
     *
     * When everything on the list is already spent it returns the head without
     * claiming again — a card falling back to a repeated driver is worse than
     * a card with a shape of its own, but it is much better than a blank.
     */
    fun <T : Any> fresh(candidates: List<T>, token: (T) -> String): T? {
        candidates.firstOrNull { claim(token(it)) }?.let { return it }
        return candidates.firstOrNull()
    }

    companion object {
        /**
         * Seeded from the chart itself, so the variation is a property of the
         * person's chart rather than of when they happened to open the app.
         */
        fun of(context: AnalysisContext): NarrativeVoice {
            val asc = (context.chart.ascendant * 1000.0).toInt()
            val moon = context.positionsByPlanet[com.jyotish.sakha.core.model.Planet.MOON]
                ?.let { (it.longitude * 1000.0).toInt() } ?: 0
            return NarrativeVoice(asc * 31 + moon)
        }
    }
}
