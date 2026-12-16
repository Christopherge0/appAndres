package com.petalo.ciclo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.petalo.ciclo.domain.CycleFacade
import com.petalo.ciclo.domain.LoveNote
import com.petalo.core.health.SignalLevel
import com.petalo.core.calendar.DayKind
import com.petalo.core.content.PhaseTip
import com.petalo.core.content.TipFactory
import com.petalo.core.model.AppData
import com.petalo.core.prediction.Prediction
import com.petalo.core.util.Dates
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeState(
    val data: AppData,
    val today: LocalDate,
    val prediction: Prediction?,
    val tip: PhaseTip?,
    val ringKinds: List<DayKind>,
    val openPeriod: Boolean,
    val loveNote: LoveNote? = null,
    /** Señales que vale la pena revisar (no las informativas). */
    val toReview: Int = 0,
)

class HomeViewModel(private val facade: CycleFacade) : ViewModel() {
    private val today = MutableStateFlow(LocalDate.now())

    val state: StateFlow<HomeState?> = combine(facade.data.filterNotNull(), today) { data, day ->
        val prediction = facade.predict(data, day)
        HomeState(
            data = data,
            today = day,
            prediction = prediction,
            tip = prediction?.let { TipFactory.create(it.phase, data.settings.showFertility) },
            ringKinds = prediction?.let { ringKinds(data, it) }.orEmpty(),
            openPeriod = prediction?.inPeriod == true &&
                data.sortedPeriods.lastOrNull()?.end == null,
            loveNote = facade.loveNote(data, day),
            toReview = facade.healthSignals(data, day).count { it.level != SignalLevel.INFO },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun mailbox(data: AppData, day: LocalDate) = facade.loveMailbox(data, day)

    /** Se llama al volver a la app para que "hoy" cambie después de medianoche. */
    fun refreshDay() { today.value = LocalDate.now() }

    fun startPeriod(date: LocalDate = LocalDate.now()) = viewModelScope.launch { facade.startPeriod(date) }
    fun endPeriod(date: LocalDate = LocalDate.now()) = viewModelScope.launch { facade.endPeriod(date) }

    /** Colores del anillo: un segmento por día del ciclo actual. */
    private fun ringKinds(data: AppData, p: Prediction): List<DayKind> {
        val last = data.sortedPeriods.last()
        val periodEnd = last.endDate ?: last.startDate.plusDays((p.avgPeriod - 1).toLong())
        val cycle = p.current
        val fertility = data.settings.showFertility
        return (0 until p.ringLength).map { i ->
            val date = p.lastStart.plusDays(i.toLong())
            when {
                Dates.inRange(date, last.startDate, periodEnd) -> DayKind.PERIOD
                fertility && date == cycle.ovulation -> DayKind.OVULATION
                fertility && Dates.inRange(date, cycle.fertileStart, cycle.fertileEnd) -> DayKind.FERTILE
                !date.isBefore(cycle.pmsStart) && date.isBefore(cycle.periodStart) -> DayKind.PMS
                else -> DayKind.NONE
            }
        }
    }
}
