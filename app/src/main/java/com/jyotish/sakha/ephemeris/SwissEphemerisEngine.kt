package com.jyotish.sakha.ephemeris

import android.content.Context
import android.util.LruCache
import android.util.Log
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.VedicAstrologyUtils
import com.jyotish.sakha.util.TimezoneSanitizer
import swisseph.SweConst
import swisseph.SweDate
import swisseph.SwissEph
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.EnumMap
import java.util.concurrent.locks.ReentrantReadWriteLock
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.concurrent.write

class EphemerisInitializationException(
    message: String,
    cause: Throwable? = null
) : RuntimeException(message, cause)

class EphemerisCalculationException(
    message: String,
    cause: Throwable? = null
) : RuntimeException(message, cause)

data class PlanetSignSample(
    val planet: Planet,
    val longitude: Double,
    val speed: Double,
    val sign: ZodiacSign
)

enum class AyanamsaType(
    internal val sweConstant: Int,
    val displayName: String
) {
    LAHIRI(SweConst.SE_SIDM_LAHIRI, "Lahiri"),
    RAMAN(SweConst.SE_SIDM_RAMAN, "Raman"),
    KRISHNAMURTI(SweConst.SE_SIDM_KRISHNAMURTI, "Krishnamurti"),
    TRUE_CHITRAPAKSHA(SweConst.SE_SIDM_TRUE_CITRA, "True Chitrapaksha"),
    YUKTESHWAR(SweConst.SE_SIDM_YUKTESHWAR, "Yukteshwar"),
    FAGAN_BRADLEY(SweConst.SE_SIDM_FAGAN_BRADLEY, "Fagan-Bradley"),
    JN_BHASIN(SweConst.SE_SIDM_JN_BHASIN, "J.N. Bhasin"),
    SAYANA(-1, "Sayana (Tropical)");
}

@Singleton
class SwissEphemerisEngine internal constructor(
    private val context: Context,
    private val swissEph: SwissEph,
    private val ephemerisPath: String,
    private val ayanamsaType: AyanamsaType,
    private val hasHighPrecisionEphemeris: Boolean,
    private val hasJplEphemeris: Boolean,
    private val astroSettings: com.jyotish.sakha.data.preferences.AstrologySettingsManager
) : AutoCloseable {

    private val lock = ReentrantReadWriteLock()
    @Volatile
    private var isClosed = false

    private val planetResultBuffer = DoubleArray(PLANET_RESULT_SIZE)
    private val houseCuspsBuffer = DoubleArray(HOUSE_CUSPS_ARRAY_SIZE)
    private val ascMcBuffer = DoubleArray(ASC_MC_ARRAY_SIZE)
    private var lastSiderealMode: Int = -1

    // Only request SEFLG_JPLEPH when actual JPL .eph files are present.
    // Requesting SEFLG_JPLEPH with Swiss .se1 files caused SwissEph to attempt
    // opening de431.eph on disk and fall back on EVERY single swe_calc_ut call.
    private val calculationFlags: Int = when {
        hasJplEphemeris -> BASE_CALC_FLAGS or SweConst.SEFLG_JPLEPH
        hasHighPrecisionEphemeris -> BASE_CALC_FLAGS or SweConst.SEFLG_SWIEPH
        else -> BASE_CALC_FLAGS
    }

    // Charts are small and expensive to recompute; a size of 10 evicted as soon as a
    // user compared a few profiles or flipped ayanamsa/house-system settings.
    private val calculationCache = LruCache<String, VedicChart>(CHART_CACHE_SIZE)

    companion object {
        private const val TAG = "SwissEphemerisEngine"

        private const val PLANET_RESULT_SIZE = 6
        // Keep one extra slot to guard against JNI wrapper edge cases where index 13 is touched.
        // We still consume houses from indices 1..12.
        private const val HOUSE_CUSPS_ARRAY_SIZE = 14
        private const val ASC_MC_ARRAY_SIZE = 10
        private const val ASC_INDEX = 0
        private const val MC_INDEX = 1

        private const val BASE_CALC_FLAGS = SweConst.SEFLG_SIDEREAL or SweConst.SEFLG_SPEED

        private const val MIN_LATITUDE = -90.0
        private const val MAX_LATITUDE = 90.0
        private const val MIN_LONGITUDE = -180.0
        private const val MAX_LONGITUDE = 180.0

        private const val DEGREES_PER_CIRCLE = 360.0
        private const val DEGREES_PER_SIGN = 30.0
        private const val MINUTES_PER_DEGREE = 60.0
        private const val SECONDS_PER_MINUTE = 60.0
        private const val HOURS_PER_DAY = 24.0

        private const val KETU_OFFSET = 180.0

        private const val CHART_CACHE_SIZE = 48

        /** Precision threshold for house boundary detection (approx 1 arc second). */
        private const val CUSP_EPSILON = 1.0 / 3600.0

        /** +/-0.01 deg as recommended in findings. */
        private const val CUSP_PROXIMITY_THRESHOLD = 0.01

        private const val HOUSE_COUNT = 12

        private const val EPHEMERIS_SUBDIR = "ephe"

        private val JPL_EPHEMERIS_PATTERN = Regex("^de\\d{3}[ls]?\\.eph$", RegexOption.IGNORE_CASE)
        private val SWISS_EPHEMERIS_PATTERN = Regex("^se.*\\.se1$", RegexOption.IGNORE_CASE)

        @Volatile
        private var instance: SwissEphemerisEngine? = null

        @JvmStatic
        fun getInstance(
            context: Context,
            ayanamsaType: AyanamsaType = AyanamsaType.LAHIRI,
            astroSettings: com.jyotish.sakha.data.preferences.AstrologySettingsManager = 
                com.jyotish.sakha.data.preferences.AstrologySettingsManager.getInstance(context)
        ): SwissEphemerisEngine =
            instance ?: synchronized(this) {
                instance ?: create(context.applicationContext, ayanamsaType, astroSettings).also {
                    instance = it
                }
            }

        private fun create(
            context: Context,
            ayanamsaType: AyanamsaType = AyanamsaType.LAHIRI,
            astroSettings: com.jyotish.sakha.data.preferences.AstrologySettingsManager
        ): SwissEphemerisEngine {
            val ephemerisDir = File(context.filesDir, EPHEMERIS_SUBDIR)

            if (!ephemerisDir.exists() && !ephemerisDir.mkdirs()) {
                throw EphemerisInitializationException(
                    "Failed to create ephemeris directory: ${ephemerisDir.absolutePath}"
                )
            }

            copyEphemerisFilesFromAssets(context, ephemerisDir)

            val hasJpl = hasJplEphemeris(ephemerisDir)
            val hasHighPrecision = hasJpl || hasSwissEphemeris(ephemerisDir)
            if (hasJpl) {
                Log.i(TAG, "JPL ephemeris files detected - using SEFLG_JPLEPH")
            } else if (hasHighPrecision) {
                Log.i(TAG, "Swiss Ephemeris .se1 files detected - using SEFLG_SWIEPH")
            } else {
                Log.i(TAG, "Using built-in ephemeris")
            }

            val swissEph = SwissEph()

            try {
                swissEph.swe_set_ephe_path(ephemerisDir.absolutePath)
                if (ayanamsaType.sweConstant != -1) {
                    swissEph.swe_set_sid_mode(ayanamsaType.sweConstant, 0.0, 0.0)
                }

                return SwissEphemerisEngine(
                    context = context,
                    swissEph = swissEph,
                    ephemerisPath = ephemerisDir.absolutePath,
                    ayanamsaType = ayanamsaType,
                    hasHighPrecisionEphemeris = hasHighPrecision,
                    hasJplEphemeris = hasJpl,
                    astroSettings = astroSettings
                )
            } catch (e: Exception) {
                try {
                    swissEph.swe_close()
                } catch (closeError: Exception) {
                    Log.w(TAG, "Error closing SwissEph during initialization failure", closeError)
                }
                throw EphemerisInitializationException(
                    "Failed to initialize Swiss Ephemeris engine",
                    e
                )
            }
        }

        private fun copyEphemerisFilesFromAssets(context: Context, targetDir: File) {
            val assetManager = context.assets

            val ephemerisFiles = try {
                assetManager.list(EPHEMERIS_SUBDIR)?.toList() ?: emptyList()
            } catch (e: IOException) {
                Log.w(TAG, "Ephemeris assets not found; calculations will use internal algorithms", e)
                return
            }

            if (ephemerisFiles.isEmpty()) {
                Log.d(TAG, "No ephemeris files in assets directory")
                return
            }

            var copiedCount = 0
            var skippedCount = 0

            for (filename in ephemerisFiles) {
                val targetFile = File(targetDir, filename)

                if (targetFile.exists()) {
                    skippedCount++
                    continue
                }

                try {
                    assetManager.open("$EPHEMERIS_SUBDIR/$filename").use { input ->
                        targetFile.outputStream().buffered().use { output ->
                            input.copyTo(output, bufferSize = 8192)
                        }
                    }
                    copiedCount++
                } catch (e: IOException) {
                    Log.e(TAG, "Failed to copy ephemeris file: $filename", e)
                }
            }

            Log.i(TAG, "Ephemeris files: $copiedCount copied, $skippedCount already present")
        }

        private fun hasJplEphemeris(ephemerisDir: File): Boolean {
            if (!ephemerisDir.exists() || !ephemerisDir.isDirectory) return false
            return ephemerisDir.listFiles()?.any { file ->
                file.isFile && JPL_EPHEMERIS_PATTERN.matches(file.name)
            } == true
        }

        private fun hasSwissEphemeris(ephemerisDir: File): Boolean {
            if (!ephemerisDir.exists() || !ephemerisDir.isDirectory) return false
            return ephemerisDir.listFiles()?.any { file ->
                file.isFile && SWISS_EPHEMERIS_PATTERN.matches(file.name)
            } == true
        }

        private fun normalizeDegree(degree: Double): Double {
            var result = degree % DEGREES_PER_CIRCLE
            if (result < 0.0) result += DEGREES_PER_CIRCLE
            return result
        }

        private fun angularDistance(deg1: Double, deg2: Double): Double {
            val diff = kotlin.math.abs(deg1 - deg2)
            return if (diff > 180.0) DEGREES_PER_CIRCLE - diff else diff
        }
    }

    val currentAyanamsaType: AyanamsaType
        get() = ayanamsaType

    val isUsingHighPrecisionEphemeris: Boolean
        get() = hasHighPrecisionEphemeris

    internal val isTrueNodeMode: Boolean
        get() = astroSettings.nodeMode.value == com.jyotish.sakha.data.preferences.NodeCalculationMode.TRUE

    internal fun cacheSnapshotKeys(): Set<String> = calculationCache.snapshot().keys

    /**
     * Lightweight, cache-bypassing lookup of ecliptic longitude, speed, and zodiac sign
     * for only the requested planets at a single local date-time.
     *
     * Skips house cusps, ayanamsa query, nakshatra math, and [calculationCache] writes.
     * Derives [Planet.KETU] from [Planet.RAHU] via [KETU_OFFSET] without a second
     * `swe_calc_ut` call when both are requested.
     */
    fun calculatePlanetSigns(
        dateTime: LocalDateTime,
        timezone: String,
        planets: Collection<Planet>
    ): Map<Planet, PlanetSignSample> {
        if (planets.isEmpty()) return emptyMap()
        return calculatePlanetSignsBatch(listOf(dateTime), timezone, planets).first()
    }

    /**
     * Batched, cache-bypassing lookup of ecliptic longitude, speed, and zodiac sign
     * across multiple local date-times under a single [lock] write acquisition.
     *
     * Converts all local date-times to Julian Days via [convertToUtc] outside the lock
     * so DST gap/overlap behavior matches [calculateVedicChart] while minimizing lock hold time.
     */
    fun calculatePlanetSignsBatch(
        dateTimes: List<LocalDateTime>,
        timezone: String,
        planets: Collection<Planet>
    ): List<Map<Planet, PlanetSignSample>> {
        ensureOpen()
        if (dateTimes.isEmpty()) return emptyList()
        if (planets.isEmpty()) return List(dateTimes.size) { emptyMap() }

        val julianDays = DoubleArray(dateTimes.size) { index ->
            val utcDateTime = convertToUtc(dateTimes[index], timezone)
            calculateJulianDay(utcDateTime)
        }

        return lock.write {
            val currentAyanamsa = astroSettings.ayanamsa.value
            val isSidereal = currentAyanamsa.swissEphId != -1
            applyAyanamsaModeIfNeeded(currentAyanamsa)

            val nodeSweId = nodeSweId(astroSettings.nodeMode.value)
            val planetFlags = planetCalculationFlags(isSidereal)

            ArrayList<Map<Planet, PlanetSignSample>>(julianDays.size).apply {
                for (julianDay in julianDays) {
                    val samples = EnumMap<Planet, PlanetSignSample>(Planet::class.java)
                    var hasNodeCalc = false
                    var nodeRawLongitude = 0.0
                    var nodeSpeed = 0.0

                    for (planet in planets) {
                        if (planet == Planet.RAHU || planet == Planet.KETU) {
                            if (!hasNodeCalc) {
                                planetResultBuffer.fill(0.0)
                                val calcResult = swissEph.swe_calc_ut(
                                    julianDay,
                                    nodeSweId,
                                    planetFlags,
                                    planetResultBuffer,
                                    null
                                )
                                if (calcResult < 0) {
                                    throw EphemerisCalculationException(
                                        "Failed to calculate ${planet.displayName}: Swiss Ephemeris calculation error (code: $calcResult)"
                                    )
                                }
                                nodeRawLongitude = planetResultBuffer[0]
                                nodeSpeed = planetResultBuffer[3]
                                hasNodeCalc = true
                            }
                            val rawLon = if (planet == Planet.KETU) {
                                normalizeDegree(nodeRawLongitude + KETU_OFFSET)
                            } else {
                                nodeRawLongitude
                            }
                            val normalizedLon = VedicAstrologyUtils.normalizeLongitude(rawLon)
                            samples[planet] = PlanetSignSample(
                                planet = planet,
                                longitude = normalizedLon,
                                speed = nodeSpeed,
                                sign = ZodiacSign.fromLongitude(normalizedLon)
                            )
                        } else {
                            planetResultBuffer.fill(0.0)
                            val calcResult = swissEph.swe_calc_ut(
                                julianDay,
                                planet.swissEphId,
                                planetFlags,
                                planetResultBuffer,
                                null
                            )
                            if (calcResult < 0) {
                                throw EphemerisCalculationException(
                                    "Failed to calculate ${planet.displayName}: Swiss Ephemeris calculation error (code: $calcResult)"
                                )
                            }
                            val normalizedLon = VedicAstrologyUtils.normalizeLongitude(planetResultBuffer[0])
                            samples[planet] = PlanetSignSample(
                                planet = planet,
                                longitude = normalizedLon,
                                speed = planetResultBuffer[3],
                                sign = ZodiacSign.fromLongitude(normalizedLon)
                            )
                        }
                    }
                    add(samples)
                }
            }
        }
    }

    fun calculateVedicChart(
        birthData: BirthData,
        houseSystem: HouseSystem? = null
    ): VedicChart {
        validateBirthData(birthData)
        ensureOpen()

        val effectiveHouseSystem = houseSystem ?: astroSettings.houseSystem.value
        val currentAyanamsa = astroSettings.ayanamsa.value
        val currentNodeMode = astroSettings.nodeMode.value
        val cacheKey = getCacheKey(
            birthData = birthData,
            houseSystem = effectiveHouseSystem,
            ayanamsaName = currentAyanamsa.name,
            nodeModeName = currentNodeMode.name
        )
        val cachedChart = calculationCache.get(cacheKey)
        if (cachedChart != null) {
            Log.d(TAG, "Chart cache hit for key: $cacheKey")
            return cachedChart
        }

        Log.d(TAG, "Chart cache miss for key: $cacheKey, calculating...")
        return lock.write {
            // Double-check cache inside lock to prevent race conditions
            calculationCache.get(cacheKey)?.let { return@write it }

            val newChart = performChartCalculation(birthData, effectiveHouseSystem)
            calculationCache.put(cacheKey, newChart)
            newChart
        }
    }

    private fun getCacheKey(
        birthData: BirthData,
        houseSystem: HouseSystem,
        ayanamsaName: String,
        nodeModeName: String
    ): String {
        return "${birthData.dateTime}_${birthData.latitude}_${birthData.longitude}_${birthData.timezone}_${houseSystem.name}_${ayanamsaName}_${nodeModeName}"
    }

    fun calculatePlanetPosition(
        planet: Planet,
        dateTime: LocalDateTime,
        timezone: String,
        latitude: Double,
        longitude: Double
    ): PlanetPosition {
        ensureOpen()

        val utcDateTime = convertToUtc(dateTime, timezone)
        val julianDay = calculateJulianDay(utcDateTime)

        return lock.write {
            calculateSinglePlanetPosition(planet, julianDay, latitude, longitude)
        }
    }

    fun getAyanamsa(julianDay: Double): Double {
        ensureOpen()
        // Write lock, not read: SwissEph keeps mutable internal state and the sidereal mode
        // is switched under the write lock elsewhere. A shared read lock let this run
        // concurrently with those mutations.
        return lock.write {
            swissEph.swe_get_ayanamsa_ut(julianDay)
        }
    }

    fun getAyanamsaForDateTime(dateTime: LocalDateTime, timezone: String = "UTC"): Double {
        val utcDateTime = convertToUtc(dateTime, timezone)
        val julianDay = calculateJulianDay(utcDateTime)
        return getAyanamsa(julianDay)
    }

    fun getCurrentAyanamsa(): Double {
        val now = LocalDateTime.now(ZoneId.of("UTC"))
        val julianDay = calculateJulianDay(now)
        return getAyanamsa(julianDay)
    }

    fun calculateJulianDayForDateTime(dateTime: LocalDateTime, timezone: String): Double {
        val utcDateTime = convertToUtc(dateTime, timezone)
        return calculateJulianDay(utcDateTime)
    }

    private fun performChartCalculation(
        birthData: BirthData,
        houseSystem: HouseSystem
    ): VedicChart {
        val utcDateTime = convertToUtc(birthData.dateTime, birthData.timezone)
        val julianDay = calculateJulianDay(utcDateTime)

        // Dynamically set Ayanamsa based on settings
        val currentAyanamsa = astroSettings.ayanamsa.value
        val isSidereal = currentAyanamsa.swissEphId != -1

        applyAyanamsaModeIfNeeded(currentAyanamsa)

        val ayanamsa = if (isSidereal) swissEph.swe_get_ayanamsa_ut(julianDay) else 0.0
        val currentFlags = houseCalculationFlags(isSidereal)

        houseCuspsBuffer.fill(0.0)
        ascMcBuffer.fill(0.0)

        val houseResult = swissEph.swe_houses(
            julianDay,
            currentFlags,
            birthData.latitude.toDouble(),
            birthData.longitude.toDouble(),
            houseSystem.code.code,
            houseCuspsBuffer,
            ascMcBuffer
        )

        if (houseResult < 0) {
            throw EphemerisCalculationException(
                "House calculation failed with code: $houseResult"
            )
        }

        val ascendant = ascMcBuffer[ASC_INDEX]
        val midheaven = ascMcBuffer[MC_INDEX]

        // Primitive cusp array for the per-planet hot path: house lookup runs once per
        // planet and previously boxed every comparison through List<Double>.
        val houseCusps = DoubleArray(HOUSE_COUNT) { houseCuspsBuffer[it + 1] }

        // Settings reads, sidereal-mode application and flag derivation are invariant across
        // the planet loop. They used to be repeated for each of the ~11 planets.
        val nodeSweId = nodeSweId(astroSettings.nodeMode.value)
        val planetFlags = planetCalculationFlags(isSidereal)

        // Compute Rahu once and derive Ketu directly (180° offset, identical node speed/lat/dist)
        // to avoid a duplicate swe_calc_ut(julianDay, nodeSweId) call on every chart.
        var cachedNodeRaw: DoubleArray? = null
        val planetPositions = Planet.ALL_PLANETS.map { planet ->
            if (planet == Planet.KETU && cachedNodeRaw != null) {
                buildPlanetPositionFromBuffer(
                    planet = planet,
                    rawBuffer = cachedNodeRaw!!,
                    houseCusps = houseCusps,
                    houseSystem = houseSystem,
                    ascendant = ascendant
                )
            } else {
                val pos = calculatePlanetPositionInternal(
                    planet = planet,
                    julianDay = julianDay,
                    houseCusps = houseCusps,
                    houseSystem = houseSystem,
                    ascendant = ascendant,
                    nodeSweId = nodeSweId,
                    planetFlags = planetFlags
                )
                if (planet == Planet.RAHU) {
                    cachedNodeRaw = planetResultBuffer.copyOf()
                }
                pos
            }
        }

        return VedicChart(
            birthData = birthData,
            julianDay = julianDay,
            ayanamsa = ayanamsa,
            ayanamsaName = currentAyanamsa.name,
            ascendant = ascendant,
            midheaven = midheaven,
            planetPositions = planetPositions,
            houseCusps = houseCusps.toList(),
            houseSystem = houseSystem
        )
    }

    private fun calculateSinglePlanetPosition(
        planet: Planet,
        julianDay: Double,
        latitude: Double,
        longitude: Double
    ): PlanetPosition {
        houseCuspsBuffer.fill(0.0)
        ascMcBuffer.fill(0.0)

        val currentAyanamsa = astroSettings.ayanamsa.value
        val isSidereal = currentAyanamsa.swissEphId != -1

        applyAyanamsaModeIfNeeded(currentAyanamsa)

        val currentFlags = houseCalculationFlags(isSidereal)
        val effectiveHouseSystem = astroSettings.houseSystem.value
        
        swissEph.swe_houses(
            julianDay,
            currentFlags,
            latitude,
            longitude,
            effectiveHouseSystem.code.code,
            houseCuspsBuffer,
            ascMcBuffer
        )

        val houseCusps = DoubleArray(HOUSE_COUNT) { houseCuspsBuffer[it + 1] }
        return calculatePlanetPositionInternal(
            planet = planet,
            julianDay = julianDay,
            houseCusps = houseCusps,
            houseSystem = effectiveHouseSystem,
            ascendant = ascMcBuffer[ASC_INDEX],
            nodeSweId = nodeSweId(astroSettings.nodeMode.value),
            planetFlags = planetCalculationFlags(isSidereal)
        )
    }

    /**
     * Callers are responsible for having applied the sidereal mode and for supplying the
     * node id and calculation flags derived from the current settings, so that those
     * settings lookups happen once per chart instead of once per planet.
     */
    private fun calculatePlanetPositionInternal(
        planet: Planet,
        julianDay: Double,
        houseCusps: DoubleArray,
        houseSystem: HouseSystem,
        ascendant: Double,
        nodeSweId: Int,
        planetFlags: Int
    ): PlanetPosition {
        planetResultBuffer.fill(0.0)

        val sweId = if (planet == Planet.KETU || planet == Planet.RAHU) nodeSweId else planet.swissEphId

        val calcResult = swissEph.swe_calc_ut(
            julianDay,
            sweId,
            planetFlags,
            planetResultBuffer,
            null
        )

        if (calcResult < 0) {
            val errorMessage = "Swiss Ephemeris calculation error (code: $calcResult)"
            throw EphemerisCalculationException(
                "Failed to calculate ${planet.displayName}: $errorMessage"
            )
        }

        return buildPlanetPositionFromBuffer(
            planet = planet,
            rawBuffer = planetResultBuffer,
            houseCusps = houseCusps,
            houseSystem = houseSystem,
            ascendant = ascendant
        )
    }

    private fun buildPlanetPositionFromBuffer(
        planet: Planet,
        rawBuffer: DoubleArray,
        houseCusps: DoubleArray,
        houseSystem: HouseSystem,
        ascendant: Double
    ): PlanetPosition {
        var rawLongitude = rawBuffer[0]
        val latitude = rawBuffer[1]
        val distance = rawBuffer[2]
        val speed = rawBuffer[3]

        if (planet == Planet.KETU) {
            // Ketu is calculated as 180° offset from Rahu (North Node).
            // In high-precision True Node mode, they are theoretically 180° apart
            // geocentrically, but we calculate it here by applying the offset.
            // Note: Speed is NOT flipped as Ketu moves with Rahu in the same direction.
            rawLongitude = normalizeDegree(rawLongitude + KETU_OFFSET)
        }

        val normalizedLongitude = VedicAstrologyUtils.normalizeLongitude(rawLongitude)

        val sign = ZodiacSign.fromLongitude(normalizedLongitude)
        val degreeInSign = normalizedLongitude % DEGREES_PER_SIGN

        val wholeDegrees = degreeInSign.toInt()
        val fractionalDegrees = degreeInSign - wholeDegrees
        val totalMinutes = fractionalDegrees * MINUTES_PER_DEGREE
        val wholeMinutes = totalMinutes.toInt()
        val fractionalMinutes = totalMinutes - wholeMinutes
        val seconds = fractionalMinutes * SECONDS_PER_MINUTE

        val isRetrograde = speed < 0.0

        val (nakshatra, pada) = Nakshatra.fromLongitude(normalizedLongitude)

        val house = if (houseSystem == HouseSystem.WHOLE_SIGN) {
            determineWholeSignHouse(sign, ascendant)
        } else {
            determineHouse(normalizedLongitude, houseCusps)
        }
        val isOnCusp = if (houseSystem == HouseSystem.WHOLE_SIGN) {
            false
        } else {
            isNearHouseCusp(normalizedLongitude, houseCusps)
        }

        return PlanetPosition(
            planet = planet,
            longitude = normalizedLongitude,
            latitude = latitude,
            distance = distance,
            speed = speed,
            sign = sign,
            degree = wholeDegrees.toDouble(),
            minutes = wholeMinutes.toDouble(),
            seconds = seconds,
            isRetrograde = isRetrograde,
            nakshatra = nakshatra,
            nakshatraPada = pada,
            house = house,
            isOnHouseCusp = isOnCusp
        )
    }

    private fun isNearHouseCusp(longitude: Double, houseCusps: DoubleArray): Boolean {
        for (cusp in houseCusps) {
            if (angularDistance(longitude, cusp) <= CUSP_PROXIMITY_THRESHOLD) return true
        }
        return false
    }

    private fun determineWholeSignHouse(sign: ZodiacSign, ascendant: Double): Int {
        val ascendantSign = ZodiacSign.fromLongitude(normalizeDegree(ascendant))
        return ((sign.number - ascendantSign.number + 12) % 12) + 1
    }

    private fun determineHouse(longitude: Double, houseCusps: DoubleArray): Int {
        val normalizedLong = normalizeDegree(longitude)

        for (houseNum in 1..HOUSE_COUNT) {
            val cuspStart = houseCusps[houseNum - 1]
            val cuspEnd = if (houseNum == HOUSE_COUNT) houseCusps[0] else houseCusps[houseNum]

            val relativeLong = normalizeDegree(normalizedLong - cuspStart)
            val houseWidth = normalizeDegree(cuspEnd - cuspStart)

            if (relativeLong < (houseWidth - CUSP_EPSILON)) {
                return houseNum
            }
        }

        // Fallback for edge cases exactly on the 12th house cusp boundary
        return findClosestHouse(normalizedLong, houseCusps)
    }

    private fun findClosestHouse(longitude: Double, houseCusps: DoubleArray): Int {
        var closestHouse = 1
        var minDistance = DEGREES_PER_CIRCLE

        for (houseNum in 1..HOUSE_COUNT) {
            val cusp = houseCusps[houseNum - 1]
            // Calculate distance to both start and center of house for better precision
            val distance = angularDistance(longitude, cusp)
            if (distance < minDistance) {
                minDistance = distance
                closestHouse = houseNum
            }
        }

        Log.d(TAG, "House determination: Planet at $longitude matched to house $closestHouse (dist $minDistance)")
        return closestHouse
    }

    private fun applyAyanamsaModeIfNeeded(currentAyanamsa: com.jyotish.sakha.core.model.Ayanamsa) {
        if (currentAyanamsa.swissEphId == -1) {
            lastSiderealMode = -1
            return
        }

        if (lastSiderealMode != currentAyanamsa.swissEphId) {
            swissEph.swe_set_sid_mode(currentAyanamsa.swissEphId, 0.0, 0.0)
            lastSiderealMode = currentAyanamsa.swissEphId
        }
    }

    private fun nodeSweId(nodeMode: com.jyotish.sakha.data.preferences.NodeCalculationMode): Int {
        return if (nodeMode == com.jyotish.sakha.data.preferences.NodeCalculationMode.TRUE) {
            SweConst.SE_TRUE_NODE
        } else {
            SweConst.SE_MEAN_NODE
        }
    }

    private fun houseCalculationFlags(isSidereal: Boolean): Int {
        return if (isSidereal) SweConst.SEFLG_SIDEREAL else 0
    }

    private fun planetCalculationFlags(isSidereal: Boolean): Int {
        return if (isSidereal) calculationFlags else calculationFlags and SweConst.SEFLG_SIDEREAL.inv()
    }

    private fun calculateJulianDay(utcDateTime: LocalDateTime): Double {
        val decimalHours = utcDateTime.hour +
                (utcDateTime.minute / 60.0) +
                (utcDateTime.second / 3600.0) +
                (utcDateTime.nano / 3_600_000_000_000.0)

        val sweDate = SweDate(
            utcDateTime.year,
            utcDateTime.monthValue,
            utcDateTime.dayOfMonth,
            decimalHours,
            SweDate.SE_GREG_CAL
        )

        return sweDate.julDay
    }

    private fun convertToUtc(dateTime: LocalDateTime, timezone: String): LocalDateTime {
        return try {
            val zoneId = resolveZoneId(timezone)
            val rules = zoneId.rules
            val validOffsets = rules.getValidOffsets(dateTime)
            val zonedDateTime = when {
                validOffsets.size == 1 -> ZonedDateTime.ofLocal(dateTime, zoneId, validOffsets[0])
                validOffsets.isEmpty() -> throw IllegalArgumentException(
                    "Invalid local date-time for timezone (DST gap): $dateTime in $timezone"
                )
                else -> {
                    // Overlap (typically DST clock rollback): consistently pick the earlier offset.
                    ZonedDateTime.ofLocal(dateTime, zoneId, validOffsets.first())
                }
            }
            zonedDateTime.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime()
        } catch (e: IllegalArgumentException) {
            throw e
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid timezone: $timezone", e)
        }
    }

    private fun validateBirthData(birthData: BirthData) {
        val lat = birthData.latitude.toDouble()
        val lon = birthData.longitude.toDouble()

        require(lat in MIN_LATITUDE..MAX_LATITUDE) {
            "Latitude must be between $MIN_LATITUDE and $MAX_LATITUDE degrees, got: $lat"
        }

        require(lon in MIN_LONGITUDE..MAX_LONGITUDE) {
            "Longitude must be between $MIN_LONGITUDE and $MAX_LONGITUDE degrees, got: $lon"
        }

        require(birthData.timezone.isNotBlank()) {
            "Timezone must not be blank"
        }

        try {
            resolveZoneId(birthData.timezone)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid timezone identifier: ${birthData.timezone}", e)
        }

        val dateTime = birthData.dateTime
        require(dateTime.year in 1..9999) {
            "Year must be between 1 and 9999, got: ${dateTime.year}"
        }
    }

    private fun ensureOpen() {
        check(!isClosed) {
            "SwissEphemerisEngine has been closed and cannot be used"
        }
    }

    private fun resolveZoneId(timezone: String): ZoneId {
        return TimezoneSanitizer.resolveZoneId(timezone)
    }

    override fun close() {
        if (isClosed) return

        lock.write {
            if (!isClosed) {
                try {
                    swissEph.swe_close()
                } catch (e: Exception) {
                    Log.e(TAG, "Error during SwissEph close", e)
                } finally {
                    isClosed = true
                    instance = null
                    Log.d(TAG, "SwissEphemerisEngine closed successfully")
                }
            }
        }
    }

    override fun toString(): String {
        return "SwissEphemerisEngine(" +
                "ayanamsa=${ayanamsaType.displayName}, " +
                "jplMode=$hasHighPrecisionEphemeris, " +
                "closed=$isClosed)"
    }
}

inline fun <R> SwissEphemerisEngine.use(block: (SwissEphemerisEngine) -> R): R {
    var exception: Throwable? = null
    try {
        return block(this)
    } catch (e: Throwable) {
        exception = e
        throw e
    } finally {
        try {
            close()
        } catch (closeException: Throwable) {
            exception?.addSuppressed(closeException)
        }
    }
}
