package com.jyotish.sakha.core.common

import com.jyotish.sakha.core.model.Planet

/**
 * What a planet in a house actually means for the person reading it.
 *
 * The planet detail dialog used to close its "House placement" card with the
 * line `"Saturn House 1"` — the card's own title, restated, under a divider,
 * in body type, where a reader is entitled to expect an answer. Every other
 * screen that wanted to say the same thing either repeated that non-sentence
 * or wrote its own.
 *
 * [getPlacementMeaning] is the answer, composed from [StringKeyPlacement] so
 * it works in both languages: what the planet brings, then what that same
 * quality costs in that part of a life. Two sentences, no jargon, no house
 * number, and nothing the title already said.
 */
fun getPlacementMeaning(planet: Planet, house: Int, language: Language): String {
    val quality = StringResources.get(placementQualityKey(planet), language)
    val shadow = StringResources.get(placementShadowKey(planet), language)
    val area = getPlacementArea(house, language)

    return StringResources.get(StringKeyPlacement.PLACEMENT_BRINGS, language, quality, area) +
        " " +
        StringResources.get(StringKeyPlacement.PLACEMENT_COSTS, language, shadow)
}

/** The part of a life a house is, as a noun phrase that can be dropped into a sentence. */
fun getPlacementArea(house: Int, language: Language): String =
    StringResources.get(placementAreaKey(house), language)

private fun placementQualityKey(planet: Planet): StringKeyInterface = when (planet) {
    Planet.SUN -> StringKeyPlacement.PLACEMENT_QUALITY_SUN
    Planet.MOON -> StringKeyPlacement.PLACEMENT_QUALITY_MOON
    Planet.MARS -> StringKeyPlacement.PLACEMENT_QUALITY_MARS
    Planet.MERCURY -> StringKeyPlacement.PLACEMENT_QUALITY_MERCURY
    Planet.JUPITER -> StringKeyPlacement.PLACEMENT_QUALITY_JUPITER
    Planet.VENUS -> StringKeyPlacement.PLACEMENT_QUALITY_VENUS
    Planet.SATURN -> StringKeyPlacement.PLACEMENT_QUALITY_SATURN
    Planet.RAHU -> StringKeyPlacement.PLACEMENT_QUALITY_RAHU
    Planet.KETU -> StringKeyPlacement.PLACEMENT_QUALITY_KETU
    else -> StringKeyPlacement.PLACEMENT_QUALITY_GENERAL
}

private fun placementShadowKey(planet: Planet): StringKeyInterface = when (planet) {
    Planet.SUN -> StringKeyPlacement.PLACEMENT_SHADOW_SUN
    Planet.MOON -> StringKeyPlacement.PLACEMENT_SHADOW_MOON
    Planet.MARS -> StringKeyPlacement.PLACEMENT_SHADOW_MARS
    Planet.MERCURY -> StringKeyPlacement.PLACEMENT_SHADOW_MERCURY
    Planet.JUPITER -> StringKeyPlacement.PLACEMENT_SHADOW_JUPITER
    Planet.VENUS -> StringKeyPlacement.PLACEMENT_SHADOW_VENUS
    Planet.SATURN -> StringKeyPlacement.PLACEMENT_SHADOW_SATURN
    Planet.RAHU -> StringKeyPlacement.PLACEMENT_SHADOW_RAHU
    Planet.KETU -> StringKeyPlacement.PLACEMENT_SHADOW_KETU
    else -> StringKeyPlacement.PLACEMENT_SHADOW_GENERAL
}

private fun placementAreaKey(house: Int): StringKeyInterface = when (house) {
    1 -> StringKeyPlacement.PLACEMENT_AREA_1
    2 -> StringKeyPlacement.PLACEMENT_AREA_2
    3 -> StringKeyPlacement.PLACEMENT_AREA_3
    4 -> StringKeyPlacement.PLACEMENT_AREA_4
    5 -> StringKeyPlacement.PLACEMENT_AREA_5
    6 -> StringKeyPlacement.PLACEMENT_AREA_6
    7 -> StringKeyPlacement.PLACEMENT_AREA_7
    8 -> StringKeyPlacement.PLACEMENT_AREA_8
    9 -> StringKeyPlacement.PLACEMENT_AREA_9
    10 -> StringKeyPlacement.PLACEMENT_AREA_10
    11 -> StringKeyPlacement.PLACEMENT_AREA_11
    12 -> StringKeyPlacement.PLACEMENT_AREA_12
    else -> StringKeyPlacement.PLACEMENT_AREA_GENERAL
}
