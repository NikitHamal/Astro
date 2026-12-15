package com.jyotish.sakha.data.local

/**
 * Room projection containing only the 9 metadata columns used by SavedChart.
 * Omits JSON blob columns (planetPositionsJson, houseCuspsJson) and calculation fields
 * so list and search queries skip reading and deserializing JSON data.
 */
data class ChartSummaryTuple(
    val id: Long,
    val name: String,
    val dateTime: String,
    val location: String,
    val createdAt: Long,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val gender: String
)
