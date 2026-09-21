package com.astro.vajra

import android.app.Application
import android.util.Log
import com.astro.vajra.data.api.PlacesApi
import com.astro.vajra.data.localization.LocalizationManager
import com.astro.vajra.ephemeris.SwissEphemerisEngine
import com.astro.vajra.util.GlobalExceptionHandler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class AstroVajraApplication : Application() {

    @Inject
    lateinit var ephemerisEngine: SwissEphemerisEngine

    @Inject
    lateinit var localizationManager: LocalizationManager

    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.DEBUG) {
            GlobalExceptionHandler.initialize(this)
        }

        try {
            localizationManager.migrateOldPreferences()
            PlacesApi.ensureInitialized(this)
            Log.i("AstroVajraApplication", "SwissEphemerisEngine initialized: $ephemerisEngine")
        } catch (e: Exception) {
            Log.e("AstroVajraApplication", "Error during app initialization", e)
            throw e
        }
    }
}
