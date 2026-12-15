package com.jyotish.sakha.data.repository

import com.jyotish.sakha.core.model.Gender
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.local.ChartDao
import com.jyotish.sakha.data.local.ChartEntity
import com.jyotish.sakha.data.local.ChartSummaryTuple
import com.jyotish.sakha.data.local.Converters
import com.jyotish.sakha.util.TimezoneSanitizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.system.measureNanoTime

class ChartRepositoryTest {

    private class FakeChartDao(
        private val allTuples: List<ChartSummaryTuple> = emptyList(),
        private val searchProvider: (String) -> List<ChartSummaryTuple> = { query ->
            allTuples.filter {
                it.name.contains(query, ignoreCase = true) ||
                    it.location.contains(query, ignoreCase = true)
            }
        }
    ) : ChartDao {
        var lastSearchQuery: String? = null

        override fun getAllCharts(): Flow<List<ChartSummaryTuple>> = flowOf(allTuples)

        override suspend fun getChartById(id: Long): ChartEntity? = null

        override suspend fun insertChart(chart: ChartEntity): Long = chart.id

        override suspend fun updateChart(chart: ChartEntity) = Unit

        override suspend fun deleteChartById(id: Long) = Unit

        override suspend fun getChartCount(): Int = allTuples.size

        override fun searchCharts(query: String): Flow<List<ChartSummaryTuple>> {
            lastSearchQuery = query
            return flowOf(searchProvider(query))
        }
    }

    @Test
    fun getAllCharts_mapsMetadataAndPreservesOrder() = runBlocking {
        val tuples = listOf(
            ChartSummaryTuple(
                id = 2L,
                name = "Aarav",
                dateTime = "1995-08-15T14:30:00",
                location = "Kathmandu, Nepal",
                createdAt = 2_000L,
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "Asia/Kathmandu",
                gender = "MALE"
            ),
            ChartSummaryTuple(
                id = 1L,
                name = "Sita",
                dateTime = "1992-03-04T06:15:30",
                location = "Pokhara, Nepal",
                createdAt = 1_000L,
                latitude = 28.2096,
                longitude = 83.9856,
                timezone = "Asia/Kolkata",
                gender = "FEMALE"
            )
        )
        val repository = ChartRepository(FakeChartDao(tuples))

        val charts = repository.getAllCharts().first()

        assertEquals(2, charts.size)
        assertEquals(
            SavedChart(
                id = 2L,
                name = "Aarav",
                dateTime = LocalDateTime.of(1995, 8, 15, 14, 30, 0),
                location = "Kathmandu, Nepal",
                createdAt = 2_000L,
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "Asia/Kathmandu",
                gender = Gender.MALE
            ),
            charts[0]
        )
        assertEquals(
            SavedChart(
                id = 1L,
                name = "Sita",
                dateTime = LocalDateTime.of(1992, 3, 4, 6, 15, 30),
                location = "Pokhara, Nepal",
                createdAt = 1_000L,
                latitude = 28.2096,
                longitude = 83.9856,
                timezone = "Asia/Kolkata",
                gender = Gender.FEMALE
            ),
            charts[1]
        )
    }

    @Test
    fun getAllCharts_normalizesTimezonesAndHandlesBlankFallback() = runBlocking {
        val tuples = listOf(
            sampleTuple(id = 1L, timezone = "Asia/Katmandu"),
            sampleTuple(id = 2L, timezone = "Asia/Calcutta"),
            sampleTuple(id = 3L, timezone = "UTC+5:45"),
            sampleTuple(id = 4L, timezone = "   "),
            sampleTuple(id = 5L, timezone = "  CustomZone  ")
        )
        val repository = ChartRepository(FakeChartDao(tuples))

        val charts = repository.getAllCharts().first()

        assertEquals("Asia/Kathmandu", charts[0].timezone)
        assertEquals("Asia/Kolkata", charts[1].timezone)
        assertEquals("+05:45", charts[2].timezone)
        assertEquals("UTC", charts[3].timezone)
        assertEquals("CustomZone", charts[4].timezone)
    }

    @Test
    fun getAllCharts_parsesGenderAndFallsBackToOther() = runBlocking {
        val tuples = listOf(
            sampleTuple(id = 1L, gender = "MALE"),
            sampleTuple(id = 2L, gender = "female"),
            sampleTuple(id = 3L, gender = "PREFER_NOT_TO_SAY"),
            sampleTuple(id = 4L, gender = ""),
            sampleTuple(id = 5L, gender = "UNKNOWN_VALUE")
        )
        val repository = ChartRepository(FakeChartDao(tuples))

        val charts = repository.getAllCharts().first()

        assertEquals(Gender.MALE, charts[0].gender)
        assertEquals(Gender.FEMALE, charts[1].gender)
        assertEquals(Gender.OTHER, charts[2].gender)
        assertEquals(Gender.OTHER, charts[3].gender)
        assertEquals(Gender.OTHER, charts[4].gender)
    }

    @Test
    fun searchCharts_delegatesQueryAndMapsMatchingTuples() = runBlocking {
        val tuples = listOf(
            sampleTuple(id = 1L, name = "Aarav", location = "Kathmandu", timezone = "Asia/Katmandu", gender = "male"),
            sampleTuple(id = 2L, name = "Maya", location = "Lalitpur", timezone = "", gender = "invalid")
        )
        val fakeDao = FakeChartDao(tuples)
        val repository = ChartRepository(fakeDao)

        val results = repository.searchCharts("kath").first()

        assertEquals("kath", fakeDao.lastSearchQuery)
        assertEquals(1, results.size)
        assertEquals(1L, results[0].id)
        assertEquals("Aarav", results[0].name)
        assertEquals("Asia/Kathmandu", results[0].timezone)
        assertEquals(Gender.MALE, results[0].gender)
    }

    @Test
    fun benchmark_projectedTupleMappingVsFullEntityDeserialization() = runBlocking {
        val converters = Converters()
        val rowCount = 200
        val iterations = 25

        val samplePlanets = Planet.entries.take(9).mapIndexed { idx, planet ->
            PlanetPosition(
                planet = planet,
                longitude = idx * 37.5 % 360.0,
                latitude = (idx - 4) * 0.4,
                distance = 1.0 + idx * 0.25,
                speed = 0.85 - idx * 0.05,
                sign = ZodiacSign.entries[idx % ZodiacSign.entries.size],
                degree = (idx * 3.0) % 30.0,
                minutes = 15.0,
                seconds = 42.0,
                isRetrograde = idx % 3 == 0,
                nakshatra = Nakshatra.entries[idx % Nakshatra.entries.size],
                nakshatraPada = (idx % 4) + 1,
                house = (idx % 12) + 1,
                isOnHouseCusp = idx % 2 == 0
            )
        }
        val sampleHouseCusps = List(12) { idx -> idx * 30.0 + 12.345 }

        val planetsJson = buildPlanetPositionsJson(samplePlanets)
        val cuspsJson = buildDoubleListJson(sampleHouseCusps)

        // Verify Converters actually deserializes the JSON blobs (not stubbed or returning null).
        val parsedPlanets = converters.fromPlanetPositionsJson(planetsJson)
        val parsedCusps = converters.fromDoubleListJson(cuspsJson)
        assertNotNull("Expected Converters.fromPlanetPositionsJson to parse JSON", parsedPlanets)
        assertEquals(9, parsedPlanets!!.size)
        assertNotNull("Expected Converters.fromDoubleListJson to parse JSON", parsedCusps)
        assertEquals(12, parsedCusps!!.size)

        val tuples = List(rowCount) { idx ->
            ChartSummaryTuple(
                id = idx.toLong() + 1L,
                name = "Chart $idx",
                dateTime = "1990-05-12T09:45:00",
                location = "Kathmandu, Nepal",
                createdAt = 1_700_000_000_000L + idx,
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "Asia/Kathmandu",
                gender = if (idx % 2 == 0) "MALE" else "FEMALE"
            )
        }
        val rawBlobs = List(rowCount) { planetsJson to cuspsJson }
        val repository = ChartRepository(FakeChartDao(tuples))

        fun mapLegacyFullEntities(): List<SavedChart> {
            return tuples.mapIndexed { idx, tuple ->
                val (pJson, cJson) = rawBlobs[idx]
                val entity = ChartEntity(
                    id = tuple.id,
                    name = tuple.name,
                    dateTime = tuple.dateTime,
                    latitude = tuple.latitude,
                    longitude = tuple.longitude,
                    timezone = tuple.timezone,
                    location = tuple.location,
                    julianDay = 2448023.9,
                    ayanamsa = 23.72,
                    ayanamsaName = "Lahiri",
                    ascendant = 112.4,
                    midheaven = 22.1,
                    planetPositions = converters.fromPlanetPositionsJson(pJson).orEmpty(),
                    houseCusps = converters.fromDoubleListJson(cJson).orEmpty(),
                    houseSystem = "WHOLE_SIGN",
                    gender = tuple.gender,
                    createdAt = tuple.createdAt
                )
                SavedChart(
                    id = entity.id,
                    name = entity.name,
                    dateTime = LocalDateTime.parse(entity.dateTime, DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                    location = entity.location,
                    createdAt = entity.createdAt,
                    latitude = entity.latitude,
                    longitude = entity.longitude,
                    timezone = TimezoneSanitizer.resolveZoneIdOrNull(entity.timezone)?.id
                        ?: entity.timezone.trim().takeUnless { it.isBlank() }
                        ?: "UTC",
                    gender = Gender.fromString(entity.gender)
                )
            }
        }

        // Verify identical output between legacy full-entity mapping and projected tuple mapping.
        val legacyResult = mapLegacyFullEntities()
        val projectedResult = repository.getAllCharts().first()
        assertEquals(legacyResult, projectedResult)

        // Warmup
        repeat(5) {
            mapLegacyFullEntities()
            repository.getAllCharts().first()
        }

        val legacyNanos = measureNanoTime {
            repeat(iterations) {
                mapLegacyFullEntities()
            }
        }

        val projectedNanos = measureNanoTime {
            repeat(iterations) {
                repository.getAllCharts().first()
            }
        }

        val legacyMs = legacyNanos / 1_000_000.0
        val projectedMs = projectedNanos / 1_000_000.0
        val speedup = legacyNanos.toDouble() / projectedNanos.coerceAtLeast(1L)

        println(
            "Chart list mapping benchmark ($rowCount rows x $iterations iters): " +
                "legacy=${"%.2f".format(legacyMs)} ms, projected=${"%.2f".format(projectedMs)} ms, " +
                "speedup=${"%.2f".format(speedup)}x"
        )
        assertTrue(
            "Expected projected tuple mapping (${"%.2f".format(projectedMs)} ms) to be faster than " +
                "full ChartEntity JSON deserialization (${"%.2f".format(legacyMs)} ms)",
            projectedNanos < legacyNanos
        )
    }

    private fun sampleTuple(
        id: Long = 1L,
        name: String = "Test Chart",
        dateTime: String = "2000-01-01T12:00:00",
        location: String = "Kathmandu",
        createdAt: Long = 1_000L,
        latitude: Double = 27.7172,
        longitude: Double = 85.3240,
        timezone: String = "UTC",
        gender: String = "OTHER"
    ): ChartSummaryTuple = ChartSummaryTuple(
        id = id,
        name = name,
        dateTime = dateTime,
        location = location,
        createdAt = createdAt,
        latitude = latitude,
        longitude = longitude,
        timezone = timezone,
        gender = gender
    )

    private fun buildPlanetPositionsJson(list: List<PlanetPosition>): String {
        return list.joinToString(prefix = "[", postfix = "]") { p ->
            """{"planet":"${p.planet.name}","longitude":${p.longitude},"latitude":${p.latitude},""" +
                """"distance":${p.distance},"speed":${p.speed},"sign":"${p.sign.name}",""" +
                """"degree":${p.degree},"minutes":${p.minutes},"seconds":${p.seconds},""" +
                """"isRetrograde":${p.isRetrograde},"nakshatra":"${p.nakshatra.name}",""" +
                """"nakshatraPada":${p.nakshatraPada},"house":${p.house},"isOnHouseCusp":${p.isOnHouseCusp}}"""
        }
    }

    private fun buildDoubleListJson(list: List<Double>): String {
        return list.joinToString(prefix = "[", postfix = "]")
    }
}
