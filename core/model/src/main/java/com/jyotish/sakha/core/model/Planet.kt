package com.jyotish.sakha.core.model

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringResources

/**
 * Represents planets used in Vedic astrology
 *
 * Traditional Vedic astrology uses 9 grahas (planets):
 * - 7 classical planets: Sun, Moon, Mars, Mercury, Jupiter, Venus, Saturn
 * - 2 lunar nodes: Rahu (North Node), Ketu (South Node)
 *
 * Modern additions (optional):
 * - Outer planets: Uranus, Neptune, Pluto
 */
enum class Planet(
    val swissEphId: Int,
    @Deprecated("Use stringResource(planet.stringKey) or getLocalizedName(language)")
    val displayName: String,
    val symbol: String,
    val stringKey: com.jyotish.sakha.core.common.StringKeyInterface,
    val abbrKey: com.jyotish.sakha.core.common.StringKeyInterface
) {
    SUN(0, "Sun", "Su", StringKey.PLANET_SUN, StringKeyAnalysis.PLANET_SUN_ABBR),
    MOON(1, "Moon", "Mo", StringKey.PLANET_MOON, StringKeyAnalysis.PLANET_MOON_ABBR),
    MERCURY(2, "Mercury", "Me", StringKey.PLANET_MERCURY, StringKeyAnalysis.PLANET_MERCURY_ABBR),
    VENUS(3, "Venus", "Ve", StringKey.PLANET_VENUS, StringKeyAnalysis.PLANET_VENUS_ABBR),
    MARS(4, "Mars", "Ma", StringKey.PLANET_MARS, StringKeyAnalysis.PLANET_MARS_ABBR),
    JUPITER(5, "Jupiter", "Ju", StringKey.PLANET_JUPITER, StringKeyAnalysis.PLANET_JUPITER_ABBR),
    SATURN(6, "Saturn", "Sa", StringKey.PLANET_SATURN, StringKeyAnalysis.PLANET_SATURN_ABBR),
    RAHU(10, "Rahu", "Ra", StringKey.PLANET_RAHU, StringKeyAnalysis.PLANET_RAHU_ABBR),  // Mean node (North Node)
    KETU(-1, "Ketu", "Ke", StringKey.PLANET_KETU, StringKeyAnalysis.PLANET_KETU_ABBR),  // 180° from Rahu (South Node)
    TRUE_NODE(11, "True Rahu", "TRa", StringKey.PLANET_RAHU, StringKeyAnalysis.PLANET_RAHU_ABBR), // True node
    URANUS(7, "Uranus", "Ur", StringKey.PLANET_URANUS, StringKeyAnalysis.PLANET_URANUS_ABBR),
    NEPTUNE(8, "Neptune", "Ne", StringKey.PLANET_NEPTUNE, StringKeyAnalysis.PLANET_NEPTUNE_ABBR),
    PLUTO(9, "Pluto", "Pl", StringKey.PLANET_PLUTO, StringKeyAnalysis.PLANET_PLUTO_ABBR);

    /**
     * Get localized planet name based on current language
     */
    fun getLocalizedName(language: Language): String {
        return StringResources.get(stringKey, language)
    }

    /**
     * Get localized abbreviation based on current language
     */
    fun getLocalizedAbbr(language: Language): String {
        return StringResources.get(abbrKey, language)
    }

    /**
     * Check if the planet is a shadow planet (Rahu or Ketu)
     */
    val isShadowPlanet: Boolean
        get() = this == RAHU || this == KETU || this == TRUE_NODE

    companion object {
        /**
         * Traditional 9 Vedic planets (grahas)
         * Used for classical Vedic astrology calculations
         */
        val MAIN_PLANETS = listOf(SUN, MOON, MARS, MERCURY, JUPITER, VENUS, SATURN, RAHU, KETU)

        /**
         * All planets including modern outer planets
         * Matches AstroSage's complete planet display
         */
        val ALL_PLANETS = listOf(SUN, MOON, MARS, MERCURY, JUPITER, VENUS, SATURN, RAHU, KETU, URANUS, NEPTUNE, PLUTO)

        /**
         * Outer planets (trans-Saturnian)
         * These are modern additions not traditionally used in Vedic astrology
         */
        val OUTER_PLANETS = listOf(URANUS, NEPTUNE, PLUTO)
    }
}


