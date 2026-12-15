package com.petalo.core.report

import com.petalo.core.model.AppData
import com.petalo.core.model.Catalog
import com.petalo.core.util.Dates
import java.time.LocalDate

data class Count(val label: String, val emoji: String, val days: Int)
data class TemperaturePoint(val date: LocalDate, val value: Float)

/** Cálculos para la pantalla de resumen y el informe. */
object CycleInsights {

    fun topSymptoms(data: AppData, from: LocalDate, to: LocalDate, limit: Int = 6): List<Count> =
        logsBetween(data, from, to)
            .flatMap { it.symptoms }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(limit)
            .mapNotNull { (id, n) -> Catalog.symptom(id)?.let { Count(it.label, it.emoji, n) } }

    fun topMoods(data: AppData, from: LocalDate, to: LocalDate, limit: Int = 4): List<Count> =
        logsBetween(data, from, to)
            .mapNotNull { it.mood }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(limit)
            .mapNotNull { (id, n) -> Catalog.mood(id)?.let { Count(it.label, it.emoji, n) } }

    fun strongPainDays(data: AppData, from: LocalDate, to: LocalDate): Int =
        logsBetween(data, from, to).count { it.pain >= 3 }

    fun pillDays(data: AppData, from: LocalDate, to: LocalDate): Int =
        logsBetween(data, from, to).count { it.pillTaken }

    fun temperatures(data: AppData, from: LocalDate, to: LocalDate): List<TemperaturePoint> =
        logsBetween(data, from, to)
            .mapNotNull { log -> log.temperature?.let { TemperaturePoint(log.localDate, it) } }
            .sortedBy { it.date }

    fun averageSleep(data: AppData, from: LocalDate, to: LocalDate): Float? =
        logsBetween(data, from, to).mapNotNull { it.sleepHours }.takeIf { it.isNotEmpty() }?.average()?.toFloat()

    private fun logsBetween(data: AppData, from: LocalDate, to: LocalDate) =
        data.logs.values.filter { Dates.inRange(it.localDate, from, to) }
}
