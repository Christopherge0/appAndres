package com.petalo.core.calendar

import com.petalo.core.model.AppData
import com.petalo.core.prediction.CyclePredictor
import com.petalo.core.prediction.Prediction
import com.petalo.core.util.Dates
import java.time.LocalDate
import java.time.YearMonth

enum class DayKind { NONE, PERIOD, PERIOD_PREDICTED, FERTILE, OVULATION, PMS }

data class CalendarDay(
    val date: LocalDate,
    val kind: DayKind,
    val isToday: Boolean,
    val hasLog: Boolean,
    val inMonth: Boolean,
)

/** Decide qué se pinta en cada día del calendario. */
class CycleCalendar(private val today: LocalDate) {

    fun kindOf(date: LocalDate, data: AppData, prediction: Prediction?): DayKind {
        val avgPeriod = prediction?.avgPeriod ?: data.settings.defaultPeriod
        val sorted = data.sortedPeriods
        sorted.forEachIndexed { index, p ->
            val start = p.startDate
            val isLast = index == sorted.lastIndex
            val end = p.endDate ?: start.plusDays((avgPeriod - 1).toLong())
            if (Dates.inRange(date, start, end)) {
                val openAndFuture = p.end == null && date.isAfter(today)
                val stale = p.end == null && !isLast
                return when {
                    openAndFuture -> DayKind.PERIOD_PREDICTED
                    stale && Dates.daysBetween(start, date) >= CyclePredictor.MAX_OPEN_DAYS -> DayKind.NONE
                    else -> DayKind.PERIOD
                }
            }
        }
        if (prediction == null) return DayKind.NONE
        val showFertility = data.settings.showFertility
        for (cycle in prediction.upcoming) {
            if (date.isAfter(today) && Dates.inRange(date, cycle.periodStart, cycle.periodEnd)) return DayKind.PERIOD_PREDICTED
            if (date.isBefore(prediction.lastStart)) continue
            if (showFertility && date == cycle.ovulation) return DayKind.OVULATION
            if (showFertility && Dates.inRange(date, cycle.fertileStart, cycle.fertileEnd)) return DayKind.FERTILE
            if (date.isAfter(today) && Dates.inRange(date, cycle.pmsStart, cycle.periodStart.minusDays(1))) return DayKind.PMS
        }
        return DayKind.NONE
    }

    /** Cuadrícula de 6 semanas que empieza en lunes. */
    fun month(month: YearMonth, data: AppData, prediction: Prediction?): List<CalendarDay> {
        val first = month.atDay(1)
        val offset = (first.dayOfWeek.value - 1).toLong()
        val start = first.minusDays(offset)
        return (0 until 42).map { i ->
            val date = start.plusDays(i.toLong())
            CalendarDay(
                date = date,
                kind = kindOf(date, data, prediction),
                isToday = date == today,
                hasLog = data.logs.containsKey(date.toString()),
                inMonth = YearMonth.from(date) == month,
            )
        }
    }
}
