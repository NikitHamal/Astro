package com.jyotish.sakha.ephemeris.platform

import com.jyotish.sakha.core.model.Ayanamsa
import com.jyotish.sakha.core.model.HouseSystem

/**
 * Pure-JVM lunar node calculation mode (Mean vs True Rahu/Ketu).
 */
enum class EphemerisNodeMode {
    MEAN,
    TRUE
}

/**
 * Pure-JVM settings contract for [com.jyotish.sakha.ephemeris.SwissEphemerisEngine].
 */
interface EphemerisSettingsProvider {
    val ayanamsa: Ayanamsa
    val houseSystem: HouseSystem
    val nodeMode: EphemerisNodeMode
}

/**
 * Default in-memory settings provider for pure-JVM callers and unit tests.
 */
class DefaultEphemerisSettingsProvider(
    override var ayanamsa: Ayanamsa = Ayanamsa.LAHIRI,
    override var houseSystem: HouseSystem = HouseSystem.DEFAULT,
    override var nodeMode: EphemerisNodeMode = EphemerisNodeMode.MEAN
) : EphemerisSettingsProvider
