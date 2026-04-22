package com.astro.vajra.data.preferences

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

/**
 * Stores lightweight calibration memory for forecast wording.
 * The goal is not to overfit to user mood; it only tracks whether a statement style
 * tends to be too broad, too sharp, or fairly calibrated for this device/user.
 */
class PredictionCalibrationManager private constructor(
    context: Context
) {

    data class StyleCalibration(
        val styleKey: String,
        val confirmations: Int,
        val misses: Int,
        val mixed: Int,
        val confidence: Double,
        val hedgeMultiplier: Double
    )

    enum class Feedback {
        FULFILLED,
        MIXED,
        INVALIDATED
    }

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun recordFeedback(styleKey: String, feedback: Feedback) {
        val current = getMutableStats(styleKey)
        when (feedback) {
            Feedback.FULFILLED -> current[KEY_CONFIRMATIONS] = (current[KEY_CONFIRMATIONS] ?: 0) + 1
            Feedback.MIXED -> current[KEY_MIXED] = (current[KEY_MIXED] ?: 0) + 1
            Feedback.INVALIDATED -> current[KEY_MISSES] = (current[KEY_MISSES] ?: 0) + 1
        }
        persist(styleKey, current)
    }

    fun getCalibration(styleKey: String): StyleCalibration {
        val stats = getMutableStats(styleKey)
        val confirmations = stats[KEY_CONFIRMATIONS] ?: 0
        val misses = stats[KEY_MISSES] ?: 0
        val mixed = stats[KEY_MIXED] ?: 0
        val total = confirmations + misses + mixed
        val confidence = if (total == 0) {
            0.52
        } else {
            ((confirmations * 1.0) + (mixed * 0.45)) / total.toDouble()
        }.coerceIn(0.2, 0.92)

        val hedgeMultiplier = when {
            total < 4 -> 1.0
            confidence >= 0.72 -> 0.82
            confidence >= 0.58 -> 0.95
            confidence >= 0.45 -> 1.08
            else -> 1.2
        }

        return StyleCalibration(
            styleKey = styleKey,
            confirmations = confirmations,
            misses = misses,
            mixed = mixed,
            confidence = confidence,
            hedgeMultiplier = hedgeMultiplier
        )
    }

    fun calibrateAssertion(styleKey: String, sentence: String): String {
        val calibration = getCalibration(styleKey)
        return when {
            calibration.hedgeMultiplier >= 1.15 -> soften(sentence)
            calibration.hedgeMultiplier <= 0.86 -> strengthen(sentence)
            else -> sentence
        }
    }

    private fun soften(text: String): String {
        return text
            .replace(" will ", " may ")
            .replace(" is ", " can be ")
            .replace(" are ", " can be ")
            .replace("This shows ", "This often shows ")
            .replace("This brings ", "This can bring ")
    }

    private fun strengthen(text: String): String {
        return text
            .replace(" may ", " is likely to ")
            .replace(" can be ", " is ")
            .replace("This often shows ", "This shows ")
            .replace("This can bring ", "This brings ")
    }

    private fun getMutableStats(styleKey: String): MutableMap<String, Int> {
        val all = JSONObject(prefs.getString(KEY_STATS, "{}") ?: "{}")
        val current = all.optJSONObject(styleKey) ?: JSONObject()
        return mutableMapOf(
            KEY_CONFIRMATIONS to current.optInt(KEY_CONFIRMATIONS, 0),
            KEY_MISSES to current.optInt(KEY_MISSES, 0),
            KEY_MIXED to current.optInt(KEY_MIXED, 0)
        )
    }

    private fun persist(styleKey: String, values: Map<String, Int>) {
        val root = JSONObject(prefs.getString(KEY_STATS, "{}") ?: "{}")
        val node = JSONObject()
            .put(KEY_CONFIRMATIONS, values[KEY_CONFIRMATIONS] ?: 0)
            .put(KEY_MISSES, values[KEY_MISSES] ?: 0)
            .put(KEY_MIXED, values[KEY_MIXED] ?: 0)
        root.put(styleKey, node)
        prefs.edit().putString(KEY_STATS, root.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "astrovajra_prediction_calibration"
        private const val KEY_STATS = "prediction_style_stats"
        private const val KEY_CONFIRMATIONS = "confirmations"
        private const val KEY_MISSES = "misses"
        private const val KEY_MIXED = "mixed"

        @Volatile
        private var instance: PredictionCalibrationManager? = null

        fun getInstance(context: Context): PredictionCalibrationManager =
            instance ?: synchronized(this) {
                instance ?: PredictionCalibrationManager(context.applicationContext).also { instance = it }
            }
    }
}
