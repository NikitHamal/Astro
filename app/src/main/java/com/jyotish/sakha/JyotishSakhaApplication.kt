package com.jyotish.sakha

import android.app.Application
import android.util.Log
import com.jyotish.sakha.data.ai.provider.ProviderRegistry
import com.jyotish.sakha.data.api.PlacesApi
import com.jyotish.sakha.data.localization.LocalizationManager
import com.jyotish.sakha.ephemeris.SwissEphemerisEngine
import com.jyotish.sakha.util.GlobalExceptionHandler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class JyotishSakhaApplication : Application() {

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
            ProviderRegistry.ensureQwenCloud(this)
            Log.i("JyotishSakhaApplication", "SwissEphemerisEngine initialized: $ephemerisEngine")
        } catch (e: Exception) {
            Log.e("JyotishSakhaApplication", "Error during app initialization", e)
            throw e
        }
    }
}
