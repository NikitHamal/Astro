package com.jyotish.sakha.ephemeris

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.model.Ayanamsa
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.CalculationSettings
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.NodeType
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.data.preferences.AstrologySettingsManager
import com.jyotish.sakha.data.preferences.NodeCalculationMode
import com.jyotish.sakha.ephemeris.prashna.PrashnaCalculator
import com.jyotish.sakha.ephemeris.prashna.PrashnaCategory
import com.jyotish.sakha.ephemeris.varshaphala.SolarReturnCalculator
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import swisseph.SweConst
import swisseph.SwissEph
import java.io.File
import java.time.LocalDateTime
import java.util.UUID

class EphemerisPolarAndSettingsTest {

    private class InMemorySharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any?>()
        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = defValues
        override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()
            private var clearAll = false
            override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) pending[key] = values }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
            override fun clear() = apply { clearAll = true }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                if (clearAll) data.clear()
                for ((k, v) in pending) {
                    if (v == null) data.remove(k) else data[k] = v
                }
            }
        }
    }

    private class TestContext : ContextWrapper(null) {
        private val prefsMap = mutableMapOf<String, InMemorySharedPreferences>()
        private val dir = File(System.getProperty("java.io.tmpdir"), "astro-unit-${UUID.randomUUID()}").apply {
            mkdirs()
            File(this, "ephe").mkdirs()
        }
        override fun getApplicationContext(): Context = this
        override fun getFilesDir(): File = dir
        override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences {
            return prefsMap.getOrPut(name ?: "default") { InMemorySharedPreferences() }
        }
    }

    private fun createEngine(context: TestContext, settings: AstrologySettingsManager): SwissEphemerisEngine {
        val swissEph = SwissEph()
        val ephePath = File(context.filesDir, "ephe").absolutePath
        swissEph.swe_set_ephe_path(ephePath)
        swissEph.swe_set_sid_mode(SweConst.SE_SIDM_LAHIRI, 0.0, 0.0)
        return SwissEphemerisEngine(
            context = context,
            swissEph = swissEph,
            ephemerisPath = ephePath,
            ayanamsaType = AyanamsaType.LAHIRI,
            hasHighPrecisionEphemeris = false,
            hasJplEphemeris = false,
            astroSettings = settings
        )
    }

    @Test
    fun polarLatitude70NorthFallsBackToPorphyriusForPlacidusAndKoch() {
        val context = TestContext()
        val settings = AstrologySettingsManager(context)
        val engine = createEngine(context, settings)
        val polarBirth = BirthData(
            name = "Tromso Polar",
            dateTime = LocalDateTime.of(2024, 6, 21, 12, 0),
            latitude = 70.0,
            longitude = 18.95,
            timezone = "Europe/Oslo",
            location = "Tromso, Norway"
        )

        val placidusChart = engine.calculateVedicChart(polarBirth, HouseSystem.PLACIDUS)
        assertEquals(HouseSystem.PORPHYRIUS, placidusChart.houseSystem)
        assertEquals(12, placidusChart.houseCusps.size)
        assertTrue(placidusChart.houseCusps.any { it != 0.0 })

        val kochChart = engine.calculateVedicChart(polarBirth, HouseSystem.KOCH)
        assertEquals(HouseSystem.PORPHYRIUS, kochChart.houseSystem)
        assertEquals(12, kochChart.houseCusps.size)
        assertTrue(kochChart.houseCusps.any { it != 0.0 })

        settings.setHouseSystem(HouseSystem.PLACIDUS)
        val singlePlacidus = engine.calculatePlanetPosition(
            planet = Planet.SUN,
            dateTime = polarBirth.dateTime,
            timezone = polarBirth.timezone,
            latitude = polarBirth.latitude,
            longitude = polarBirth.longitude
        )
        assertTrue(singlePlacidus.house in 1..12)

        settings.setHouseSystem(HouseSystem.KOCH)
        val singleKoch = engine.calculatePlanetPosition(
            planet = Planet.MOON,
            dateTime = polarBirth.dateTime,
            timezone = polarBirth.timezone,
            latitude = polarBirth.latitude,
            longitude = polarBirth.longitude
        )
        assertTrue(singleKoch.house in 1..12)
        engine.close()
    }

    @Test
    fun getAyanamsaReturnsZeroForSayanaAndReflectsRuntimeSwitchesImmediately() {
        val context = TestContext()
        val settings = AstrologySettingsManager(context)
        val engine = createEngine(context, settings)
        val dt = LocalDateTime.of(2024, 1, 1, 0, 0)
        val jd = engine.calculateJulianDayForDateTime(dt, "UTC")

        settings.setAyanamsa(Ayanamsa.LAHIRI)
        val lahiri = engine.getAyanamsa(jd)
        assertEquals(AyanamsaType.LAHIRI, engine.currentAyanamsaType)
        assertTrue("Expected Lahiri ayanamsa ~24 deg, got $lahiri", lahiri in 23.0..25.0)

        settings.setAyanamsa(Ayanamsa.RAMAN)
        val raman = engine.getAyanamsa(jd)
        assertEquals(AyanamsaType.RAMAN, engine.currentAyanamsaType)
        assertNotEquals(lahiri, raman, 0.5)

        settings.setAyanamsa(Ayanamsa.SAYANA)
        val sayana = engine.getAyanamsa(jd)
        assertEquals(AyanamsaType.SAYANA, engine.currentAyanamsaType)
        assertEquals(0.0, sayana, 1e-9)

        engine.close()
    }

    @Test
    fun panchangaSucceedsAtPolarLatitudeDuringJuneAndDecemberSolsticesAndHonorsAyanamsa() {
        val context = TestContext()
        val settings = AstrologySettingsManager(context)
        val calculator = PanchangaCalculator(context, settings)

        val juneSolstice = calculator.calculatePanchanga(
            dateTime = LocalDateTime.of(2024, 6, 21, 12, 0),
            latitude = 70.0,
            longitude = 18.95,
            timezone = "Europe/Oslo"
        )
        assertNotNull(juneSolstice.tithi)
        assertNotNull(juneSolstice.nakshatra)

        val decSolstice = calculator.calculatePanchanga(
            dateTime = LocalDateTime.of(2024, 12, 21, 12, 0),
            latitude = 70.0,
            longitude = 18.95,
            timezone = "Europe/Oslo"
        )
        assertNotNull(decSolstice.tithi)
        assertNotNull(decSolstice.nakshatra)

        // Verify active ayanamsa propagation
        val midLatTime = LocalDateTime.of(2024, 3, 21, 12, 0)
        settings.setAyanamsa(Ayanamsa.LAHIRI)
        val lahiriPanchanga = calculator.calculatePanchanga(midLatTime, 27.7172, 85.3240, "Asia/Kathmandu")

        settings.setAyanamsa(Ayanamsa.RAMAN)
        val ramanPanchanga = calculator.calculatePanchanga(midLatTime, 27.7172, 85.3240, "Asia/Kathmandu")
        assertNotEquals(lahiriPanchanga.ayanamsa, ramanPanchanga.ayanamsa, 0.5)

        settings.setAyanamsa(Ayanamsa.SAYANA)
        val sayanaPanchanga = calculator.calculatePanchanga(midLatTime, 27.7172, 85.3240, "Asia/Kathmandu")
        assertEquals(0.0, sayanaPanchanga.ayanamsa, 1e-9)

        calculator.close()
    }

    @Test
    fun prashnaAndVarshaphalaHonorSettingsAndKeepNegativeKetuSpeed() {
        val context = TestContext()
        val settings = AstrologySettingsManager(context)
        settings.setAyanamsa(Ayanamsa.RAMAN)
        settings.setHouseSystem(HouseSystem.PORPHYRIUS)
        settings.setNodeMode(NodeCalculationMode.MEAN)

        // 1. Prashna
        val prashnaCalculator = PrashnaCalculator(context, settings)
        val prashnaResult = prashnaCalculator.analyzePrashna(
            question = "Test question",
            category = PrashnaCategory.GENERAL,
            questionTime = LocalDateTime.of(2024, 5, 10, 10, 30),
            latitude = 27.7172,
            longitude = 85.3240,
            timezone = "Asia/Kathmandu",
            language = Language.ENGLISH
        )
        assertEquals(HouseSystem.PORPHYRIUS, prashnaResult.chart.houseSystem)
        assertEquals(Ayanamsa.RAMAN.name, prashnaResult.chart.ayanamsaName)
        val prashnaRahu = prashnaResult.chart.planetPositions.first { it.planet == Planet.RAHU }
        val prashnaKetu = prashnaResult.chart.planetPositions.first { it.planet == Planet.KETU }
        assertTrue("Expected Mean Node Rahu speed < 0, got ${prashnaRahu.speed}", prashnaRahu.speed < 0.0)
        assertEquals(prashnaRahu.speed, prashnaKetu.speed, 1e-9)
        assertTrue("Expected Ketu retrograde when Rahu is retrograde", prashnaKetu.isRetrograde)
        prashnaCalculator.close()

        // 2. SolarReturn & Varshaphala
        val engine = createEngine(context, settings)
        val birthData = BirthData(
            name = "Test Native",
            dateTime = LocalDateTime.of(1995, 5, 10, 10, 30),
            latitude = 27.7172,
            longitude = 85.3240,
            timezone = "Asia/Kathmandu",
            location = "Kathmandu"
        )
        val natalChart = engine.calculateVedicChart(birthData)
        val varshaphalaCalculator = VarshaphalaCalculator(context, settings)
        val swissEph = SwissEph()
        val calcSettings = settings.currentCalculationSettings()
        val srTime = SolarReturnCalculator.calculateSolarReturnTime(
            birthData.dateTime, 2024, birthData.latitude, birthData.longitude, birthData.timezone, swissEph, calcSettings
        )
        val srChart = SolarReturnCalculator.calculateSolarReturnChart(
            srTime, birthData.latitude, birthData.longitude, birthData.timezone, 2024, swissEph, calcSettings
        )
        val srRahu = srChart.planetPositions[Planet.RAHU]!!
        val srKetu = srChart.planetPositions[Planet.KETU]!!
        assertTrue("Expected Solar Return Mean Node Rahu speed < 0", srRahu.speed < 0.0)
        assertEquals(srRahu.speed, srKetu.speed, 1e-9)
        assertTrue("Expected Solar Return Ketu retrograde", srKetu.isRetrograde)

        val srVedicChart = varshaphalaCalculator.createVedicChartFromSolarReturn(srChart, natalChart, calcSettings)
        assertEquals(HouseSystem.WHOLE_SIGN, srVedicChart.houseSystem)
        assertEquals(Ayanamsa.RAMAN.name, srVedicChart.ayanamsaName)

        // Verify True Node differs from Mean Node in SolarReturnCalculator
        val trueNodeSettings = CalculationSettings(
            nodeType = NodeType.TRUE,
            ayanamsa = Ayanamsa.RAMAN,
            houseSystem = HouseSystem.PORPHYRIUS
        )
        val srTrueNodeChart = SolarReturnCalculator.calculateSolarReturnChart(
            srTime, birthData.latitude, birthData.longitude, birthData.timezone, 2024, swissEph, trueNodeSettings
        )
        assertNotEquals(
            srChart.planetPositions[Planet.RAHU]!!.longitude,
            srTrueNodeChart.planetPositions[Planet.RAHU]!!.longitude,
            1e-4
        )

        swissEph.swe_close()
        varshaphalaCalculator.close()
        engine.close()
    }

    @Test
    fun defaultChartCalculationUsesHouseSystemDefaultWholeSign() {
        val context = TestContext()
        val settings = AstrologySettingsManager(context)
        val engine = createEngine(context, settings)
        val birthData = BirthData(
            name = "Onboarding Default",
            dateTime = LocalDateTime.of(2000, 1, 1, 12, 0),
            latitude = 27.7172,
            longitude = 85.3240,
            timezone = "Asia/Kathmandu",
            location = "Kathmandu"
        )
        val chart = engine.calculateVedicChart(birthData)
        assertEquals(HouseSystem.DEFAULT, chart.houseSystem)
        assertEquals(HouseSystem.WHOLE_SIGN, chart.houseSystem)
        engine.close()
    }
}
