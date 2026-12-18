package com.petalo.core.report

import com.petalo.core.health.AutoimmuneInsights
import com.petalo.core.health.BloodPressure
import com.petalo.core.health.BpCategory
import com.petalo.core.health.HeadacheInsights
import com.petalo.core.health.HealthSignals
import com.petalo.core.health.SignalLevel
import com.petalo.core.model.AppData
import com.petalo.core.model.Catalog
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
        appendWomensHealth(sb, from)
        sb.appendLine()
        sb.appendLine("Es un registro personal. Las fechas estimadas no son un diagnóstico.")
        return sb.toString().trimEnd()
    }

    /** Lo de salud de la mujer: solo las partes que tienen datos. */
    private fun appendWomensHealth(sb: StringBuilder, from: LocalDate) {
        val logs = data.logs.values.filter { Dates.inRange(it.localDate, from, today) }
        val settings = data.settings

        val method = Catalog.find(Catalog.contraceptives, settings.contraception)
        if (method != null && method.id != "ninguno") {
            sb.appendLine()
            sb.appendLine("Método anticonceptivo: ${method.label}")
            settings.contraceptionNextDate?.let { sb.appendLine("- Próximo cambio: ${Dates.long(it)}") }
        }

        val headache = HeadacheInsights.summary(data, from, today)
        if (headache.days > 0) {
            sb.appendLine()
            sb.appendLine("Dolor de cabeza")
            sb.appendLine("- Días con dolor: ${headache.days} (fuerte: ${headache.strongDays})")
            if (headache.auraDays > 0) sb.appendLine("- Con aura: ${headache.auraDays} días")
            sb.appendLine("- Entre 2 días antes y 3 después del inicio de la regla: ${headache.nearPeriodDays} días (${headache.nearPeriodPercent} %)")
            if (headache.topTriggers.isNotEmpty()) sb.appendLine("- Posibles detonantes que anotó: ${headache.topTriggers.joinToString()}")
        }

        BloodPressure.summary(data, from, today)?.let { bp ->
            sb.appendLine()
            sb.appendLine("Presión arterial anotada")
            sb.appendLine("- Lecturas: ${bp.readings}")
            sb.appendLine("- Promedio: ${bp.avgSystolic}/${bp.avgDiastolic} mmHg")
            sb.appendLine("- Rango: alta ${bp.minSystolic} a ${bp.maxSystolic}, baja ${bp.minDiastolic} a ${bp.maxDiastolic}")
            bp.avgPulse?.let { sb.appendLine("- Pulso promedio: $it por minuto") }
            BpCategory.entries.filter { it in bp.byCategory }.forEach { c ->
                val n = bp.byCategory.getValue(c)
                sb.appendLine("- ${c.label}: $n ${if (n == 1) "lectura" else "lecturas"}")
            }
            BloodPressure.points(data, from, today).takeLast(10).forEach { p ->
                val pulse = p.pulse?.let { ", pulso $it" } ?: ""
                sb.appendLine("  ${Dates.short(p.date)}: ${p.systolic}/${p.diastolic}$pulse")
            }
        }

        val autoimmune = AutoimmuneInsights.counts(data, from, today)
        if (autoimmune.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Síntomas autoinmunes que anotó")
            sb.appendLine("- Días con al menos uno: ${AutoimmuneInsights.daysWithAny(data, from, today)}")
            autoimmune.forEach { sb.appendLine("- ${it.label}: ${it.days} ${if (it.days == 1) "día" else "días"}") }
        }

        val places = countLabels(logs.flatMap { it.painPlaces }, Catalog.painPlaces)
        if (places.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Dónde le dolió")
            places.forEach { sb.appendLine("- $it") }
        }

        val bleeding = countLabels(logs.flatMap { it.bleeding }, Catalog.bleedingSigns)
        if (bleeding.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Señales del sangrado")
            bleeding.forEach { sb.appendLine("- $it") }
        }

        val discharge = countLabels(logs.mapNotNull { it.discharge }, Catalog.discharge)
        if (discharge.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Flujo vaginal")
            discharge.forEach { sb.appendLine("- $it") }
        }

        val meds = logs.flatMap { it.meds }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }
        if (meds.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Medicinas que anotó (sin dosis)")
            meds.forEach { sb.appendLine("- ${it.key}: ${it.value} días") }
        }

        if (settings.checkups.any { it.last != null }) {
            sb.appendLine()
            sb.appendLine("Chequeos")
            settings.checkups.filter { it.last != null }.forEach { c ->
                sb.appendLine("- ${c.label}: último el ${Dates.long(c.lastDate!!)}")
            }
        }

        val signals = HealthSignals().evaluate(data, today).filter { it.level != SignalLevel.INFO || it.id == "migrana_menstrual" }
        if (signals.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Lo que la app notó en sus registros")
            signals.forEach { signal ->
                val ref = if (signal.refs.isEmpty()) "" else " (según ${signal.source})"
                sb.appendLine("- ${signal.title}$ref")
            }
        }

        val questions = settings.doctorQuestions.trim()
        if (questions.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Sus preguntas para la cita")
            questions.lines().filter { it.isNotBlank() }.forEach { sb.appendLine("- ${it.trim().removePrefix("-").trim()}") }
        }
    }

    private fun countLabels(ids: List<String>, options: List<com.petalo.core.model.Option>): List<String> =
        ids.groupingBy { it }.eachCount().entries
            .sortedByDescending { it.value }
            .mapNotNull { (id, n) -> Catalog.find(options, id)?.let { "${it.label}: $n ${if (n == 1) "día" else "días"}" } }
}
