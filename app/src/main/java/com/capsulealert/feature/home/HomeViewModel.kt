package com.capsulealert.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capsulealert.data.repository.DoseLogRepository
import com.capsulealert.domain.model.TodayDose
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val doses: List<TodayDose> = emptyList(),
    val adherencePercent: Int = 0,
    val loading: Boolean = true,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val doseLogRepository: DoseLogRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        // Materialise today's expected doses, then observe them live.
        viewModelScope.launch { doseLogRepository.ensureTodayDoses() }

        doseLogRepository.observeToday()
            .onEach { doses ->
                _state.value = _state.value.copy(doses = doses, loading = false)
                refreshAdherence()
            }
            .launchIn(viewModelScope)
    }

    fun markTaken(logId: String) = viewModelScope.launch {
        doseLogRepository.markTaken(logId)
        refreshAdherence()
    }

    fun markSkipped(logId: String) = viewModelScope.launch {
        doseLogRepository.markSkipped(logId)
        refreshAdherence()
    }

    private fun refreshAdherence() = viewModelScope.launch {
        _state.value = _state.value.copy(adherencePercent = doseLogRepository.adherence().percent)
    }
}
