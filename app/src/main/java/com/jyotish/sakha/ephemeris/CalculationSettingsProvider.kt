package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.Ayanamsa
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.data.preferences.NodeCalculationMode

/**
 * Pure-JVM abstraction exposing the active astrological calculation settings
 * required by [SwissEphemerisEngine] without coupling to Android SharedPreferences.
 */
interface CalculationSettingsProvider {
    val currentAyanamsa: Ayanamsa
    val currentHouseSystem: HouseSystem
    val currentNodeMode: NodeCalculationMode
}

/**
 * Mutable in-memory implementation of [CalculationSettingsProvider] for pure-JVM
 * usage and unit/golden tests.
 */
class InMemoryCalculationSettingsProvider(
    @Volatile override var currentAyanamsa: Ayanamsa = Ayanamsa.LAHIRI,
    @Volatile override var currentHouseSystem: HouseSystem = HouseSystem.DEFAULT,
    @Volatile override var currentNodeMode: NodeCalculationMode = NodeCalculationMode.MEAN
) : CalculationSettingsProvider
