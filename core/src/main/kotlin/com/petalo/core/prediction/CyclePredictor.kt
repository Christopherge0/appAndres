package com.petalo.core.prediction

import com.petalo.core.model.AppData
import com.petalo.core.util.Dates
import java.time.LocalDate

/**
 * Calcula el estado del ciclo para una fecha. Es una clase pura (sin Android),
 * así que se prueba con pruebas unitarias y la usan tanto el teléfono como el reloj.
 */
class CyclePredictor(
    private val strategy: PredictionStrategy = AverageCycleStrategy(),
) {
    fun cycles(data: AppData): List<CycleInfo> = strategy.cycles(data.periods)

    fun stats(data: AppData): CycleStats = strategy.stats(data.periods, data.settings)

    fun predict(data: AppData, today: LocalDate, months: Int = 12): Prediction? {
        val periods = data.sortedPeriods
        if (periods.isEmpty()) return null
        val stats = strategy.stats(periods, data.settings)

        val last = periods.last()
        val lastStart = last.startDate
        val assumedEnd = last.endDate ?: lastStart.plusDays((stats.avgPeriod - 1).toLong())
        val openTooLong = last.end == null && Dates.daysBetween(lastStart, today) >= MAX_OPEN_DAYS
        val inPeriod = Dates.inRange(today, lastStart, assumedEnd) && !openTooLong
        val cycleDay = if (today.isBefore(lastStart)) 0 else Dates.daysBetween(lastStart, today).toInt() + 1

        val expected = lastStart.plusDays(stats.avgCycle.toLong())
        val daysLate = if (today.isAfter(expected)) Dates.daysBetween(expected, today).toInt() else 0
        val base = if (daysLate > 0) today else expected
        val half = strategy.rangeHalfWidth(stats)

        val horizon = today.plusDays(months * 31L)
        val upcoming = generateSequence(0) { it + 1 }
            .map { k -> cycleEndingAt(base.plusDays(k.toLong() * stats.avgCycle), stats.avgPeriod) }
            .takeWhile { !it.periodStart.isAfter(horizon) }
            .toList()
        val current = upcoming.first()

        val phase = when {
            inPeriod -> Phase.MENSTRUAL
            daysLate > 0 -> Phase.LUTEAL
            today == current.ovulation -> Phase.OVULATION
            Dates.inRange(today, current.fertileStart, current.fertileEnd) -> Phase.FERTILE
            today.isBefore(current.fertileStart) -> Phase.FOLLICULAR
            !today.isBefore(current.pmsStart) -> Phase.PMS
            else -> Phase.LUTEAL
        }

        return Prediction(
            stats = stats,
            lastStart = lastStart,
            inPeriod = inPeriod,
            cycleDay = cycleDay,
            daysLate = daysLate,
            nextStart = base,
            nextRangeStart = if (daysLate > 0) base else base.minusDays(half.toLong()),
            nextRangeEnd = base.plusDays(half.toLong()),
            daysUntilNext = Dates.daysBetween(today, base).toInt(),
            phase = phase,
            current = current,
            upcoming = upcoming,
        )
    }

    companion object {
        /** Una regla sin fecha de fin deja de considerarse "en curso" después de estos días. */
        const val MAX_OPEN_DAYS = 10

        fun cycleEndingAt(periodStart: LocalDate, avgPeriod: Int): PredictedCycle {
            val ovulation = periodStart.minusDays(14)
            return PredictedCycle(
                periodStart = periodStart,
                periodEnd = periodStart.plusDays((avgPeriod - 1).toLong()),
                ovulation = ovulation,
                fertileStart = ovulation.minusDays(5),
                fertileEnd = ovulation.plusDays(1),
                pmsStart = periodStart.minusDays(5),
            )
        }
    }
}
