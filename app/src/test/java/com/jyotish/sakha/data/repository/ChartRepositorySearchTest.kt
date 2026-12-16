package com.jyotish.sakha.data.repository

import androidx.room.Query
import com.jyotish.sakha.data.local.ChartDao
import com.jyotish.sakha.data.local.ChartEntity
import com.jyotish.sakha.data.local.ChartSummaryTuple
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartRepositorySearchTest {

    private class RecordingChartDao : ChartDao {
        var lastSearchQuery: String? = null
        var lastSearchLimit: Int? = null

        override fun getAllCharts(): Flow<List<ChartSummaryTuple>> = flowOf(emptyList())
        override suspend fun getChartById(id: Long): ChartEntity? = null
        override suspend fun insertChart(chart: ChartEntity): Long = 1L
        override suspend fun updateChart(chart: ChartEntity) = Unit
        override suspend fun deleteChartById(id: Long) = Unit
        override suspend fun getChartCount(): Int = 0
        override fun searchCharts(query: String, limit: Int): Flow<List<ChartSummaryTuple>> {
            lastSearchQuery = query
            lastSearchLimit = limit
            return flowOf(emptyList())
        }
    }

    @Test
    fun searchCharts_escapesPercentUnderscoreAndBackslashAndEnforcesLimit() = runBlocking {
        val dao = RecordingChartDao()
        val repo = ChartRepository(dao)

        repo.searchCharts("%_\\").first()

        assertEquals("\\%\\_\\\\", dao.lastSearchQuery)
        assertEquals(ChartRepository.DEFAULT_SEARCH_LIMIT, dao.lastSearchLimit)

        repo.searchCharts("100%_test\\path", limit = 200).first()
        assertEquals("100\\%\\_test\\\\path", dao.lastSearchQuery)
        assertEquals(50, dao.lastSearchLimit)
    }

    @Test
    fun chartDaoSearchQuery_enforcesEscapeOrderByAndLimit() {
        val method = ChartDao::class.java.methods.first {
            it.name == "searchCharts" && it.parameterCount == 2
        }
        assertEquals(String::class.java, method.parameterTypes[0])
        assertEquals(Int::class.javaPrimitiveType, method.parameterTypes[1])

        val daoSource = java.io.File("src/main/java/com/jyotish/sakha/data/local/ChartDao.kt").readText()
        assertTrue("Expected ESCAPE '\\' in ChartDao.kt", daoSource.contains("ESCAPE '\\\\'"))
        assertTrue("Expected ORDER BY createdAt DESC in ChartDao.kt", daoSource.contains("ORDER BY createdAt DESC"))
        assertTrue("Expected LIMIT :limit in ChartDao.kt", daoSource.contains("LIMIT :limit"))
    }
}
