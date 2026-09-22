package com.jyotish.sakha.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.NarayanaDashaCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject

sealed class NarayanaDashaUiState {
    data object Loading : NarayanaDashaUiState()
    data class Success(val result: NarayanaDashaCalculator.NarayanaDashaResult) : NarayanaDashaUiState()
    data class Error(val message: String) : NarayanaDashaUiState()
    data object Idle : NarayanaDashaUiState()
}

@HiltViewModel
class NarayanaDashaViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow<NarayanaDashaUiState>(NarayanaDashaUiState.Idle)
    val uiState: StateFlow<NarayanaDashaUiState> = _uiState.asStateFlow()

    private var calculationJob: Job? = null
    private val cache = AtomicReference<CachedNarayanaResult?>(null)

    private data class CachedNarayanaResult(
        val chartKey: String,
        val result: NarayanaDashaCalculator.NarayanaDashaResult
    )

    fun loadNarayanaDasha(chart: VedicChart?) {
        if (chart == null) {
            _uiState.value = NarayanaDashaUiState.Idle
            return
        }

        val chartKey = generateChartKey(chart)

        // Check cache first
        cache.get()?.let { cached ->
            if (cached.chartKey == chartKey) {
                _uiState.value = NarayanaDashaUiState.Success(cached.result)
                return
            }
        }

        val currentState = _uiState.value
        if (currentState is NarayanaDashaUiState.Loading) {
            return
        }

        calculationJob?.cancel()
        _uiState.value = NarayanaDashaUiState.Loading

        calculationJob = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.Default) {
                    NarayanaDashaCalculator.calculateNarayanaDasha(chart)
                }
                cache.set(CachedNarayanaResult(chartKey, result))
                _uiState.value = NarayanaDashaUiState.Success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = NarayanaDashaUiState.Error(e.message ?: "Failed to calculate Narayana Dasha.")
            }
        }
    }

    private fun generateChartKey(chart: VedicChart): String {
        val birthData = chart.birthData
        return buildString {
            append(birthData.dateTime.toEpochSecond(java.time.ZoneOffset.UTC))
            append('|')
            append((birthData.latitude * 1_000_000).toLong())
            append('|')
            append((birthData.longitude * 1_000_000).toLong())
            append('|')
            append(chart.ayanamsaName)
            append("|narayana")
        }
    }

    override fun onCleared() {
        super.onCleared()
        calculationJob?.cancel()
    }
}
