package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.VedicChart
import kotlinx.serialization.json.Json
import swisseph.SweDate
import java.io.File
import java.time.LocalDateTime
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

object EphemerisTestFixtures {

    val json: Json = Json { ignoreUnknownKeys = true }

    /**
     * Resolves the bundled Swiss Ephemeris `.se1` directory (`app/src/main/assets/ephe`)
     * regardless of whether Gradle executes tests with the module dir (`app/`) or repo root as CWD.
     */
    fun ephemerisDir(): String {
        val candidates = listOf(
            File("src/main/assets/ephe"),
            File("app/src/main/assets/ephe")
        )
        val found = candidates.firstOrNull { dir ->
            dir.isDirectory && dir.listFiles()?.any { it.name.endsWith(".se1") } == true
        }
        checkNotNull(found) {
            "Could not locate bundled .se1 ephemeris directory. Tried: ${candidates.map { it.absolutePath }}"
        }
        return found.absolutePath
    }

    fun loadFixtureText(filename: String): String {
        val stream = EphemerisTestFixtures::class.java.classLoader
            ?.getResourceAsStream("fixtures/$filename")
            ?: error("Missing test fixture resource: fixtures/$filename")
        return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    /**
     * Converts `[year, month, day, decimalHour]` UTC tuple from AstroWeb fixtures to [LocalDateTime]
     * preserving nanosecond precision.
     */
    fun utcTupleToLocalDateTime(utc: List<Double>): LocalDateTime {
        val year = utc[0].toInt()
        val month = utc[1].toInt()
        val day = utc[2].toInt()
        val decimalHour = utc[3]
        val totalNanos = (decimalHour * 3_600_000_000_000.0).roundToLong()
        return LocalDateTime.of(year, month, day, 0, 0).plusNanos(totalNanos)
    }

    /**
     * Converts a Julian Day (UT) to UTC [LocalDateTime] rounded to nearest second.
     */
    fun jdToUtcLocalDateTime(jd: Double): LocalDateTime {
        val sweDate = SweDate(jd, SweDate.SE_GREG_CAL)
        val totalSeconds = (sweDate.hour * 3600.0).roundToLong()
        return LocalDateTime.of(sweDate.year, sweDate.month, sweDate.day, 0, 0)
            .plusSeconds(totalSeconds)
    }

    /**
     * Shortest unsigned angular difference in degrees on a 360-degree circle.
     */
    fun angularDiffDegrees(a: Double, b: Double): Double {
        val normA = ((a % 360.0) + 360.0) % 360.0
        val normB = ((b % 360.0) + 360.0) % 360.0
        val diff = abs(normA - normB)
        return if (diff > 180.0) 360.0 - diff else diff
    }

    /**
     * Creates a deterministic reference VedicChart (1990-05-15 10:30 UTC, Kathmandu)
     * using the real Swiss Ephemeris engine for downstream calculator tests.
     */
    fun createReferenceChart(
        houseSystem: HouseSystem = HouseSystem.WHOLE_SIGN
    ): VedicChart {
        val settings = InMemoryCalculationSettingsProvider(
            currentHouseSystem = houseSystem
        )
        return SwissEphemerisEngine.createForJvm(ephemerisDir(), settings).use { engine ->
            engine.calculateVedicChart(
                BirthData(
                    name = "Reference Native",
                    dateTime = LocalDateTime.of(1990, 5, 15, 10, 30, 0),
                    latitude = 27.7172,
                    longitude = 85.3240,
                    timezone = "Asia/Kathmandu",
                    location = "Kathmandu"
                ),
                houseSystem = houseSystem
            )
        }
    }
}
