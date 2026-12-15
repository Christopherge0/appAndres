package com.petalo.core.editing

import com.petalo.core.model.AppData
import com.petalo.core.model.DayLog
import com.petalo.core.model.Period
import com.petalo.core.prediction.CyclePredictor
import com.petalo.core.util.Dates
import java.time.LocalDate

/**
 * Patrón Command: cada cambio de los datos es un objeto que sabe aplicarse.
 * Así la pantalla del teléfono y el reloj usan exactamente las mismas reglas.
 * Las funciones son puras: reciben los datos y devuelven datos nuevos.
 */
sealed interface CycleCommand {
    fun applyTo(data: AppData): AppData

    /** La regla empezó en [date]. Cierra una regla anterior que quedó abierta. */
    data class StartPeriod(val date: LocalDate) : CycleCommand {
        override fun applyTo(data: AppData): AppData {
            if (data.periods.any { covers(it, date, data.settings.defaultPeriod) }) return data
            val avg = data.settings.defaultPeriod
            val closed = data.periods.map { p ->
                if (p.end == null && p.startDate.isBefore(date)) {
                    val assumed = p.startDate.plusDays((avg - 1).toLong())
                    val dayBefore = date.minusDays(1)
                    p.copy(end = (if (assumed.isBefore(dayBefore)) assumed else dayBefore).toString())
                } else {
                    p
                }
            }
            return data.copy(periods = (closed + Period(date.toString())).sortedBy { it.start })
        }
    }

    /** La regla terminó en [date]: se cierra la regla más reciente que empezó antes. */
    data class EndPeriod(val date: LocalDate) : CycleCommand {
        override fun applyTo(data: AppData): AppData {
            val target = data.periods
                .filter { !it.startDate.isAfter(date) && Dates.daysBetween(it.startDate, date) < MAX_PERIOD_DAYS }
                .maxByOrNull { it.start } ?: return data
            return data.copy(periods = data.periods.map { if (it == target) it.copy(end = date.toString()) else it })
        }
    }

    data class RemovePeriod(val start: String) : CycleCommand {
        override fun applyTo(data: AppData) = data.copy(periods = data.periods.filterNot { it.start == start })
    }

    /** Marca o desmarca el ciclo que empieza en [start] como atípico. */
    data class ToggleExcluded(val start: String) : CycleCommand {
        override fun applyTo(data: AppData) = data.copy(
            periods = data.periods.map { if (it.start == start) it.copy(excluded = !it.excluded) else it },
        )
    }

    /** Guarda el registro de un día; un registro vacío se borra. */
    data class SaveLog(val log: DayLog) : CycleCommand {
        override fun applyTo(data: AppData) = data.copy(
            logs = if (log.isEmpty) data.logs - log.date else data.logs + (log.date to log),
        )
    }

    /** Edita un registro existente con una función. */
    data class EditLog(val date: LocalDate, val edit: (DayLog) -> DayLog) : CycleCommand {
        override fun applyTo(data: AppData) = SaveLog(edit(data.logFor(date))).applyTo(data)
    }

    companion object {
        const val MAX_PERIOD_DAYS = 15

        /** ¿La regla [p] incluye [date]? Una regla abierta se considera de [avg] días. */
        fun covers(p: Period, date: LocalDate, avg: Int): Boolean {
            val end = p.endDate ?: p.startDate.plusDays((maxOf(avg, CyclePredictor.MAX_OPEN_DAYS) - 1).toLong())
            return Dates.inRange(date, p.startDate, end)
        }

        fun periodAt(data: AppData, date: LocalDate): Period? =
            data.periods.firstOrNull { covers(it, date, data.settings.defaultPeriod) }
    }
}
