package com.jyotish.sakha.data.api

import android.content.Context
import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resumeWithException

@Singleton
class GeocodingService private constructor(
    private val context: Context?,
    private val clockMs: () -> Long,
    private val rateLimitDelayMs: Long,
    private val delayFn: suspend (Long) -> Unit
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(
        context = context,
        clockMs = { System.nanoTime() / 1_000_000L },
        rateLimitDelayMs = RATE_LIMIT_DELAY_MS,
        delayFn = { delay(it) }
    )

    internal constructor(
        clockMs: () -> Long,
        rateLimitDelayMs: Long = RATE_LIMIT_DELAY_MS,
        delayFn: suspend (Long) -> Unit = { delay(it) }
    ) : this(
        context = null,
        clockMs = clockMs,
        rateLimitDelayMs = rateLimitDelayMs,
        delayFn = delayFn
    )

    private val userAgent: String by lazy {
        val ctx = context ?: return@lazy "JyotishSakha/1.0 (Vedic Astrology App; contact@jyotishsakha.app)"
        try {
            val packageInfo = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
            val versionName = packageInfo.versionName ?: "1.0"
            val appName = ctx.applicationInfo.loadLabel(ctx.packageManager).toString()
            "$appName/$versionName (${ctx.packageName}; contact@jyotishsakha.app)"
        } catch (e: Exception) {
            "JyotishSakha/1.0 (Vedic Astrology App; contact@jyotishsakha.app)"
        }
    }

    private val rateLimitMutex = Mutex()
    private var nextAllowedRequestTimeMs: Long? = null

    private val searchCache = object : LinkedHashMap<String, List<GeocodingResult>>(
        CACHE_MAX_SIZE, 0.75f, true
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<GeocodingResult>>): Boolean {
            return size > CACHE_MAX_SIZE
        }
    }
    private val cacheLock = Any()

    private val reverseCache = ConcurrentHashMap<String, String>(CACHE_MAX_SIZE)

    private val timezoneCache = ConcurrentHashMap<String, String>(CACHE_MAX_SIZE)

    sealed class GeocodingError : Exception() {
        data class NetworkError(override val message: String, override val cause: Throwable? = null) : GeocodingError()
        data class ApiError(val code: Int, override val message: String) : GeocodingError()
        data class ParseError(override val message: String, override val cause: Throwable? = null) : GeocodingError()
        data class ValidationError(override val message: String) : GeocodingError()
        data object RateLimitExceeded : GeocodingError() {
            private fun readResolve(): Any = RateLimitExceeded
            override val message: String = "Rate limit exceeded. Please try again later."
        }
    }

    data class GeocodingResult(
        val displayName: String,
        val latitude: Double,
        val longitude: Double,
        val type: String,
        val importance: Double,
        val city: String?,
        val state: String?,
        val country: String?,
        val placeId: String? = null
    ) {
        val formattedShortName: String
            get() = buildString {
                append(city ?: displayName.split(",").firstOrNull()?.trim() ?: "Unknown")
                state?.let { append(", $it") }
                country?.let { append(", $it") }
            }

        val coordinatesFormatted: String
            get() = String.format(Locale.US, "%.4f°, %.4f°", latitude, longitude)
    }

    suspend fun searchLocation(
        query: String,
        limit: Int = 5
    ): Result<List<GeocodingResult>> = withContext(Dispatchers.IO) {
        val trimmedQuery = query.trim()
        
        if (trimmedQuery.isBlank()) {
            return@withContext Result.success(emptyList())
        }

        if (trimmedQuery.length < 2) {
            return@withContext Result.failure(
                GeocodingError.ValidationError("Query must be at least 2 characters")
            )
        }

        val cacheKey = "${trimmedQuery.lowercase(Locale.US)}_$limit"
        synchronized(cacheLock) {
            searchCache[cacheKey]?.let { cached ->
                Log.d(TAG, "Cache hit for query: $trimmedQuery")
                return@withContext Result.success(cached)
            }
        }

        // Offline catalog lookup (e.g. Nepal districts, major cities)
        val offlineMatches = OfflineLocationCatalog.search(trimmedQuery, limit)
            .map { it.toGeocodingResult() }

        // 1. Google Places Autocomplete (same provider as the web app).
        tryGoogleSearch(trimmedQuery, limit)?.let { googleResults ->
            val merged = (offlineMatches + googleResults).distinctBy { it.displayName }.take(limit)
            synchronized(cacheLock) {
                searchCache[cacheKey] = merged
            }
            return@withContext Result.success(merged)
        }

        // 2. Nominatim fallback (throttled per attempt + retried as before).
        val nominatimResult = executeWithRetry {
            executeWithRateLimit {
                performSearch(trimmedQuery, limit)
            }
        }

        if (nominatimResult.isSuccess) {
            val onlineResults = nominatimResult.getOrDefault(emptyList())
            val merged = (offlineMatches + onlineResults).distinctBy { it.displayName }.take(limit)
            synchronized(cacheLock) {
                searchCache[cacheKey] = merged
            }
            Result.success(merged)
        } else {
            // If network request failed (e.g. offline mode), return offline catalog results if available
            if (offlineMatches.isNotEmpty()) {
                synchronized(cacheLock) {
                    searchCache[cacheKey] = offlineMatches
                }
                Result.success(offlineMatches)
            } else {
                nominatimResult
            }
        }
    }

    suspend fun reverseGeocode(
        latitude: Double,
        longitude: Double
    ): Result<String?> = withContext(Dispatchers.IO) {
        if (latitude < -90 || latitude > 90) {
            return@withContext Result.failure(
                GeocodingError.ValidationError("Latitude must be between -90 and 90")
            )
        }
        if (longitude < -180 || longitude > 180) {
            return@withContext Result.failure(
                GeocodingError.ValidationError("Longitude must be between -180 and 180")
            )
        }

        val cacheKey = String.format(Locale.US, "%.4f_%.4f", latitude, longitude)
        reverseCache[cacheKey]?.let { cached ->
            Log.d(TAG, "Reverse cache hit for: $cacheKey")
            return@withContext Result.success(cached)
        }

        executeWithRetry {
            executeWithRateLimit {
                performReverseGeocode(latitude, longitude)
            }
        }.also { result ->
            result.onSuccess { locationName ->
                locationName?.let { reverseCache[cacheKey] = it }
            }
        }
    }

    suspend fun searchBestMatch(query: String): Result<GeocodingResult?> {
        return searchLocation(query, limit = 1).map { it.firstOrNull() }
    }

    fun formatDisplayName(displayName: String): String {
        val parts = displayName.split(",").map { it.trim() }.filter { it.isNotBlank() }
        return when {
            parts.size >= 3 -> "${parts[0]}, ${parts[1]}, ${parts.last()}"
            parts.size == 2 -> "${parts[0]}, ${parts[1]}"
            else -> parts.firstOrNull() ?: displayName
        }
    }

    fun clearCache() {
        synchronized(cacheLock) {
            searchCache.clear()
        }
        reverseCache.clear()
        Log.d(TAG, "Cache cleared")
    }

    /**
     * Google Places Autocomplete first (mirrors the web geocoder). Returns null when
     * the SDK is unavailable or yields nothing, so callers fall back to Nominatim.
     */
    private suspend fun tryGoogleSearch(query: String, limit: Int): List<GeocodingResult>? =
        withContext(Dispatchers.IO) {
            val ctx = context ?: return@withContext null
            try {
                if (!PlacesApi.ensureInitialized(ctx)) return@withContext null
                val client = Places.createClient(ctx)
                val token = AutocompleteSessionToken.newInstance()
                val request = FindAutocompletePredictionsRequest.builder()
                    .setQuery(query)
                    .setSessionToken(token)
                    .build()
                val predictions = awaitTask(client.findAutocompletePredictions(request))
                    .autocompletePredictions
                    .take(limit)
                if (predictions.isEmpty()) return@withContext null

                predictions.mapIndexed { index, prediction ->
                    async {
                        try {
                            val detailsRequest = FetchPlaceRequest.builder(
                                prediction.placeId,
                                listOf(Place.Field.LOCATION)
                            ).setSessionToken(token).build()
                            val latLng = awaitTask(client.fetchPlace(detailsRequest)).place.location
                                ?: return@async null
                            val full = prediction.getFullText(null).toString()
                            val parts = full.split(",").map { it.trim() }.filter { it.isNotBlank() }
                            GeocodingResult(
                                displayName = full,
                                latitude = latLng.latitude,
                                longitude = latLng.longitude,
                                type = "google_place",
                                importance = 1.0 - index * 0.01,
                                city = parts.firstOrNull(),
                                state = parts.getOrNull(parts.size - 2)?.takeIf { parts.size > 2 },
                                country = parts.lastOrNull(),
                                placeId = prediction.placeId
                            )
                        } catch (e: Exception) {
                            Log.w(TAG, "Place details failed for ${prediction.placeId}", e)
                            null
                        }
                    }
                }.awaitAll().filterNotNull().takeIf { it.isNotEmpty() }
            } catch (e: Exception) {
                Log.w(TAG, "Google autocomplete failed, falling back to Nominatim", e)
                null
            }
        }

    private suspend fun <T> awaitTask(task: Task<T>): T =
        suspendCancellableCoroutine { cont ->
            task.addOnSuccessListener { result -> cont.resume(result, null) }
            task.addOnFailureListener { e -> cont.resumeWithException(e) }
            task.addOnCanceledListener { cont.cancel() }
        }

    /**
     * Resolve an IANA timezone for coordinates, same provider order as the web app:
     * timeapi.io first, then BigDataCloud, then the device zone, then UTC.
     */
    suspend fun resolveTimezone(latitude: Double, longitude: Double): String =
        withContext(Dispatchers.IO) {
            if (!latitude.isFinite() || !longitude.isFinite()) {
                return@withContext deviceTimezone()
            }
            val cacheKey = String.format(Locale.US, "%.4f_%.4f", latitude, longitude)
            timezoneCache[cacheKey]?.let { return@withContext it }

            val lookups = listOf(
                "https://timeapi.io/api/TimeZone/coordinate?latitude=$latitude&longitude=$longitude" to
                    { json: JSONObject -> json.optString("timeZone").ifBlank { null } },
                "https://api.bigdatacloud.net/data/timezone-by-location?latitude=$latitude&longitude=$longitude&localityLanguage=en" to
                    { json: JSONObject -> json.optString("ianaTimeId").ifBlank { null } }
            )
            for ((url, extract) in lookups) {
                try {
                    val body = fetchJson(url, TIMEZONE_TIMEOUT_MS) ?: continue
                    val zone = extract(JSONObject(body))
                    if (isValidTimezone(zone)) {
                        val normalized = java.time.ZoneId.of(zone).id
                        timezoneCache[cacheKey] = normalized
                        return@withContext normalized
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Timezone lookup failed: $url", e)
                }
            }

            val fallback = deviceTimezone()
            timezoneCache[cacheKey] = fallback
            fallback
        }

    private fun fetchJson(url: String, timeoutMs: Int): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept", "application/json")
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            Log.w(TAG, "Fetch failed: $url", e)
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun isValidTimezone(zone: String?): Boolean {
        if (zone.isNullOrBlank()) return false
        return try {
            java.time.ZoneId.of(zone)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun deviceTimezone(): String {
        return try {
            val id = TimeZone.getDefault().id
            if (isValidTimezone(id)) java.time.ZoneId.of(id).id else "UTC"
        } catch (e: Exception) {
            "UTC"
        }
    }

    internal suspend fun <T> executeWithRateLimit(block: suspend () -> Result<T>): Result<T> {
        val waitMs = rateLimitMutex.withLock {
            val now = clockMs()
            val scheduledTime = nextAllowedRequestTimeMs?.let { maxOf(now, it) } ?: now
            nextAllowedRequestTimeMs = scheduledTime + rateLimitDelayMs
            scheduledTime - now
        }
        if (waitMs > 0L) {
            delayFn(waitMs)
        }
        return block()
    }

    private suspend fun <T> executeWithRetry(
        maxRetries: Int = MAX_RETRIES,
        block: suspend () -> Result<T>
    ): Result<T> {
        var lastException: Throwable? = null
        repeat(maxRetries + 1) { attempt ->
            val result = block()
            if (result.isSuccess) {
                return result
            }
            lastException = result.exceptionOrNull()
            if (lastException is GeocodingError.ValidationError ||
                lastException is GeocodingError.ApiError) {
                return result
            }
            if (attempt < maxRetries) {
                delay((attempt + 1) * 500L)
                Log.d(TAG, "Retry attempt ${attempt + 1} after failure")
            }
        }
        return Result.failure(lastException ?: GeocodingError.NetworkError("Unknown error"))
    }

    private fun performSearch(query: String, limit: Int): Result<List<GeocodingResult>> {
        var connection: HttpURLConnection? = null
        return try {
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val url = URL(
                "$BASE_URL/search?format=json&q=$encodedQuery&limit=$limit&addressdetails=1"
            )

            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Accept-Language", "en")
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                useCaches = true
            }

            val responseCode = connection.responseCode
            if (responseCode == 429) {
                return Result.failure(GeocodingError.RateLimitExceeded)
            }
            if (responseCode != HttpURLConnection.HTTP_OK) {
                Log.e(TAG, "Search failed: $responseCode")
                return Result.failure(
                    GeocodingError.ApiError(responseCode, "Search request failed: $responseCode")
                )
            }

            val response = connection.inputStream.bufferedReader().use { it.readText() }
            val results = parseSearchResults(response)
            Result.success(results)
        } catch (e: java.net.SocketTimeoutException) {
            Log.e(TAG, "Search timeout", e)
            Result.failure(GeocodingError.NetworkError("Connection timeout. Please check your internet.", e))
        } catch (e: java.net.UnknownHostException) {
            Log.e(TAG, "No internet", e)
            Result.failure(GeocodingError.NetworkError("No internet connection.", e))
        } catch (e: Exception) {
            Log.e(TAG, "Search failed", e)
            Result.failure(GeocodingError.NetworkError("Search failed: ${e.message}", e))
        } finally {
            connection?.disconnect()
        }
    }

    private fun performReverseGeocode(latitude: Double, longitude: Double): Result<String?> {
        var connection: HttpURLConnection? = null
        return try {
            val latStr = String.format(Locale.US, "%.6f", latitude)
            val lonStr = String.format(Locale.US, "%.6f", longitude)
            val url = URL("$BASE_URL/reverse?format=json&lat=$latStr&lon=$lonStr&zoom=10&addressdetails=1")

            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Accept-Language", "en")
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
            }

            val responseCode = connection.responseCode
            if (responseCode == 429) {
                return Result.failure(GeocodingError.RateLimitExceeded)
            }
            if (responseCode != HttpURLConnection.HTTP_OK) {
                Log.e(TAG, "Reverse geocoding failed: $responseCode")
                return Result.failure(
                    GeocodingError.ApiError(responseCode, "Reverse geocoding failed: $responseCode")
                )
            }

            val response = connection.inputStream.bufferedReader().use { it.readText() }
            val locationName = parseReverseResult(response)
            Result.success(locationName)
        } catch (e: java.net.SocketTimeoutException) {
            Log.e(TAG, "Reverse geocode timeout", e)
            Result.failure(GeocodingError.NetworkError("Connection timeout.", e))
        } catch (e: java.net.UnknownHostException) {
            Log.e(TAG, "No internet", e)
            Result.failure(GeocodingError.NetworkError("No internet connection.", e))
        } catch (e: Exception) {
            Log.e(TAG, "Reverse geocoding failed", e)
            Result.failure(GeocodingError.NetworkError("Reverse geocoding failed: ${e.message}", e))
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseSearchResults(json: String): List<GeocodingResult> {
        return try {
            val jsonArray = JSONArray(json)
            val results = mutableListOf<GeocodingResult>()

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val address = obj.optJSONObject("address")

                results.add(
                    GeocodingResult(
                        displayName = obj.getString("display_name"),
                        latitude = obj.getString("lat").toDouble(),
                        longitude = obj.getString("lon").toDouble(),
                        type = obj.optString("type", "unknown"),
                        importance = obj.optDouble("importance", 0.0),
                        city = address?.let {
                            it.optString("city").takeIf { s -> s.isNotBlank() }
                                ?: it.optString("town").takeIf { s -> s.isNotBlank() }
                                ?: it.optString("village").takeIf { s -> s.isNotBlank() }
                                ?: it.optString("municipality").takeIf { s -> s.isNotBlank() }
                        },
                        state = address?.optString("state")?.takeIf { it.isNotBlank() },
                        country = address?.optString("country")?.takeIf { it.isNotBlank() }
                    )
                )
            }

            results.sortedByDescending { it.importance }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse search results", e)
            throw GeocodingError.ParseError("Failed to parse results", e)
        }
    }

    private fun parseReverseResult(json: String): String? {
        return try {
            val obj = JSONObject(json)
            if (obj.has("error")) {
                Log.w(TAG, "Reverse geocode error: ${obj.optString("error")}")
                return null
            }
            obj.optString("display_name").takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse reverse result", e)
            null
        }
    }

    companion object {
        private const val TAG = "GeocodingService"
        private const val BASE_URL = "https://nominatim.openstreetmap.org"
        private const val CONNECT_TIMEOUT_MS = 15000
        private const val READ_TIMEOUT_MS = 15000
        private const val TIMEZONE_TIMEOUT_MS = 5000
        internal const val RATE_LIMIT_DELAY_MS = 1100L
        private const val MAX_RETRIES = 2
        private const val CACHE_MAX_SIZE = 100
    }
}