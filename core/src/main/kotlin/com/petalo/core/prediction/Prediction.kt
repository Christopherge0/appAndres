package com.petalo.core.prediction

import java.time.LocalDate

enum class Phase { MENSTRUAL, FOLLICULAR, FERTILE, OVULATION, LUTEAL, PMS }

enum class Regularity { UNKNOWN, REGULAR, IRREGULAR }

/** Un ciclo ya terminado, calculado entre dos reglas consecutivas. */
data class CycleInfo(
    val start: LocalDate,
    val length: Int,
    val periodLength: Int?,
    val excluded: Boolean,
    val counted: Boolean,
)

/** Un ciclo futuro estimado. La ovulación se estima 14 días antes de la regla que lo cierra. */
data class PredictedCycle(
    val periodStart: LocalDate,
    val periodEnd: LocalDate,
    val ovulation: LocalDate,
    val fertileStart: LocalDate,
    val fertileEnd: LocalDate,
    val pmsStart: LocalDate,
)

/** Estadísticas que alimentan las predicciones. */
data class CycleStats(
    val avgCycle: Int,
    val avgPeriod: Int,
    val cyclesUsed: Int,
    val stdDev: Double,
    val spread: Int,
    val regularity: Regularity,
    val usingDefaults: Boolean,
)

/** Resultado completo para "hoy". */
data class Prediction(
    val stats: CycleStats,
    val lastStart: LocalDate,
    val inPeriod: Boolean,
    val cycleDay: Int,
    val daysLate: Int,
    val nextStart: LocalDate,
    val nextRangeStart: LocalDate,
    val nextRangeEnd: LocalDate,
    val daysUntilNext: Int,
    val phase: Phase,
    val current: PredictedCycle,
    val upcoming: List<PredictedCycle>,
) {
    val avgCycle: Int get() = stats.avgCycle
    val avgPeriod: Int get() = stats.avgPeriod

    /** Largo usado para dibujar el anillo: si va atrasada, el anillo se estira. */
    val ringLength: Int get() = maxOf(stats.avgCycle, cycleDay)
}
