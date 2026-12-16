package com.petalo.core.report

import com.petalo.core.model.AppData
import com.petalo.core.model.Catalog
import java.time.LocalDate

/** Lo anotado en un dia, listo para dibujarlo en una grafica. */
data class DayPoint(
    val date: LocalDate,
    val logged: Boolean,
    val inPeriod: Boolean,
    val flow: Int,
    val pain: Int,
    val headache: Int,
    val energy: Int,
    val moodEmoji: String?,
)

/** Ultimos dias anotados. Sirve desde el primer dia de uso, sin esperar ciclos completos. */
object RecentDays {
    fun last(data: AppData, today: LocalDate, count: Int = 14): List<DayPoint> =
        (count - 1 downTo 0).map { back ->
            val date = today.minusDays(back.toLong())
            val log = data.logs[date.toString()]
            DayPoint(
                date = date,
                logged = log != null,
                inPeriod = isPeriodDay(data, date),
                flow = log?.flow ?: 0,
                pain = log?.pain ?: 0,
                headache = log?.headache ?: 0,
                energy = log?.energy ?: 0,
                moodEmoji = log?.mood?.let { id -> Catalog.moods.firstOrNull { it.id == id }?.emoji },
            )
        }

    /** Dias desde el primer registro o la primera regla anotada, contando hoy. */
    fun daysTracked(data: AppData, today: LocalDate): Int {
        val first = (data.logs.keys.map(LocalDate::parse) + data.periods.map { it.startDate }).minOrNull() ?: return 0
        return (java.time.temporal.ChronoUnit.DAYS.between(first, today) + 1).toInt().coerceAtLeast(0)
    }

    private fun isPeriodDay(data: AppData, date: LocalDate): Boolean = data.periods.any { p ->
        val end = p.endDate ?: p.startDate.plusDays(6)
        !date.isBefore(p.startDate) && !date.isAfter(end)
    }
}
