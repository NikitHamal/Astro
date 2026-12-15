package com.jyotish.sakha

import android.app.Application
import android.util.Log
import com.jyotish.sakha.data.api.PlacesApi
import com.jyotish.sakha.data.localization.LocalizationManager
import com.jyotish.sakha.ephemeris.SwissEphemerisEngine
import com.jyotish.sakha.util.GlobalExceptionHandler
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class JyotishSakhaApplication : Application() {

    @Inject
    lateinit var ephemerisEngine: Lazy<SwissEphemerisEngine>

    @Inject
    lateinit var localizationManager: LocalizationManager

    private val appInitScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.DEBUG) {
            GlobalExceptionHandler.initialize(this)
        }

        try {
            localizationManager.migrateOldPreferences()
            // Warm SwissEphemerisEngine (asset verification/copy + file open) and Places SDK off the main thread
            // so frame 1 renders immediately on low-RAM / Android Go devices.
            appInitScope.launch {
                runCatching { PlacesApi.ensureInitialized(this@JyotishSakhaApplication) }
                runCatching {
                    val engine = ephemerisEngine.get()
                    Log.i("JyotishSakhaApplication", "SwissEphemerisEngine warmed: $engine")
                }.onFailure { e ->
                    Log.e("JyotishSakhaApplication", "Error warming SwissEphemerisEngine", e)
                }
            }
        } catch (e: Exception) {
            Log.e("JyotishSakhaApplication", "Error during app initialization", e)
            throw e
        }
    }
}
