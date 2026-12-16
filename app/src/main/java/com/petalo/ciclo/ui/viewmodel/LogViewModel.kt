package com.petalo.ciclo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.petalo.ciclo.domain.CycleFacade
import com.petalo.core.editing.CycleCommand
import com.petalo.core.model.DayLog
import com.petalo.core.model.Period
import com.petalo.core.model.Settings
import com.petalo.core.health.HealthSignal
import com.petalo.core.health.HealthSignals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class LogState(
    val date: LocalDate,
    val log: DayLog,
    val period: Period?,
    val isFuture: Boolean,
    val periodStartsHere: Boolean,
    val periodEndsHere: Boolean,
    /** Días seguidos que se ha sentido bajita (para el mensajito de apoyo). */
    val lowStreak: Int = 0,
    val settings: Settings = Settings(),
    /** Señales que piden atención hoy, según lo anotado en este día. */
    val urgent: List<HealthSignal> = emptyList(),
)

/** Diario de un día. Cada cambio se guarda al instante (sin botón Guardar). */
class LogViewModel(private val facade: CycleFacade) : ViewModel() {
    private val date = MutableStateFlow(LocalDate.now())
    private val signals = HealthSignals()

    val state: StateFlow<LogState?> = combine(facade.data.filterNotNull(), date) { data, day ->
        val period = CycleCommand.periodAt(data, day)
        LogState(
            date = day,
            log = data.logFor(day),
            period = period,
            isFuture = day.isAfter(LocalDate.now()),
            periodStartsHere = period?.startDate == day,
            periodEndsHere = period?.endDate == day,
            lowStreak = com.petalo.core.content.CareMessages.lowMoodStreak(data, LocalDate.now()),
            settings = data.settings,
            urgent = signals.urgentFor(data.logFor(day)),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun open(day: LocalDate) { date.value = day }
    fun shift(days: Long) {
        val next = date.value.plusDays(days)
        if (!next.isAfter(LocalDate.now())) date.value = next
    }

    fun edit(change: (DayLog) -> DayLog) {
        val day = date.value
        viewModelScope.launch { facade.editLog(day, change) }
    }

    fun startPeriodHere() = viewModelScope.launch { facade.startPeriod(date.value) }
    fun endPeriodHere() = viewModelScope.launch { facade.endPeriod(date.value) }
    fun removePeriod(period: Period) = viewModelScope.launch { facade.removePeriod(period) }
}
