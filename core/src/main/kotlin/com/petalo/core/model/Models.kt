package com.petalo.core.model

import kotlinx.serialization.Serializable
import java.time.LocalDate

/**
 * Una regla registrada. Las fechas se guardan en formato ISO (aaaa-mm-dd) para que el
 * respaldo sea legible y estable entre versiones.
 *
 * @property excluded marca el ciclo que empieza con esta regla como atípico
 * (estrés, viaje, enfermedad): no cuenta para las predicciones.
 */
@Serializable
data class Period(
    val start: String,
    val end: String? = null,
    val excluded: Boolean = false,
) {
    val startDate: LocalDate get() = LocalDate.parse(start)
    val endDate: LocalDate? get() = end?.let(LocalDate::parse)
}

/** Registro diario. Todos los campos son opcionales y tienen un valor neutro por defecto. */
@Serializable
data class DayLog(
    val date: String,
    val flow: Int = 0,
    val pain: Int = 0,
    val mood: String? = null,
    val energy: Int = 0,
    val symptoms: List<String> = emptyList(),
    val sleepHours: Float? = null,
    val temperature: Float? = null,
    val pillTaken: Boolean = false,
    val intimacy: Boolean = false,
    val note: String = "",
) {
    val localDate: LocalDate get() = LocalDate.parse(date)

    val isEmpty: Boolean
        get() = flow == 0 && pain == 0 && mood == null && energy == 0 && symptoms.isEmpty() &&
            sleepHours == null && temperature == null && !pillTaken && !intimacy && note.isBlank()
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Serializable
data class Settings(
    val onboarded: Boolean = false,
    val name: String = "",
    val defaultCycle: Int = 28,
    val defaultPeriod: Int = 5,
    val showFertility: Boolean = true,
    val partnerMode: Boolean = true,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val remindPeriod: Boolean = true,
    val remindPeriodDaysBefore: Int = 2,
    val remindPill: Boolean = false,
    val pillHour: Int = 20,
    val pillMinute: Int = 0,
    val remindLog: Boolean = false,
    val logHour: Int = 21,
    val logMinute: Int = 0,
    /** Cada cuántos días le pregunta cómo se siente (1 = diario). */
    val logEveryDays: Int = 1,
    /** Frase de ánimo: viene activada de fábrica. */
    val cheerDaily: Boolean = true,
    val cheerHour: Int = 10,
    val cheerEveryDays: Int = 1,
    /** Consejos de la fase del ciclo: activados; por defecto solo cuando cambia la fase. */
    val phaseTips: Boolean = true,
    val phaseTipsDaily: Boolean = false,
    /** Mensajito de apoyo el día después de registrar ánimo bajo: ella lo enciende. */
    val moodSupport: Boolean = false,
    val pinHash: String? = null,
    val pinSalt: String? = null,
    val useBiometric: Boolean = false,
    val watchSync: Boolean = false,
    val healthConnect: Boolean = false,
) {
    val hasPin: Boolean get() = pinHash != null && pinSalt != null
}

/** Todo lo que la app guarda. Es también el formato del archivo de respaldo. */
@Serializable
data class AppData(
    val version: Int = CURRENT_VERSION,
    val periods: List<Period> = emptyList(),
    val logs: Map<String, DayLog> = emptyMap(),
    val settings: Settings = Settings(),
) {
    val sortedPeriods: List<Period> get() = periods.sortedBy { it.start }

    fun logFor(date: LocalDate): DayLog = logs[date.toString()] ?: DayLog(date.toString())

    companion object {
        /** 2: llegan los mensajitos de cariño y el aviso de la regla viene activado. */
        const val CURRENT_VERSION = 2
    }
}
