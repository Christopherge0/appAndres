package com.petalo.core.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Utilidades de fechas y formato en español. */
object Dates {
    val SPANISH: Locale = Locale.forLanguageTag("es")
    private val short = DateTimeFormatter.ofPattern("d MMM", SPANISH)
    private val long = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", SPANISH)
    private val dayMonth = DateTimeFormatter.ofPattern("d 'de' MMMM", SPANISH)
    private val month = DateTimeFormatter.ofPattern("MMMM yyyy", SPANISH)
    private val weekday = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", SPANISH)

    fun daysBetween(from: LocalDate, to: LocalDate): Long = ChronoUnit.DAYS.between(from, to)

    fun inRange(date: LocalDate, start: LocalDate, end: LocalDate): Boolean =
        !date.isBefore(start) && !date.isAfter(end)

    fun short(date: LocalDate): String = date.format(short).replace(".", "")
    fun long(date: LocalDate): String = date.format(long)
    fun dayMonth(date: LocalDate): String = date.format(dayMonth)
    fun month(date: LocalDate): String = date.format(month).replaceFirstChar { it.uppercase(SPANISH) }
    fun weekday(date: LocalDate): String = date.format(weekday).replaceFirstChar { it.uppercase(SPANISH) }

    /** Días que dura algo: "del 24 al 28 de diciembre" o "del 30 de dic al 3 de ene". */
    fun span(start: LocalDate, end: LocalDate): String = when {
        start == end -> "el ${dayMonth(start)}"
        start.month == end.month -> "del ${start.dayOfMonth} al ${dayMonth(end)}"
        else -> "del ${short(start)} al ${short(end)}"
    }

    /** "entre el 3 y el 6 de enero" o "entre el 30 de dic y el 2 de ene". */
    fun range(start: LocalDate, end: LocalDate): String = when {
        start == end -> "el ${dayMonth(start)}"
        start.month == end.month -> "entre el ${start.dayOfMonth} y el ${dayMonth(end)}"
        else -> "entre el ${short(start)} y el ${short(end)}"
    }
}
