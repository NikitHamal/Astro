package com.jyotish.sakha.data.api

import android.content.Context
import android.util.Log
import com.jyotish.sakha.di.IoDispatcher
import com.jyotish.sakha.util.TimezoneSanitizer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.GZIPInputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Embedded offline IANA timezone boundary engine.
 *
 * Reads the pre-indexed, gzip-compressed polygon dataset (`tz_boundaries.bin.gz`)
 * lazily on [ioDispatcher] so application cold start is unaffected and the main
 * thread is never blocked. Queries use a 2°×2° spatial grid index + ray-casting
 * point-in-polygon (outer ring inclusive, holes exclusive) and validate every
 * resolved zone ID through [TimezoneSanitizer.resolveZoneIdOrNull].
 */
@Singleton
class OfflineTimezoneEngine internal constructor(
    private val openStream: () -> InputStream,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher
    ) : this(
        openStream = { context.assets.open(ASSET_NAME) },
        ioDispatcher = ioDispatcher
    )

    private val loadMutex = Mutex()

    @Volatile
    private var spatialIndex: SpatialIndex? = null

    @Volatile
    private var loadFailed: Boolean = false

    /**
     * Resolves an IANA timezone ID for [latitude], [longitude] completely offline.
     * Returns `null` for invalid coordinates, international waters, or unmapped gaps.
     */
    suspend fun resolve(latitude: Double, longitude: Double): String? {
        if (!latitude.isFinite() || !longitude.isFinite()) return null
        if (latitude < -90.0 || latitude > 90.0 || longitude < -180.0 || longitude > 180.0) {
            return null
        }

        val index = ensureLoaded() ?: return null
        val rawZone = index.lookup(latitude, longitude) ?: return null
        return sanitizeForDeviceTzdata(rawZone)
    }

    /**
     * Returns all raw IANA timezone IDs present in the bundled dataset.
     * Intended for diagnostics and unit test verification.
     */
    internal suspend fun loadedTimezoneIds(): List<String> {
        return ensureLoaded()?.timezoneIds?.toList() ?: emptyList()
    }

    internal suspend fun ensureLoaded(): SpatialIndex? {
        spatialIndex?.let { return it }
        if (loadFailed) return null

        return withContext(ioDispatcher) {
            loadMutex.withLock {
                spatialIndex?.let { return@withLock it }
                if (loadFailed) return@withLock null

                try {
                    val bytes = readCompressedAsset()
                    val parsed = parseBinaryIndex(bytes)
                    spatialIndex = parsed
                    parsed
                } catch (e: Exception) {
                    loadFailed = true
                    runCatching {
                        Log.e(TAG, "Failed to load offline timezone boundary dataset", e)
                    }
                    null
                }
            }
        }
    }

    private fun readCompressedAsset(): ByteArray {
        return openStream().use { raw ->
            GZIPInputStream(raw, 32 * 1024).use { gz ->
                val out = ByteArrayOutputStream(2 * 1024 * 1024)
                val buffer = ByteArray(32 * 1024)
                while (true) {
                    val read = gz.read(buffer)
                    if (read == -1) break
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            }
        }
    }

    private fun parseBinaryIndex(data: ByteArray): SpatialIndex {
        val reader = ByteReader(data)
        val m0 = reader.readByte()
        val m1 = reader.readByte()
        val m2 = reader.readByte()
        val m3 = reader.readByte()
        require(m0 == 'T'.code && m1 == 'B'.code && m2 == 'N'.code && m3 == 'D'.code) {
            "Invalid timezone boundary magic header"
        }
        val version = reader.readUShort()
        require(version == FORMAT_VERSION) {
            "Unsupported timezone boundary format version: $version"
        }

        val tzCount = reader.readUShort()
        val timezoneIds = Array(tzCount) {
            val len = reader.readUShort()
            reader.readUtf8(len)
        }

        val polyCount = reader.readInt()
        val polygons = Array(polyCount) {
            val tzIndex = reader.readUShort()
            val minLon = reader.readInt()
            val minLat = reader.readInt()
            val maxLon = reader.readInt()
            val maxLat = reader.readInt()
            val ringCount = reader.readUShort()

            val ringLons = Array(ringCount) { IntArray(0) }
            val ringLats = Array(ringCount) { IntArray(0) }
            for (r in 0 until ringCount) {
                val vertexCount = reader.readInt()
                val lons = IntArray(vertexCount)
                val lats = IntArray(vertexCount)
                var curLon = reader.readInt()
                var curLat = reader.readInt()
                lons[0] = curLon
                lats[0] = curLat
                for (v in 1 until vertexCount) {
                    curLon += reader.readZigzagVarint()
                    curLat += reader.readZigzagVarint()
                    lons[v] = curLon
                    lats[v] = curLat
                }
                ringLons[r] = lons
                ringLats[r] = lats
            }

            TimezonePolygon(
                tzIndex = tzIndex,
                minLon = minLon,
                minLat = minLat,
                maxLon = maxLon,
                maxLat = maxLat,
                ringLons = ringLons,
                ringLats = ringLats
            )
        }

        // Build 2°x2° spatial grid index (180 x 90 cells)
        val cellBuckets = Array(GRID_TOTAL_CELLS) { mutableListOf<Int>() }
        for (polyIdx in polygons.indices) {
            val poly = polygons[polyIdx]
            val cMinLon = lonToCell(poly.minLon)
            val cMaxLon = lonToCell(poly.maxLon)
            val cMinLat = latToCell(poly.minLat)
            val cMaxLat = latToCell(poly.maxLat)
            for (cy in cMinLat..cMaxLat) {
                val rowOffset = cy * GRID_LON_CELLS
                for (cx in cMinLon..cMaxLon) {
                    cellBuckets[rowOffset + cx].add(polyIdx)
                }
            }
        }

        val grid = Array(GRID_TOTAL_CELLS) { idx ->
            val bucket = cellBuckets[idx]
            if (bucket.isEmpty()) EMPTY_INT_ARRAY else bucket.toIntArray()
        }

        return SpatialIndex(timezoneIds = timezoneIds, polygons = polygons, grid = grid)
    }

    internal class SpatialIndex(
        val timezoneIds: Array<String>,
        private val polygons: Array<TimezonePolygon>,
        private val grid: Array<IntArray>
    ) {
        fun lookup(latitude: Double, longitude: Double): String? {
            val px = longitude * COORD_SCALE
            val py = latitude * COORD_SCALE
            val cx = lonToCell(px.toInt())
            val cy = latToCell(py.toInt())
            val candidates = grid[cy * GRID_LON_CELLS + cx]
            if (candidates.isEmpty()) return null

            for (polyIdx in candidates) {
                val poly = polygons[polyIdx]
                if (px < poly.minLon || px > poly.maxLon || py < poly.minLat || py > poly.maxLat) {
                    continue
                }
                if (poly.contains(px, py)) {
                    return timezoneIds[poly.tzIndex]
                }
            }
            return null
        }
    }

    internal class TimezonePolygon(
        val tzIndex: Int,
        val minLon: Int,
        val minLat: Int,
        val maxLon: Int,
        val maxLat: Int,
        private val ringLons: Array<IntArray>,
        private val ringLats: Array<IntArray>
    ) {
        fun contains(px: Double, py: Double): Boolean {
            if (!pointInRing(px, py, ringLons[0], ringLats[0])) {
                return false
            }
            for (h in 1 until ringLons.size) {
                if (pointInRing(px, py, ringLons[h], ringLats[h])) {
                    return false
                }
            }
            return true
        }
    }

    private class ByteReader(private val data: ByteArray) {
        private var pos = 0

        fun readByte(): Int = data[pos++].toInt() and 0xFF

        fun readUShort(): Int {
            val b0 = data[pos++].toInt() and 0xFF
            val b1 = data[pos++].toInt() and 0xFF
            return (b0 shl 8) or b1
        }

        fun readInt(): Int {
            val b0 = data[pos++].toInt() and 0xFF
            val b1 = data[pos++].toInt() and 0xFF
            val b2 = data[pos++].toInt() and 0xFF
            val b3 = data[pos++].toInt() and 0xFF
            return (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
        }

        fun readUtf8(length: Int): String {
            val s = String(data, pos, length, Charsets.UTF_8)
            pos += length
            return s
        }

        fun readZigzagVarint(): Int {
            var u = 0
            var shift = 0
            while (true) {
                val b = data[pos++].toInt() and 0xFF
                u = u or ((b and 0x7F) shl shift)
                if ((b and 0x80) == 0) break
                shift += 7
            }
            return (u ushr 1) xor -(u and 1)
        }
    }

    companion object {
        private const val TAG = "OfflineTimezoneEngine"
        internal const val ASSET_NAME = "tz_boundaries.bin.gz"
        private const val FORMAT_VERSION = 1
        private const val COORD_SCALE = 10_000.0
        private const val CELL_DEGREES_E4 = 20_000 // 2 degrees * 10_000
        private const val GRID_LON_CELLS = 180
        private const val GRID_LAT_CELLS = 90
        private const val GRID_TOTAL_CELLS = GRID_LON_CELLS * GRID_LAT_CELLS
        private val EMPTY_INT_ARRAY = IntArray(0)

        /**
         * Compatibility fallbacks for recently renamed/added IANA zones that may be
         * absent on older Android ICU tzdata releases (API 26–32).
         */
        private val ICU_COMPAT_FALLBACKS = mapOf(
            "Europe/Kyiv" to "Europe/Kiev",
            "America/Ciudad_Juarez" to "America/Ojinaga",
            "America/Coyhaique" to "America/Santiago",
            "America/Nuuk" to "America/Godthab",
            "Asia/Qostanay" to "Asia/Almaty",
            "Asia/Yangon" to "Asia/Rangoon",
            "Pacific/Kanton" to "Pacific/Enderbury",
            "Europe/Ulyanovsk" to "Europe/Samara",
            "Europe/Astrakhan" to "Europe/Samara",
            "Europe/Saratov" to "Europe/Samara",
            "Asia/Barnaul" to "Asia/Krasnoyarsk",
            "Asia/Tomsk" to "Asia/Novosibirsk",
            "Asia/Famagusta" to "Asia/Nicosia"
        )

        internal fun sanitizeForDeviceTzdata(rawZoneId: String): String? {
            TimezoneSanitizer.resolveZoneIdOrNull(rawZoneId)?.let { return it.id }
            val fallback = ICU_COMPAT_FALLBACKS[rawZoneId] ?: return null
            return TimezoneSanitizer.resolveZoneIdOrNull(fallback)?.id
        }

        private fun lonToCell(lonE4: Int): Int {
            return ((lonE4 + 1_800_000) / CELL_DEGREES_E4).coerceIn(0, GRID_LON_CELLS - 1)
        }

        private fun latToCell(latE4: Int): Int {
            return ((latE4 + 900_000) / CELL_DEGREES_E4).coerceIn(0, GRID_LAT_CELLS - 1)
        }

        private fun pointInRing(px: Double, py: Double, lons: IntArray, lats: IntArray): Boolean {
            val n = lons.size
            if (n < 3) return false
            var inside = false
            var j = n - 1
            for (i in 0 until n) {
                val xi = lons[i].toDouble()
                val yi = lats[i].toDouble()
                val xj = lons[j].toDouble()
                val yj = lats[j].toDouble()
                val intersects = ((yi > py) != (yj > py)) &&
                    (px < (xj - xi) * (py - yi) / (yj - yi) + xi)
                if (intersects) inside = !inside
                j = i
            }
            return inside
        }
    }
}
