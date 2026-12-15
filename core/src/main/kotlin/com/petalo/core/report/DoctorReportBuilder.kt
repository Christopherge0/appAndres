package com.petalo.core.report

import com.petalo.core.model.AppData
import com.petalo.core.prediction.CyclePredictor
import com.petalo.core.prediction.Regularity
import com.petalo.core.util.Dates
import java.time.LocalDate

/**
 * Patrón Builder: arma el informe para el médico paso a paso.
 * Las notas personales no se incluyen.
 */
class DoctorReportBuilder(
    private val data: AppData,
    private val today: LocalDate,
    private val predictor: CyclePredictor = CyclePredictor(),
) {
    private var months: Long = 6
    private var includeSymptoms = true
    private var includeMoods = true
    private var includeTemperature = true

    fun months(value: Int) = apply { months = value.toLong().coerceIn(1, 24) }
    fun includeSymptoms(value: Boolean) = apply { includeSymptoms = value }
    fun includeMoods(value: Boolean) = apply { includeMoods = value }
    fun includeTemperature(value: Boolean) = apply { includeTemperature = value }

    fun build(): String {
        val from = today.minusMonths(months)
        val stats = predictor.stats(data)
        val cycles = predictor.cycles(data).associateBy { it.start }
        val sb = StringBuilder()
        sb.appendLine("Informe del ciclo")
        sb.appendLine("Generado el ${Dates.long(today)}")
        sb.appendLine("Período: ${Dates.long(from)} a ${Dates.long(today)}")
        sb.appendLine()
        sb.appendLine("Resumen")
        sb.appendLine("- Ciclo promedio: ${stats.avgCycle} días (con ${stats.cyclesUsed} ciclos)")
        sb.appendLine("- Duración promedio de la regla: ${stats.avgPeriod} días")
        val reg = when (stats.regularity) {
            Regularity.REGULAR -> "regular (variación de ${stats.spread} días)"
            Regularity.IRREGULAR -> "irregular (variación de ${stats.spread} días)"
            Regularity.UNKNOWN -> "faltan ciclos para saberlo"
        }
        sb.appendLine("- Regularidad: $reg")
        sb.appendLine()
        sb.appendLine("Reglas registradas")
        val periods = data.sortedPeriods.filter { !it.startDate.isBefore(from) }
        if (periods.isEmpty()) sb.appendLine("- Sin registros en este período")
        periods.forEach { p ->
            val end = p.endDate
            val duration = end?.let { " (${Dates.daysBetween(p.startDate, it) + 1} días)" } ?: ""
            val cycle = cycles[p.startDate]?.let { ", ciclo de ${it.length} días" } ?: ""
            val excluded = if (p.excluded) " [marcado como atípico]" else ""
            val endText = end?.let { " al ${Dates.short(it)}" } ?: ""
            sb.appendLine("- ${Dates.short(p.startDate)} ${p.startDate.year}$endText$duration$cycle$excluded")
        }
        if (includeSymptoms) {
            val symptoms = CycleInsights.topSymptoms(data, from, today, limit = 10)
            sb.appendLine()
            sb.appendLine("Síntomas más frecuentes")
            if (symptoms.isEmpty()) sb.appendLine("- Sin registros")
            symptoms.forEach { sb.appendLine("- ${it.label}: ${it.days} días") }
            sb.appendLine("- Días con dolor fuerte: ${CycleInsights.strongPainDays(data, from, today)}")
        }
        if (includeMoods) {
            val moods = CycleInsights.topMoods(data, from, today)
            if (moods.isNotEmpty()) {
                sb.appendLine()
                sb.appendLine("Ánimo más registrado")
                moods.forEach { sb.appendLine("- ${it.label}: ${it.days} días") }
            }
        }
        val pills = CycleInsights.pillDays(data, from, today)
        if (pills > 0) {
            sb.appendLine()
            sb.appendLine("Pastilla anticonceptiva registrada: $pills días")
        }
        if (includeTemperature) {
            val temps = CycleInsights.temperatures(data, from, today)
            if (temps.isNotEmpty()) {
                sb.appendLine()
                sb.appendLine("Temperatura registrada: ${temps.size} días, de ${temps.minOf { it.value }} a ${temps.maxOf { it.value }} °C")
            }
        }
        sb.appendLine()
        sb.appendLine("Es un registro personal. Las fechas estimadas no son un diagnóstico.")
        return sb.toString().trimEnd()
    }
}
