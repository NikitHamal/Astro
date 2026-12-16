package com.jyotish.sakha.ephemeris.platform

import com.jyotish.sakha.core.model.LifeArea
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PredictionTemplate
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.templates.PlanetaryDignityLevel

/**
 * Pure-JVM contract for selecting prediction templates from asset/JSON repositories.
 */
interface PredictionTemplateLookup {
    fun findBestTemplate(
        category: String,
        planet: Planet? = null,
        sign: ZodiacSign? = null,
        house: Int? = null,
        degree: Double? = null,
        dignity: PlanetaryDignityLevel? = null,
        minShadbala: Double? = null,
        ascendant: ZodiacSign? = null,
        varga: String? = null,
        dashaLevel: Int? = null,
        yogaName: String? = null,
        lifeArea: LifeArea? = null,
        transitPlanet: Planet? = null,
        natalPlanet: Planet? = null,
        aspectType: String? = null
    ): PredictionTemplate?
}

/**
 * No-op implementation returning null for pure-JVM tests without template JSON files.
 */
object NoOpPredictionTemplateLookup : PredictionTemplateLookup {
    override fun findBestTemplate(
        category: String,
        planet: Planet?,
        sign: ZodiacSign?,
        house: Int?,
        degree: Double?,
        dignity: PlanetaryDignityLevel?,
        minShadbala: Double?,
        ascendant: ZodiacSign?,
        varga: String?,
        dashaLevel: Int?,
        yogaName: String?,
        lifeArea: LifeArea?,
        transitPlanet: Planet?,
        natalPlanet: Planet?,
        aspectType: String?
    ): PredictionTemplate? = null
}
