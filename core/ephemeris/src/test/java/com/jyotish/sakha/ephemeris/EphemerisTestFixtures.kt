package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.Gender
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.platform.DefaultEphemerisSettingsProvider
import com.jyotish.sakha.ephemeris.platform.EphemerisAssetSource
import com.jyotish.sakha.ephemeris.platform.EphemerisNodeMode
import com.jyotish.sakha.ephemeris.platform.FileSystemEphemerisAssetSource
import java.io.File
import java.time.LocalDateTime

object EphemerisTestFixtures {

    fun assetSource(): EphemerisAssetSource {
        val configuredPath = System.getProperty("ephemeris.assets.dir")
        val dir = if (!configuredPath.isNullOrBlank()) {
            File(configuredPath)
        } else {
            File("app/src/main/assets/ephe").takeIf { it.isDirectory }
                ?: File("../../app/src/main/assets/ephe")
        }
        require(dir.isDirectory) {
            "Swiss Ephemeris assets directory not found at ${dir.absolutePath}. " +
                "Ensure ephemeris.assets.dir system property points to app/src/main/assets/ephe."
        }
        return FileSystemEphemerisAssetSource(dir)
    }

    val j2000Greenwich = BirthData(
        name = "J2000 Reference",
        dateTime = LocalDateTime.of(2000, 1, 1, 12, 0, 0),
        latitude = 51.4769,
        longitude = 0.0,
        timezone = "UTC",
        location = "Greenwich, UK",
        gender = Gender.OTHER
    )

    val kathmanduDayBirth = BirthData(
        name = "Kathmandu Day",
        dateTime = LocalDateTime.of(1995, 6, 15, 10, 30, 0),
        latitude = 27.7172,
        longitude = 85.3240,
        timezone = "Asia/Kathmandu",
        location = "Kathmandu, Nepal",
        gender = Gender.MALE
    )

    val newDelhiNightBirth = BirthData(
        name = "New Delhi Night",
        dateTime = LocalDateTime.of(1988, 11, 22, 22, 15, 0),
        latitude = 28.6139,
        longitude = 77.2090,
        timezone = "Asia/Kolkata",
        location = "New Delhi, India",
        gender = Gender.FEMALE
    )

    val newYorkBirth = BirthData(
        name = "New York Sample",
        dateTime = LocalDateTime.of(2002, 3, 10, 6, 45, 0),
        latitude = 40.7128,
        longitude = -74.0060,
        timezone = "America/New_York",
        location = "New York, USA",
        gender = Gender.MALE
    )

    fun createEngine(
        ayanamsa: AyanamsaType = AyanamsaType.LAHIRI,
        houseSystem: HouseSystem = HouseSystem.WHOLE_SIGN,
        nodeMode: EphemerisNodeMode = EphemerisNodeMode.MEAN
    ): SwissEphemerisEngine {
        val modelAyanamsa = com.jyotish.sakha.core.model.Ayanamsa.fromSwissEphId(ayanamsa.sweConstant)
        val settings = DefaultEphemerisSettingsProvider(
            nodeMode = nodeMode,
            ayanamsa = modelAyanamsa,
            houseSystem = houseSystem
        )
        return SwissEphemerisEngine.create(
            assetSource = assetSource(),
            ayanamsaType = ayanamsa,
            settingsProvider = settings
        )
    }

    fun calculateChart(
        birthData: BirthData = kathmanduDayBirth,
        ayanamsa: AyanamsaType = AyanamsaType.LAHIRI,
        houseSystem: HouseSystem = HouseSystem.WHOLE_SIGN
    ): VedicChart {
        return createEngine(ayanamsa, houseSystem).use { engine ->
            engine.calculateVedicChart(birthData, houseSystem)
        }
    }
}
