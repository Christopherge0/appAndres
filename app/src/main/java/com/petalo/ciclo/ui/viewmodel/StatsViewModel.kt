package com.petalo.ciclo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.petalo.ciclo.domain.BodyState
import com.petalo.ciclo.domain.CycleFacade
import com.petalo.core.health.AutoimmuneInsights
import com.petalo.core.health.BloodPressure
import com.petalo.core.health.BpPoint
import com.petalo.core.health.BpSummary
import com.petalo.core.health.HeadacheInsights
import com.petalo.core.health.SymptomRow
import com.petalo.core.health.HeadacheSummary
import com.petalo.core.health.HealthSignal
import com.petalo.core.health.HealthSignals
import com.petalo.core.health.Pregnancy
import com.petalo.core.health.PregnancyInfo
import com.petalo.core.model.AppData
import com.petalo.core.model.HealthModules
import com.petalo.core.prediction.CycleInfo
import com.petalo.core.prediction.CycleStats
import com.petalo.core.report.Count
import com.petalo.core.report.CycleInsights
import com.petalo.core.report.DayPoint
import com.petalo.core.report.RecentDays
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
    val signals: List<HealthSignal> = emptyList(),
    val headache: HeadacheSummary? = null,
    val pregnancy: PregnancyInfo? = null,
    val days: List<DayPoint> = emptyList(),
    val daysLogged: Int = 0,
    /** Dia del ciclo en curso cuando todavia no hay ciclos completos. */
    val currentCycleDay: Int? = null,
    /** Síntomas autoinmunes de los últimos 14 días. */
    val autoimmuneGrid: List<SymptomRow> = emptyList(),
    val autoimmuneDates: List<LocalDate> = emptyList(),
    val autoimmuneCounts: List<Count> = emptyList(),
    /** Últimas lecturas de presión (hasta 14) y resumen de 6 meses. */
    val pressure: List<BpPoint> = emptyList(),
    val pressureSummary: BpSummary? = null,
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
            signals = HealthSignals().evaluate(data, today),
            headache = if (data.settings.tracks(HealthModules.HEADACHE)) {
                HeadacheInsights.summary(data, today.minusMonths(3), today).takeIf { it.days > 0 }
            } else {
                null
            },
            pregnancy = data.settings.pregnancyStartDate
                ?.takeIf { data.settings.isPregnant(today) }
                ?.let { Pregnancy.info(it, today) },
            days = RecentDays.last(data, today),
            daysLogged = RecentDays.last(data, today).count { it.logged },
            currentCycleDay = data.sortedPeriods.lastOrNull()
                ?.startDate
                ?.takeIf { !it.isAfter(today) }
                ?.let { (java.time.temporal.ChronoUnit.DAYS.between(it, today) + 1).toInt() },
            autoimmuneGrid = AutoimmuneInsights.grid(data, today),
            autoimmuneDates = (13 downTo 0).map { today.minusDays(it.toLong()) },
            autoimmuneCounts = AutoimmuneInsights.counts(data, from, today).take(6),
            pressure = BloodPressure.points(data, from, today).takeLast(14),
            pressureSummary = BloodPressure.summary(data, from, today),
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
