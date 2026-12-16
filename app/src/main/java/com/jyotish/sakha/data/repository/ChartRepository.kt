package com.jyotish.sakha.data.repository

import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.Gender
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.local.ChartDao
import com.jyotish.sakha.data.local.ChartEntity
import com.jyotish.sakha.data.local.ChartSummaryTuple
import com.jyotish.sakha.util.TimezoneSanitizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChartRepository @Inject constructor(private val chartDao: ChartDao) {

    fun getAllCharts(): Flow<List<SavedChart>> {
        return chartDao.getAllCharts().map { tuples ->
            tuples.map { it.toSavedChart() }
        }
    }

    suspend fun getChartById(id: Long): VedicChart? {
        return chartDao.getChartById(id)?.toVedicChart()
    }

    suspend fun saveChart(chart: VedicChart): Long {
        return chartDao.insertChart(chart.toEntity())
    }

    suspend fun deleteChart(id: Long) {
        chartDao.deleteChartById(id)
    }

    suspend fun updateChart(id: Long, chart: VedicChart) {
        val entity = chart.toEntity().copy(id = id)
        chartDao.updateChart(entity)
    }

    fun searchCharts(query: String, limit: Int = DEFAULT_SEARCH_LIMIT): Flow<List<SavedChart>> {
        val escapedQuery = escapeLikeQuery(query)
        val boundedLimit = limit.coerceIn(1, DEFAULT_SEARCH_LIMIT)
        return chartDao.searchCharts(escapedQuery, boundedLimit).map { tuples ->
            tuples.map { it.toSavedChart() }
        }
    }

    private fun VedicChart.toEntity(): ChartEntity {
        return ChartEntity(
            id = id,
            name = birthData.name,
            dateTime = birthData.dateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
            latitude = birthData.latitude,
            longitude = birthData.longitude,
            timezone = safeNormalizeTimezoneId(birthData.timezone),
            location = birthData.location,
            julianDay = julianDay,
            ayanamsa = ayanamsa,
            ayanamsaName = ayanamsaName,
            ascendant = ascendant,
            midheaven = midheaven,
            planetPositions = planetPositions,
            houseCusps = houseCusps,
            houseSystem = houseSystem.name,
            gender = birthData.gender.name
        )
    }

    private fun ChartEntity.toVedicChart(): VedicChart {
        return VedicChart(
            birthData = BirthData(
                name = name,
                dateTime = LocalDateTime.parse(dateTime, DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                latitude = latitude,
                longitude = longitude,
                timezone = safeNormalizeTimezoneId(timezone),
                location = location,
                gender = Gender.fromString(gender)
            ),
            julianDay = julianDay,
            ayanamsa = ayanamsa,
            ayanamsaName = ayanamsaName,
            ascendant = ascendant,
            midheaven = midheaven,
            planetPositions = planetPositions,
            houseCusps = houseCusps,
            houseSystem = runCatching { HouseSystem.valueOf(houseSystem) }.getOrElse { HouseSystem.DEFAULT },
            calculationTime = createdAt
        )
    }

    private fun ChartSummaryTuple.toSavedChart(): SavedChart {
        return SavedChart(
            id = id,
            name = name,
            dateTime = LocalDateTime.parse(dateTime, DateTimeFormatter.ISO_LOCAL_DATE_TIME),
            location = location,
            createdAt = createdAt,
            latitude = latitude,
            longitude = longitude,
            timezone = safeNormalizeTimezoneId(timezone),
            gender = Gender.fromString(gender)
        )
    }

    private fun safeNormalizeTimezoneId(rawTimezone: String?): String {
        return TimezoneSanitizer.resolveZoneIdOrNull(rawTimezone)?.id
            ?: rawTimezone?.trim().takeUnless { it.isNullOrBlank() }
            ?: "UTC"
    }

    companion object {
        const val DEFAULT_SEARCH_LIMIT = 50

        internal fun escapeLikeQuery(query: String): String {
            return query
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
        }
    }
}

data class SavedChart(
    val id: Long,
    val name: String,
    val dateTime: LocalDateTime,
    val location: String,
    val createdAt: Long,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timezone: String = "UTC",
    val gender: Gender = Gender.OTHER
)
