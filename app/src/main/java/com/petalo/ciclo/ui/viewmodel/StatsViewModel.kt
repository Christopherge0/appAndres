package com.petalo.ciclo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.petalo.ciclo.domain.BodyState
import com.petalo.ciclo.domain.CycleFacade
import com.petalo.core.model.AppData
import com.petalo.core.prediction.CycleInfo
import com.petalo.core.prediction.CycleStats
import com.petalo.core.report.Count
import com.petalo.core.report.CycleInsights
import com.petalo.core.report.TemperaturePoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class StatsState(
    val data: AppData,
    val stats: CycleStats,
    val cycles: List<CycleInfo>,
    val symptoms: List<Count>,
    val moods: List<Count>,
    val temperatures: List<TemperaturePoint>,
    val averageSleep: Float?,
)

class StatsViewModel(private val facade: CycleFacade) : ViewModel() {
    val state: StateFlow<StatsState?> = facade.data.filterNotNull().map { data ->
        val today = LocalDate.now()
        val from = today.minusMonths(6)
        StatsState(
            data = data,
            stats = facade.stats(data),
            cycles = facade.cycles(data).reversed(),
            symptoms = CycleInsights.topSymptoms(data, from, today),
            moods = CycleInsights.topMoods(data, from, today),
            temperatures = CycleInsights.temperatures(data, from, today),
            averageSleep = CycleInsights.averageSleep(data, from, today),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _body = MutableStateFlow<BodyState>(BodyState.Off)
    val body: StateFlow<BodyState> = _body.asStateFlow()

    fun bodyPermissions() = facade.bodyPermissions()
    fun healthContract() = facade.healthContract()

    fun refreshBody() = viewModelScope.launch { _body.value = facade.bodyState() }

    fun toggleExcluded(start: String) = viewModelScope.launch { facade.toggleExcluded(start) }

    fun report(data: AppData): String = facade.doctorReport(data)
}
