package com.jyotish.sakha.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for chart operations
 */
@Dao
interface ChartDao {
    @Query(
        "SELECT id, name, dateTime, location, createdAt, latitude, longitude, timezone, gender " +
            "FROM charts ORDER BY createdAt DESC"
    )
    fun getAllCharts(): Flow<List<ChartSummaryTuple>>

    @Query("SELECT * FROM charts WHERE id = :id")
    suspend fun getChartById(id: Long): ChartEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChart(chart: ChartEntity): Long

    @Update
    suspend fun updateChart(chart: ChartEntity)

    @Query("DELETE FROM charts WHERE id = :id")
    suspend fun deleteChartById(id: Long)

    @Query("SELECT COUNT(*) FROM charts")
    suspend fun getChartCount(): Int

    @Query(
        "SELECT id, name, dateTime, location, createdAt, latitude, longitude, timezone, gender " +
            "FROM charts WHERE name LIKE '%' || :query || '%' ESCAPE '\\' " +
            "OR location LIKE '%' || :query || '%' ESCAPE '\\' " +
            "ORDER BY createdAt DESC LIMIT :limit"
    )
    fun searchCharts(query: String, limit: Int = 50): Flow<List<ChartSummaryTuple>>
}
