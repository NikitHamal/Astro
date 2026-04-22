package com.astro.vajra.data.preferences

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

class PredictionLedgerManager private constructor(
    context: Context
) {

    data class LedgerEntry(
        val id: String,
        val chartId: String,
        val date: LocalDate,
        val horizon: String,
        val headline: String,
        val status: String,
        val motifs: List<String>,
        val evidenceCount: Int
    )

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun recordForecast(
        chartId: String,
        date: LocalDate,
        horizon: String,
        headline: String,
        motifs: List<String>,
        evidenceCount: Int
    ) {
        val existing = readAllEntries().toMutableList()
        val duplicate = existing.any {
            it.chartId == chartId && it.date == date && it.horizon == horizon && it.headline == headline
        }
        if (duplicate) return

        existing.add(
            0,
            LedgerEntry(
                id = UUID.randomUUID().toString(),
                chartId = chartId,
                date = date,
                horizon = horizon,
                headline = headline,
                status = STATUS_PENDING,
                motifs = motifs.take(5),
                evidenceCount = evidenceCount
            )
        )
        persist(existing.take(MAX_ENTRIES))
    }

    fun markOutcome(chartId: String, entryId: String, status: String) {
        val updated = readAllEntries().map { entry ->
            if (entry.chartId == chartId && entry.id == entryId) entry.copy(status = status) else entry
        }
        persist(updated)
    }

    fun getEntries(chartId: String, limit: Int = 24): List<LedgerEntry> {
        return readAllEntries()
            .asSequence()
            .filter { it.chartId == chartId }
            .take(limit)
            .toList()
    }

    private fun readAllEntries(): List<LedgerEntry> {
        val array = JSONArray(prefs.getString(KEY_LEDGER, "[]") ?: "[]")
        val results = mutableListOf<LedgerEntry>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val parsedDate = runCatching { LocalDate.parse(obj.optString("date")) }.getOrNull() ?: continue
            results += LedgerEntry(
                id = obj.optString("id"),
                chartId = obj.optString("chartId"),
                date = parsedDate,
                horizon = obj.optString("horizon"),
                headline = obj.optString("headline"),
                status = obj.optString("status", STATUS_PENDING),
                motifs = List(obj.optJSONArray("motifs")?.length() ?: 0) { idx ->
                    obj.optJSONArray("motifs")?.optString(idx).orEmpty()
                }.filter { it.isNotBlank() },
                evidenceCount = obj.optInt("evidenceCount", 0)
            )
        }
        return results
    }

    private fun persist(entries: List<LedgerEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("chartId", entry.chartId)
                    .put("date", entry.date.toString())
                    .put("horizon", entry.horizon)
                    .put("headline", entry.headline)
                    .put("status", entry.status)
                    .put("motifs", JSONArray(entry.motifs))
                    .put("evidenceCount", entry.evidenceCount)
            )
        }
        prefs.edit().putString(KEY_LEDGER, array.toString()).apply()
    }

    companion object {
        const val STATUS_PENDING = "pending"
        const val STATUS_FULFILLED = "fulfilled"
        const val STATUS_MIXED = "mixed"
        const val STATUS_DELAYED = "delayed"
        const val STATUS_INVALIDATED = "invalidated"

        private const val PREFS_NAME = "astrovajra_prediction_ledger"
        private const val KEY_LEDGER = "prediction_ledger_entries"
        private const val MAX_ENTRIES = 120

        @Volatile
        private var instance: PredictionLedgerManager? = null

        fun getInstance(context: Context): PredictionLedgerManager =
            instance ?: synchronized(this) {
                instance ?: PredictionLedgerManager(context.applicationContext).also { instance = it }
            }
    }
}
