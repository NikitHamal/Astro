package com.jyotish.sakha.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.jyotish.sakha.core.model.Ayanamsa
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.ephemeris.AstrologicalConstants
import com.jyotish.sakha.ephemeris.DashaUtils
import com.jyotish.sakha.ephemeris.SolarTimeHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class NodeCalculationMode {
    MEAN,
    TRUE
}

enum class DashaYearBasis {
    SAVANA_360,
    TROPICAL_365_24219
}

enum class AshtamangalaMode {
    DETERMINISTIC_DAILY,
    CLASSIC_RANDOM
}

enum class OuterPlanetMode {
    CLASSICAL_ONLY,
    INCLUDE_IN_EXTENDED
}

enum class SunriseDefinition {
    VISIBLE_UPPER_LIMB,
    GEOMETRIC_DISC_CENTER
}

@Singleton
class AstrologySettingsManager @Inject constructor(
    @ApplicationContext context: Context
) {

    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )
    private val legacyPrefs: SharedPreferences = context.getSharedPreferences(
        LEGACY_PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _nodeMode = MutableStateFlow(NodeCalculationMode.MEAN)
    val nodeMode: StateFlow<NodeCalculationMode> = _nodeMode.asStateFlow()

    private val _ayanamsa = MutableStateFlow(Ayanamsa.LAHIRI)
    val ayanamsa: StateFlow<Ayanamsa> = _ayanamsa.asStateFlow()

    private val _houseSystem = MutableStateFlow(HouseSystem.DEFAULT)
    val houseSystem: StateFlow<HouseSystem> = _houseSystem.asStateFlow()

    private val _dashaYearBasis = MutableStateFlow(DashaYearBasis.SAVANA_360)
    val dashaYearBasis: StateFlow<DashaYearBasis> = _dashaYearBasis.asStateFlow()

    private val _ashtamangalaMode = MutableStateFlow(AshtamangalaMode.CLASSIC_RANDOM)
    val ashtamangalaMode: StateFlow<AshtamangalaMode> = _ashtamangalaMode.asStateFlow()

    private val _outerPlanetMode = MutableStateFlow(OuterPlanetMode.CLASSICAL_ONLY)
    val outerPlanetMode: StateFlow<OuterPlanetMode> = _outerPlanetMode.asStateFlow()

    private val _sunriseDefinition = MutableStateFlow(SunriseDefinition.VISIBLE_UPPER_LIMB)
    val sunriseDefinition: StateFlow<SunriseDefinition> = _sunriseDefinition.asStateFlow()

    init {
        migrateLegacyPreferencesIfNeeded()

        _nodeMode.value = getPersistedNodeMode()
        _ayanamsa.value = getPersistedAyanamsa()
        _houseSystem.value = getPersistedHouseSystem()
        _dashaYearBasis.value = getPersistedDashaYearBasis()
        _ashtamangalaMode.value = getPersistedAshtamangalaMode()
        _outerPlanetMode.value = getPersistedOuterPlanetMode()
        _sunriseDefinition.value = getPersistedSunriseDefinition()

        DashaUtils.setDefaultYearBasis(_dashaYearBasis.value.toDashaUtilsBasis())
        AstrologicalConstants.setOuterPlanetMode(_outerPlanetMode.value.toAstroOuterMode())
        SolarTimeHelper.setDefaultSunriseDefinition(_sunriseDefinition.value)
    }

    fun setNodeMode(mode: NodeCalculationMode) {
        prefs.edit().putString(KEY_NODE_MODE, mode.name).apply()
        _nodeMode.value = mode
    }

    fun setAyanamsa(value: Ayanamsa) {
        prefs.edit().putString(KEY_AYANAMSA, value.name).apply()
        _ayanamsa.value = value
    }

    fun setHouseSystem(value: HouseSystem) {
        prefs.edit().putString(KEY_HOUSE_SYSTEM, value.name).apply()
        _houseSystem.value = value
    }

    fun setDashaYearBasis(value: DashaYearBasis) {
        prefs.edit().putString(KEY_DASHA_YEAR_BASIS, value.name).apply()
        _dashaYearBasis.value = value
        DashaUtils.setDefaultYearBasis(value.toDashaUtilsBasis())
    }

    fun setAshtamangalaMode(value: AshtamangalaMode) {
        prefs.edit().putString(KEY_ASHTAMANGALA_MODE, value.name).apply()
        _ashtamangalaMode.value = value
    }

    fun setOuterPlanetMode(value: OuterPlanetMode) {
        prefs.edit().putString(KEY_OUTER_PLANET_MODE, value.name).apply()
        _outerPlanetMode.value = value
        AstrologicalConstants.setOuterPlanetMode(value.toAstroOuterMode())
    }

    fun setSunriseDefinition(value: SunriseDefinition) {
        prefs.edit().putString(KEY_SUNRISE_DEFINITION, value.name).apply()
        _sunriseDefinition.value = value
        SolarTimeHelper.setDefaultSunriseDefinition(value)
    }

    private fun migrateLegacyPreferencesIfNeeded() {
        if (!prefs.all.isEmpty()) return
        if (legacyPrefs.all.isEmpty()) return

        val editor = prefs.edit()
        copyStringPreference(editor, KEY_NODE_MODE)
        copyStringPreference(editor, KEY_AYANAMSA)
        copyStringPreference(editor, KEY_HOUSE_SYSTEM)
        copyStringPreference(editor, KEY_DASHA_YEAR_BASIS)
        copyStringPreference(editor, KEY_ASHTAMANGALA_MODE)
        copyStringPreference(editor, KEY_OUTER_PLANET_MODE)
        copyStringPreference(editor, KEY_SUNRISE_DEFINITION)
        editor.apply()
    }

    private fun copyStringPreference(editor: SharedPreferences.Editor, key: String) {
        legacyPrefs.getString(key, null)?.let { editor.putString(key, it) }
    }

    private fun getPersistedNodeMode(): NodeCalculationMode {
        val name = prefs.getString(KEY_NODE_MODE, NodeCalculationMode.MEAN.name)
        return runCatching { NodeCalculationMode.valueOf(name ?: NodeCalculationMode.MEAN.name) }
            .getOrElse { NodeCalculationMode.MEAN }
    }

    private fun getPersistedAyanamsa(): Ayanamsa {
        val name = prefs.getString(KEY_AYANAMSA, Ayanamsa.LAHIRI.name)
        return runCatching { Ayanamsa.valueOf(name ?: Ayanamsa.LAHIRI.name) }
            .getOrElse { Ayanamsa.LAHIRI }
    }

    private fun getPersistedHouseSystem(): HouseSystem {
        val name = prefs.getString(KEY_HOUSE_SYSTEM, HouseSystem.DEFAULT.name)
        return runCatching { HouseSystem.valueOf(name ?: HouseSystem.DEFAULT.name) }
            .getOrElse { HouseSystem.DEFAULT }
    }

    private fun getPersistedDashaYearBasis(): DashaYearBasis {
        val name = prefs.getString(KEY_DASHA_YEAR_BASIS, DashaYearBasis.SAVANA_360.name)
        return runCatching { DashaYearBasis.valueOf(name ?: DashaYearBasis.SAVANA_360.name) }
            .getOrElse { DashaYearBasis.SAVANA_360 }
    }

    private fun getPersistedAshtamangalaMode(): AshtamangalaMode {
        val name = prefs.getString(KEY_ASHTAMANGALA_MODE, AshtamangalaMode.CLASSIC_RANDOM.name)
        return runCatching { AshtamangalaMode.valueOf(name ?: AshtamangalaMode.CLASSIC_RANDOM.name) }
            .getOrElse { AshtamangalaMode.CLASSIC_RANDOM }
    }

    private fun getPersistedOuterPlanetMode(): OuterPlanetMode {
        val name = prefs.getString(KEY_OUTER_PLANET_MODE, OuterPlanetMode.CLASSICAL_ONLY.name)
        return runCatching { OuterPlanetMode.valueOf(name ?: OuterPlanetMode.CLASSICAL_ONLY.name) }
            .getOrElse { OuterPlanetMode.CLASSICAL_ONLY }
    }

    private fun getPersistedSunriseDefinition(): SunriseDefinition {
        val name = prefs.getString(KEY_SUNRISE_DEFINITION, SunriseDefinition.VISIBLE_UPPER_LIMB.name)
        return runCatching { SunriseDefinition.valueOf(name ?: SunriseDefinition.VISIBLE_UPPER_LIMB.name) }
            .getOrElse { SunriseDefinition.VISIBLE_UPPER_LIMB }
    }

    private fun DashaYearBasis.toDashaUtilsBasis(): DashaUtils.DashaYearBasis {
        return when (this) {
            DashaYearBasis.SAVANA_360 -> DashaUtils.DashaYearBasis.SAVANA_360
            DashaYearBasis.TROPICAL_365_24219 -> DashaUtils.DashaYearBasis.TROPICAL_365_24219
        }
    }

    private fun OuterPlanetMode.toAstroOuterMode(): AstrologicalConstants.OuterPlanetMode {
        return when (this) {
            OuterPlanetMode.CLASSICAL_ONLY -> AstrologicalConstants.OuterPlanetMode.CLASSICAL_ONLY
            OuterPlanetMode.INCLUDE_IN_EXTENDED -> AstrologicalConstants.OuterPlanetMode.INCLUDE_IN_EXTENDED
        }
    }

    companion object {
        private const val PREFS_NAME = "jyotishsakha_astrology_settings"
        private const val LEGACY_PREFS_NAME = "astro_storm_astrology_settings"
        private const val KEY_NODE_MODE = "node_mode"
        private const val KEY_AYANAMSA = "ayanamsa"
        private const val KEY_HOUSE_SYSTEM = "house_system"
        private const val KEY_DASHA_YEAR_BASIS = "dasha_year_basis"
        private const val KEY_ASHTAMANGALA_MODE = "ashtamangala_mode"
        private const val KEY_OUTER_PLANET_MODE = "outer_planet_mode"
        private const val KEY_SUNRISE_DEFINITION = "sunrise_definition"

        @Volatile
        private var instance: AstrologySettingsManager? = null

        fun getInstance(context: Context): AstrologySettingsManager =
            instance ?: synchronized(this) {
                instance ?: AstrologySettingsManager(context.applicationContext).also {
                    instance = it
                }
            }
    }
}
