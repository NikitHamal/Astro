package com.jyotish.sakha.ephemeris.ml

import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.NadiAmshaCalculator
import com.jyotish.sakha.ui.viewmodel.NadiAmshaUiState
import com.jyotish.sakha.ui.viewmodel.NadiAmshaViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class NadiAmshaViewModelRectificationTest {

    private fun loadRuntime(): RectifierModelRuntime {
        val bytes = javaClass.classLoader!!
            .getResourceAsStream("models/rectifier/model.qmlp")!!
            .use { it.readBytes() }
        return RectifierModelRuntime.fromBytes(bytes)
    }

    private fun buildChart(
        id: Long = 42L,
        dateTime: LocalDateTime = LocalDateTime.of(1990, 5, 15, 10, 30),
        ascendant: Double = 15.0
    ): VedicChart {
        val lagnaSign = ZodiacSign.fromLongitude(ascendant)
        val longitudes = mapOf(
            Planet.SUN to 31.0,
            Planet.MOON to 275.0,
            Planet.MARS to 335.0,
            Planet.MERCURY to 12.0,
            Planet.JUPITER to 75.0,
            Planet.VENUS to 350.0,
            Planet.SATURN to 270.0,
            Planet.RAHU to 288.0,
            Planet.KETU to 108.0
        )
        val positions = longitudes.map { (planet, lon) ->
            val sign = ZodiacSign.fromLongitude(lon)
            val house = ((sign.ordinal - lagnaSign.ordinal + 12) % 12) + 1
            PlanetPosition(
                planet = planet,
                longitude = lon,
                latitude = 0.0,
                distance = 1.0,
                speed = 0.5,
                sign = sign,
                degree = lon % 30.0,
                minutes = 0.0,
                seconds = 0.0,
                isRetrograde = false,
                nakshatra = Nakshatra.ASHWINI,
                nakshatraPada = 1,
                house = house
            )
        }
        return VedicChart(
            id = id,
            birthData = BirthData(
                name = "Rectification Test",
                dateTime = dateTime,
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "Asia/Kathmandu",
                location = "Kathmandu"
            ),
            julianDay = 2448026.729,
            ayanamsa = 23.72,
            ayanamsaName = "Lahiri",
            ascendant = ascendant,
            midheaven = (ascendant + 270.0) % 360.0,
            planetPositions = positions,
            houseCusps = List(12) { ((lagnaSign.ordinal + it) % 12) * 30.0 },
            houseSystem = HouseSystem.WHOLE_SIGN
        )
    }

    @Test
    fun rectifierPromptsForLifeEventsWhenEmptyAndFlagsCuspSensitivityWhenNearBoundary() {
        val runtime = loadRuntime()
        val baseChart = buildChart(ascendant = 0.1) // right near Aries 0° Lagna cusp
        val rectifier = BirthTimeRectifier(
            chartCalculator = { bd ->
                val diffMin = java.time.Duration.between(baseChart.birthData.dateTime, bd.dateTime).toMinutes()
                buildChart(dateTime = bd.dateTime, ascendant = (0.1 + diffMin * 0.25 + 360.0) % 360.0)
            },
            dashaCalculator = {
                listOf(
                    RectifierFeatureEngine.DashaPeriodInput(
                        planet = "Venus",
                        startEpochMs = RectifierFeatureEngine.parseDateEpochMs("2010-01-01")!!,
                        endEpochMs = RectifierFeatureEngine.parseDateEpochMs("2030-01-01")!!,
                        subPeriods = listOf(
                            RectifierFeatureEngine.DashaPeriodInput(
                                planet = "Saturn",
                                startEpochMs = RectifierFeatureEngine.parseDateEpochMs("2015-01-01")!!,
                                endEpochMs = RectifierFeatureEngine.parseDateEpochMs("2025-01-01")!!
                            )
                        )
                    )
                )
            },
            transitCalculator = { _, _ ->
                RectifierFeatureEngine.TransitInput(
                    planets = mapOf(
                        "Jupiter" to RectifierFeatureEngine.PlanetPosInput(longitude = 185.0),
                        "Saturn" to RectifierFeatureEngine.PlanetPosInput(longitude = 185.0)
                    )
                )
            },
            modelRuntime = runtime
        )

        val emptyResult = rectifier.rectify(baseChart, emptyList())
        assertEquals(BirthTimeRectifier.RectificationStatus.NEEDS_EVENTS, emptyResult.status)
        assertNotNull(emptyResult.promptMessage)

        val result = rectifier.rectify(
            baseChart = baseChart,
            lifeEvents = listOf(
                RectifierFeatureEngine.LifeEventInput(type = "marriage", dateIso = "2018-06-15", significance = 5.0),
                RectifierFeatureEngine.LifeEventInput(type = "career_change", dateIso = "2021-03-10", significance = 4.0)
            ),
            candidateOffsetsMinutes = listOf(-8, 0, 8)
        )
        assertEquals(RectifierModelRuntime.SOURCE_ML, result.modelSource)
        assertNotNull(result.bestCandidate)
        assertTrue(result.candidates.size == 3)
        val zeroCandidate = result.candidates.first { it.timeAdjustmentMinutes == 0 }
        assertTrue(zeroCandidate.cuspSensitivity.nearLagnaCusp)
        assertTrue(zeroCandidate.explanation.contains("Lagna sign boundary"))
        assertEquals(1, zeroCandidate.eventBreakdowns.first().alignment.transitTriggers.jupiter)
    }

    @Test
    fun selectRectificationCandidateUpdatesChartSessionAndRecalculatesNadiAmsha() = runBlocking {
        val runtime = loadRuntime()
        val initialChart = buildChart(id = 77L, ascendant = 15.0)
        var persistedId: Long? = null
        var persistedChart: VedicChart? = null

        val calc: (BirthData) -> VedicChart = { bd ->
            val diffMin = java.time.Duration.between(initialChart.birthData.dateTime, bd.dateTime).toMinutes()
            buildChart(id = initialChart.id, dateTime = bd.dateTime, ascendant = (15.0 + diffMin * 0.25 + 360.0) % 360.0)
        }

        val viewModel = NadiAmshaViewModel(
            chartCalculator = calc,
            chartUpdater = { id, updated ->
                persistedId = id
                persistedChart = updated
            },
            modelRuntimeProvider = { runtime },
            rectifierFactory = { rt ->
                BirthTimeRectifier(
                    chartCalculator = calc,
                    dashaCalculator = {
                        listOf(
                            RectifierFeatureEngine.DashaPeriodInput(
                                planet = "Venus",
                                startEpochMs = RectifierFeatureEngine.parseDateEpochMs("2010-01-01")!!,
                                endEpochMs = RectifierFeatureEngine.parseDateEpochMs("2030-01-01")!!,
                                subPeriods = listOf(
                                    RectifierFeatureEngine.DashaPeriodInput(
                                        planet = "Saturn",
                                        startEpochMs = RectifierFeatureEngine.parseDateEpochMs("2015-01-01")!!,
                                        endEpochMs = RectifierFeatureEngine.parseDateEpochMs("2025-01-01")!!
                                    )
                                )
                            )
                        )
                    },
                    transitCalculator = { _, _ -> null },
                    modelRuntime = rt
                )
            },
            computeDispatcher = Dispatchers.Unconfined,
            ioDispatcher = Dispatchers.Unconfined,
            scopeOverride = this
        )

        val events = listOf(
            RectifierFeatureEngine.LifeEventInput(type = "marriage", dateIso = "2018-06-15", significance = 5.0)
        )
        viewModel.runLifeEventRectification(initialChart, events)
        // Wait briefly for viewModelScope coroutine on default dispatcher if needed
        repeat(20) {
            if (viewModel.uiState.value is NadiAmshaUiState.Success) return@repeat
            kotlinx.coroutines.delay(10)
        }
        val beforeState = viewModel.uiState.value
        assertTrue("Expected Success state, got $beforeState", beforeState is NadiAmshaUiState.Success)

        val adjustedTime = initialChart.birthData.dateTime.plusMinutes(12)
        val candidate = NadiAmshaCalculator.RectificationCandidate(
            timeAdjustmentMinutes = 12,
            adjustedTime = adjustedTime,
            nadiNumber = 91,
            description = "ML rectified +12 min",
            confidence = 84,
            modelSource = RectifierModelRuntime.SOURCE_ML,
            eventBreakdowns = listOf("Venus Mahadasha activates houses 7")
        )

        viewModel.selectRectificationCandidate(candidate)
        repeat(20) {
            if (viewModel.appliedChart.value != null) return@repeat
            kotlinx.coroutines.delay(10)
        }

        assertEquals(77L, persistedId)
        assertNotNull(persistedChart)
        assertEquals(adjustedTime, persistedChart!!.birthData.dateTime)
        assertEquals(adjustedTime, viewModel.appliedChart.value?.birthData?.dateTime)
        assertEquals(candidate, viewModel.selectedCandidate.value)

        val afterState = viewModel.uiState.value as NadiAmshaUiState.Success
        assertEquals(adjustedTime, afterState.result.chart.birthData.dateTime)
        assertEquals(candidate, afterState.selectedCandidate)
    }
}
