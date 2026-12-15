package com.petalo.ciclo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.petalo.ciclo.domain.CycleFacade
import com.petalo.core.calendar.CalendarDay
import com.petalo.core.calendar.CycleCalendar
import com.petalo.core.prediction.PredictedCycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth

data class CalendarState(
    val month: YearMonth,
    val days: List<CalendarDay>,
    val upcoming: List<PredictedCycle>,
    val showFertility: Boolean,
    /** +1 si se avanzó de mes, -1 si se retrocedió (para la animación). */
    val direction: Int,
)

class CalendarViewModel(private val facade: CycleFacade) : ViewModel() {
    private val month = MutableStateFlow(YearMonth.now())
    private var direction = 0

    val state: StateFlow<CalendarState?> = combine(facade.data.filterNotNull(), month) { data, m ->
        val today = LocalDate.now()
        val prediction = facade.predict(data, today)
        CalendarState(
            month = m,
            days = CycleCalendar(today).month(m, data, prediction),
            upcoming = prediction?.upcoming?.take(4).orEmpty(),
            showFertility = data.settings.showFertility,
            direction = direction,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun next() { direction = 1; month.value = month.value.plusMonths(1) }
    fun previous() { direction = -1; month.value = month.value.minusMonths(1) }
    fun goToday() { direction = 0; month.value = YearMonth.now() }
}
