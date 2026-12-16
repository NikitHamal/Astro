package com.jyotish.sakha.ephemeris.platform

import android.content.Context
import android.util.Log
import com.jyotish.sakha.core.model.Ayanamsa
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.data.preferences.AstrologySettingsManager
import com.jyotish.sakha.data.preferences.NodeCalculationMode
import java.io.File
import java.io.InputStream

/**
 * Android implementation of [EphemerisAssetSource] that copies `.se1` / `.eph` files
 * from `assets/ephe/` into `context.filesDir/ephe`.
 */
class AndroidEphemerisAssetSource(
    context: Context
) : EphemerisAssetSource {

    private val appContext: Context = context.applicationContext

    override fun getEphemerisDirectory(): File = File(appContext.filesDir, EPHEMERIS_SUBDIR)

    override fun listAssetFiles(): List<String> {
        return appContext.assets.list(EPHEMERIS_SUBDIR)?.toList().orEmpty()
    }

    override fun openAsset(filename: String): InputStream {
        return appContext.assets.open("$EPHEMERIS_SUBDIR/$filename")
    }

    companion object {
        private const val EPHEMERIS_SUBDIR = "ephe"
    }
}

/**
 * Android implementation of [EphemerisLogger] delegating to [android.util.Log].
 */
object AndroidEphemerisLogger : EphemerisLogger {
    override fun d(tag: String, message: String) {
        Log.d(tag, message)
    }

    override fun i(tag: String, message: String) {
        Log.i(tag, message)
    }

    override fun w(tag: String, message: String, throwable: Throwable?) {
        if (throwable != null) {
            Log.w(tag, message, throwable)
        } else {
            Log.w(tag, message)
        }
    }

    override fun e(tag: String, message: String, throwable: Throwable?) {
        if (throwable != null) {
            Log.e(tag, message, throwable)
        } else {
            Log.e(tag, message)
        }
    }
}

/**
 * Bridges [AstrologySettingsManager] to the pure-JVM [EphemerisSettingsProvider] contract.
 */
class AndroidEphemerisSettingsProvider(
    private val settingsManager: AstrologySettingsManager
) : EphemerisSettingsProvider {
    override val ayanamsa: Ayanamsa
        get() = settingsManager.ayanamsa.value

    override val houseSystem: HouseSystem
        get() = settingsManager.houseSystem.value

    override val nodeMode: EphemerisNodeMode
        get() = when (settingsManager.nodeMode.value) {
            NodeCalculationMode.TRUE -> EphemerisNodeMode.TRUE
            NodeCalculationMode.MEAN -> EphemerisNodeMode.MEAN
        }
}

fun Context.asEphemerisAssetSource(): EphemerisAssetSource = AndroidEphemerisAssetSource(this)
