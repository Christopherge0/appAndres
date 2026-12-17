package com.petalo.core.health

import com.petalo.core.model.AppData
import com.petalo.core.model.Catalog
import com.petalo.core.model.Option
import com.petalo.core.report.Count
import com.petalo.core.util.Dates
import java.time.LocalDate

/** Una fila de la gráfica: un síntoma y si lo anotó cada día. */
data class SymptomRow(val option: Option, val marks: List<Boolean>) {
    val days: Int get() = marks.count { it }
}

/**
 * Gráficas de los síntomas autoinmunes que ella marca en el Diario, junto a los de la regla.
 * Cuenta lo que anotó; no interpreta ni diagnostica.
 */
object AutoimmuneInsights {
    private val ids: Set<String> get() = Catalog.autoimmuneSymptoms.map { it.id }.toSet()

    /** Los que más se repiten en las fuentes (OWH, NHS, Johns Hopkins). */
    val keySymptoms = setOf("fatiga_ai", "articulaciones", "articulaciones_hinchadas", "rigidez_manana", "erupcion_sol", "fiebre_baja")

    private fun logsIn(data: AppData, from: LocalDate, to: LocalDate) =
        data.logs.values.filter { Dates.inRange(it.localDate, from, to) }

    /** Días con cada síntoma autoinmune en el período, de más a menos. */
    fun counts(data: AppData, from: LocalDate, to: LocalDate): List<Count> {
        val known = ids
        return logsIn(data, from, to)
            .flatMap { log -> log.symptoms.filter { it in known } }
            .groupingBy { it }.eachCount().entries
            .sortedByDescending { it.value }
            .mapNotNull { (id, n) -> Catalog.symptom(id)?.let { Count(it.label, it.emoji, n) } }
    }

    /**
     * Últimos [days] días por síntoma, del más viejo a hoy. Salen los que anotó en los últimos
     * 30 días, así la gráfica aparece desde el primer registro.
     */
    fun grid(data: AppData, today: LocalDate, days: Int = 14, maxRows: Int = 8): List<SymptomRow> {
        val dates = (days - 1 downTo 0).map { today.minusDays(it.toLong()) }
        val recent = logsIn(data, today.minusDays(29), today)
        return Catalog.autoimmuneSymptoms
            .map { option -> option to recent.count { option.id in it.symptoms } }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(maxRows)
            .map { (option, _) ->
                SymptomRow(option, dates.map { d -> data.logs[d.toString()]?.symptoms?.contains(option.id) == true })
            }
    }

    /** Días con al menos un síntoma autoinmune. */
    fun daysWithAny(data: AppData, from: LocalDate, to: LocalDate): Int {
        val known = ids
        return logsIn(data, from, to).count { log -> log.symptoms.any { it in known } }
    }

    fun keyDays(data: AppData, from: LocalDate, to: LocalDate): Int =
        logsIn(data, from, to).count { log -> log.symptoms.any { it in keySymptoms } }
}
