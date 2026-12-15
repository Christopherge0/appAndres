package com.petalo.core.prediction

import com.petalo.core.model.Period
import com.petalo.core.model.Settings
import com.petalo.core.util.Dates
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Patrón Strategy: define cómo se calculan las estadísticas del ciclo.
 * Permite cambiar el método (por ejemplo, uno con temperatura) sin tocar la interfaz.
 */
interface PredictionStrategy {
    fun cycles(periods: List<Period>): List<CycleInfo>
    fun stats(periods: List<Period>, settings: Settings): CycleStats

    /** Cuántos días de margen se muestran a cada lado de la fecha estimada. */
    fun rangeHalfWidth(stats: CycleStats): Int
}

/**
 * Estrategia por defecto: promedio de los últimos ciclos válidos.
 * Ignora ciclos marcados como atípicos y los que están fuera de 21 a 45 días.
 */
class AverageCycleStrategy(
    private val maxCyclesUsed: Int = 6,
    private val validCycle: IntRange = 21..45,
    private val validPeriod: IntRange = 1..10,
) : PredictionStrategy {

    override fun cycles(periods: List<Period>): List<CycleInfo> =
        periods.sortedBy { it.start }.zipWithNext { a, b ->
            val length = Dates.daysBetween(a.startDate, b.startDate).toInt()
            val periodLength = a.endDate?.let { Dates.daysBetween(a.startDate, it).toInt() + 1 }
            CycleInfo(
                start = a.startDate,
                length = length,
                periodLength = periodLength,
                excluded = a.excluded,
                counted = !a.excluded && length in validCycle,
            )
        }

    override fun stats(periods: List<Period>, settings: Settings): CycleStats {
        val lengths = cycles(periods).filter { it.counted }.takeLast(maxCyclesUsed).map { it.length }
        val avgCycle = when {
            lengths.isEmpty() -> settings.defaultCycle
            else -> lengths.average().roundToInt()
        }
        val mean = lengths.average()
        val stdDev = if (lengths.size >= 2) {
            sqrt(lengths.sumOf { (it - mean).pow(2) } / (lengths.size - 1))
        } else {
            0.0
        }
        val spread = if (lengths.size >= 2) lengths.max() - lengths.min() else 0
        val regularity = when {
            lengths.size < 3 -> Regularity.UNKNOWN
            spread <= 7 -> Regularity.REGULAR
            else -> Regularity.IRREGULAR
        }
        val periodLengths = periods.sortedBy { it.start }
            .filter { !it.excluded }
            .mapNotNull { p -> p.endDate?.let { Dates.daysBetween(p.startDate, it).toInt() + 1 } }
            .filter { it in validPeriod }
            .takeLast(maxCyclesUsed)
        val avgPeriod = if (periodLengths.isEmpty()) settings.defaultPeriod else periodLengths.average().roundToInt()
        return CycleStats(
            avgCycle = avgCycle,
            avgPeriod = avgPeriod,
            cyclesUsed = lengths.size,
            stdDev = stdDev,
            spread = spread,
            regularity = regularity,
            usingDefaults = lengths.size < 2,
        )
    }

    override fun rangeHalfWidth(stats: CycleStats): Int =
        if (stats.usingDefaults) 3 else ceil(stats.stdDev).toInt().coerceIn(1, 7)
}
