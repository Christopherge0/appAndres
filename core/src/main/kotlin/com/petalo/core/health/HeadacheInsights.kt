package com.petalo.core.health

import com.petalo.core.model.AppData
import com.petalo.core.model.Catalog
import com.petalo.core.model.DayLog
import com.petalo.core.util.Dates
import java.time.LocalDate

data class HeadacheSummary(
    val days: Int,
    val strongDays: Int,
    val auraDays: Int,
    /** Días con dolor de cabeza que cayeron entre 2 días antes y 3 días después de empezar la regla. */
    val nearPeriodDays: Int,
    val topTriggers: List<String>,
) {
    val nearPeriodPercent: Int get() = if (days == 0) 0 else nearPeriodDays * 100 / days
}

/** Cuenta los dolores de cabeza y mira si se juntan alrededor de la regla (migraña menstrual). */
object HeadacheInsights {
    /** La migraña menstrual suele empezar 2 días antes y hasta 3 días después del inicio de la regla. */
    private const val BEFORE = 2L
    private const val AFTER = 3L

    fun summary(data: AppData, from: LocalDate, to: LocalDate): HeadacheSummary {
        val logs = headacheLogs(data, from, to)
        val starts = data.periods.map { it.startDate }
        val near = logs.count { log -> isNearPeriod(log.localDate, starts) }
        val triggers = logs.flatMap { it.headacheTriggers }
            .groupingBy { it }.eachCount().entries
            .sortedByDescending { it.value }
            .take(3)
            .mapNotNull { Catalog.find(Catalog.headacheTriggers, it.key)?.label }
        return HeadacheSummary(
            days = logs.size,
            strongDays = logs.count { it.headache >= 3 },
            auraDays = logs.count { it.headacheAura },
            nearPeriodDays = near,
            topTriggers = triggers,
        )
    }

    /** Ciclos distintos en los que hubo dolor de cabeza cerca del inicio de la regla. */
    fun cyclesWithMenstrualHeadache(data: AppData, from: LocalDate, to: LocalDate): Int {
        val logs = headacheLogs(data, from, to).map { it.localDate }
        return data.periods.map { it.startDate }.count { start ->
            logs.any { Dates.inRange(it, start.minusDays(BEFORE), start.plusDays(AFTER)) }
        }
    }

    fun isNearPeriod(date: LocalDate, starts: List<LocalDate>): Boolean =
        starts.any { Dates.inRange(date, it.minusDays(BEFORE), it.plusDays(AFTER)) }

    private fun headacheLogs(data: AppData, from: LocalDate, to: LocalDate): List<DayLog> =
        data.logs.values.filter { it.headache > 0 && Dates.inRange(it.localDate, from, to) }
}
