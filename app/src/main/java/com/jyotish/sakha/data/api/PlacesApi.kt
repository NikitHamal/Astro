package com.jyotish.sakha.data.api

import android.content.Context
import android.util.Log
import com.google.android.libraries.places.api.Places

/**
 * Google Places setup shared with the web app (same autocomplete-first,
 * Nominatim-fallback strategy as AstroWeb's geocoder).
 *
 * The key comes from secrets, never source: `MAPS_API_KEY` in local.properties
 * for local builds, or the `MAPS_API_KEY` env var / GitHub secret in CI.
 * Empty key disables Places and Nominatim is used instead.
 */
object PlacesApi {
    private const val TAG = "PlacesApi"

    /**
     * Initializes the Places SDK with the new Places API. Safe to call repeatedly;
     * returns false when no key is configured or init fails, so callers fall back.
     */
    fun ensureInitialized(context: Context, apiKey: String = com.jyotish.sakha.BuildConfig.MAPS_API_KEY): Boolean {
        if (apiKey.isBlank()) {
            Log.i(TAG, "No Maps API key configured, using Nominatim fallback")
            return false
        }
        return try {
            if (!Places.isInitialized()) {
                Places.initializeWithNewPlacesApiEnabled(context.applicationContext, apiKey)
            }
            true
        } catch (e: Exception) {
            Log.w(TAG, "Places SDK unavailable, using Nominatim fallback", e)
            false
        }
    }
}
