package com.jyotish.sakha.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.cache.ChartCalculationCache
import com.jyotish.sakha.ephemeris.DashaCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class DashaUiState {
    data object Loading : DashaUiState()
    data class Success(val timeline: DashaCalculator.DashaTimeline) : DashaUiState()
    data class Error(val message: String) : DashaUiState()
    data object Idle : DashaUiState()
}

@HiltViewModel
class DashaViewModel @Inject constructor(
    private val calculationCache: ChartCalculationCache
) : ViewModel() {

    private val _uiState = MutableStateFlow<DashaUiState>(DashaUiState.Idle)
    val uiState: StateFlow<DashaUiState> = _uiState.asStateFlow()

    private val _scrollToTodayEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val scrollToTodayEvent: SharedFlow<Unit> = _scrollToTodayEvent.asSharedFlow()

    private var calculationJob: Job? = null
    private var inFlightKey: String? = null

    fun loadDashaTimeline(chart: VedicChart?) {
        if (chart == null) {
            calculationJob?.cancel()
            inFlightKey = null
            _uiState.value = DashaUiState.Idle
            return
        }

        val chartKey = calculationCache.dashaKey(chart)

        calculationCache.getCachedDashaTimeline(chart)?.let { cached ->
            calculationJob?.cancel()
            inFlightKey = null
            _uiState.value = DashaUiState.Success(cached)
            return
        }

        if (inFlightKey == chartKey && calculationJob?.isActive == true) {
            return
        }

        calculationJob?.cancel()
        inFlightKey = chartKey
        _uiState.value = DashaUiState.Loading

        calculationJob = viewModelScope.launch {
            try {
                val timeline = calculationCache.getDashaTimeline(chart)
                _uiState.value = DashaUiState.Success(timeline)

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val errorMessage = when {
                    e.message?.contains("Moon", ignoreCase = true) == true ->
                        "Unable to determine Moon's Nakshatra position. Please verify birth data."
                    e.message?.contains("birth", ignoreCase = true) == true ->
                        "Invalid birth data provided. Please check date, time, and location."
                    else ->
                        e.message ?: "Failed to calculate Dasha timeline. Please try again."
                }
                _uiState.value = DashaUiState.Error(errorMessage)
            } finally {
                if (inFlightKey == chartKey) {
                    inFlightKey = null
                }
            }
        }
    }

    fun requestScrollToToday() {
        _scrollToTodayEvent.tryEmit(Unit)
    }

    fun clearCache() {
        calculationCache.clearDashaCache()
    }

    override fun onCleared() {
        super.onCleared()
        calculationJob?.cancel()
    }
}
