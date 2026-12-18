package com.petalo.core.health

import com.petalo.core.model.AppData
import com.petalo.core.model.DayLog
import com.petalo.core.util.Dates
import java.time.LocalDate

/**
 * Categorías de la presión en adultos. Son las mismas para mujeres y hombres.
 * Alta según CDC y AHA; baja según el NHS (menos de 90/60).
 */
enum class BpCategory(val label: String, val emoji: String) {
    LOW("Baja", "🔽"),
    NORMAL("Normal", "💚"),
    ELEVATED("Un poco elevada", "🟡"),
    HIGH_1("Alta, etapa 1", "🟠"),
    HIGH_2("Alta, etapa 2", "🔴"),
    SEVERE("Muy alta", "🚨"),
}

/** Una lectura de un día, para la gráfica. */
data class BpPoint(val date: LocalDate, val systolic: Int, val diastolic: Int, val pulse: Int?, val imported: Boolean) {
    val category: BpCategory get() = BloodPressure.category(systolic, diastolic)
}

/** Resumen del período para la pantalla y el informe. */
data class BpSummary(
    val readings: Int,
    val avgSystolic: Int,
    val avgDiastolic: Int,
    val minSystolic: Int,
    val maxSystolic: Int,
    val minDiastolic: Int,
    val maxDiastolic: Int,
    val avgPulse: Int?,
    val byCategory: Map<BpCategory, Int>,
)

object BloodPressure {
    val SYSTOLIC_RANGE = 60..260
    val DIASTOLIC_RANGE = 30..160
    val PULSE_RANGE = 30..220

    fun isValid(systolic: Int?, diastolic: Int?): Boolean =
        systolic != null && diastolic != null &&
            systolic in SYSTOLIC_RANGE && diastolic in DIASTOLIC_RANGE && systolic > diastolic

    /** Clasifica con la cifra más alta de las dos, como hacen las guías. */
    fun category(systolic: Int, diastolic: Int): BpCategory = when {
        systolic > 180 || diastolic > 120 -> BpCategory.SEVERE
        systolic >= 140 || diastolic >= 90 -> BpCategory.HIGH_2
        systolic >= 130 || diastolic >= 80 -> BpCategory.HIGH_1
        systolic >= 120 -> BpCategory.ELEVATED
        systolic < 90 || diastolic < 60 -> BpCategory.LOW
        else -> BpCategory.NORMAL
    }

    fun category(log: DayLog): BpCategory? =
        if (log.hasBloodPressure) category(log.bpSystolic!!, log.bpDiastolic!!) else null

    fun points(data: AppData, from: LocalDate, to: LocalDate): List<BpPoint> =
        data.logs.values
            .filter { it.hasBloodPressure && Dates.inRange(it.localDate, from, to) }
            .sortedBy { it.date }
            .map { BpPoint(it.localDate, it.bpSystolic!!, it.bpDiastolic!!, it.bpPulse, it.bpImported) }

    fun summary(data: AppData, from: LocalDate, to: LocalDate): BpSummary? {
        val list = points(data, from, to)
        if (list.isEmpty()) return null
        val pulses = list.mapNotNull { it.pulse }
        return BpSummary(
            readings = list.size,
            avgSystolic = list.map { it.systolic }.average().toInt(),
            avgDiastolic = list.map { it.diastolic }.average().toInt(),
            minSystolic = list.minOf { it.systolic },
            maxSystolic = list.maxOf { it.systolic },
            minDiastolic = list.minOf { it.diastolic },
            maxDiastolic = list.maxOf { it.diastolic },
            avgPulse = pulses.takeIf { it.isNotEmpty() }?.average()?.toInt(),
            byCategory = list.groupingBy { it.category }.eachCount(),
        )
    }
}
