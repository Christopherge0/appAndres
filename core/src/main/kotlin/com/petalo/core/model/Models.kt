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
    /** Dolor de cabeza: 0 nada, 1 leve, 2 moderado, 3 fuerte. */
    val headache: Int = 0,
    /** Aura antes del dolor de cabeza (luces, zigzag, hormigueo). */
    val headacheAura: Boolean = false,
    val headacheTriggers: List<String> = emptyList(),
    /** Dónde le duele (vientre bajo, al orinar, al tener relaciones...). */
    val painPlaces: List<String> = emptyList(),
    /** Señales del sangrado (coágulos, empapa cada hora, manchado entre reglas...). */
    val bleeding: List<String> = emptyList(),
    /** Tipo de flujo vaginal del día. */
    val discharge: String? = null,
    /** Medicinas que tomó ese día (solo el nombre que ella guardó, sin dosis). */
    val meds: List<String> = emptyList(),
    /** Hizo la autoexploración de senos. */
    val breastCheck: Boolean = false,
    /** Prueba de ovulación: null sin prueba, true positiva, false negativa. */
    val ovulationTest: Boolean? = null,
    /** Presión arterial en mmHg: la alta (sistólica) y la baja (diastólica). */
    val bpSystolic: Int? = null,
    val bpDiastolic: Int? = null,
    /** Pulso tomado junto con la presión, en latidos por minuto. */
    val bpPulse: Int? = null,
    /** La presión vino de Health Connect (reloj o tensiómetro), no escrita a mano. */
    val bpImported: Boolean = false,
) {
    val hasBloodPressure: Boolean get() = bpSystolic != null && bpDiastolic != null

    val localDate: LocalDate get() = LocalDate.parse(date)

    val isEmpty: Boolean
        get() = flow == 0 && pain == 0 && mood == null && energy == 0 && symptoms.isEmpty() &&
            sleepHours == null && temperature == null && !pillTaken && !intimacy && note.isBlank() &&
            headache == 0 && !headacheAura && headacheTriggers.isEmpty() && painPlaces.isEmpty() &&
            bleeding.isEmpty() && discharge == null && meds.isEmpty() && !breastCheck && ovulationTest == null && !hasBloodPressure && bpPulse == null
}

/** Un chequeo médico que ella quiere recordar (citología, mamografía...). */
@Serializable
data class Checkup(
    val id: String,
    val label: String,
    /** Última vez que fue (aaaa-mm-dd), si la sabe. */
    val last: String? = null,
    /** Cada cuántos meses le toca, según le dijo su médico. */
    val everyMonths: Int = 12,
) {
    val lastDate: LocalDate? get() = last?.let(LocalDate::parse)
    val nextDate: LocalDate? get() = lastDate?.plusMonths(everyMonths.toLong())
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
    /** Lo que ella quiere seguir además de lo básico (ver [HealthModules]). */
    val modules: List<String> = HealthModules.DEFAULTS,
    /** Método anticonceptivo (ver [Catalog.contraceptives]). */
    val contraception: String = "ninguno",
    /** Próximo cambio o vencimiento del método (inyección, anillo, implante, DIU...). */
    val contraceptionNext: String? = null,
    val remindContraception: Boolean = false,
    /** Sus medicinas, solo por nombre. La dosis la decide su médico. */
    val myMeds: List<String> = emptyList(),
    val checkups: List<Checkup> = emptyList(),
    val remindCheckups: Boolean = true,
    /** Recordatorio mensual de conocer sus senos, una semana después de la regla. */
    val remindBreastCheck: Boolean = false,
    /** Primer día de la última regla antes del embarazo (para contar semanas). */
    val pregnancyStart: String? = null,
    /** Preguntas que quiere hacerle al médico; salen en el informe. */
    val doctorQuestions: String = "",
    /** Fecha en que aceptó el aviso de privacidad (Ley 8968). null: todavía no lo ha visto. */
    val privacyAccepted: String? = null,
    /** Mensajes especiales de su pareja: la tarjeta en Inicio y el aviso opcional. */
    val loveNotes: Boolean = true,
    val loveNotesNotify: Boolean = true,
    val loveNotesHour: Int = 19,
    val loveNotesEveryDays: Int = 2,
    /** Recordatorios de bienestar encendidos (ids de WellnessKind). Vacio: apagados. */
    val wellness: List<String> = listOf("agua", "comer", "moverme", "respirar", "estres"),
    val wellnessStart: Int = 8,
    val wellnessEnd: Int = 20,
    val wellnessEveryHours: Int = 3,
    /** Espontaneo: horas, tipo y texto al azar dentro del horario. Si es false, horario fijo. */
    val wellnessRandom: Boolean = true,
    /** Ululette, la gatita, sentada en la esquina de Inicio. */
    val showMascot: Boolean = true,
) {
    fun tracks(module: String): Boolean = module in modules
    val contraceptionNextDate: LocalDate? get() = contraceptionNext?.let(LocalDate::parse)
    val pregnancyStartDate: LocalDate? get() = pregnancyStart?.let(LocalDate::parse)
    /** Embarazada según lo que ella anotó (hasta 44 semanas). */
    fun isPregnant(today: LocalDate): Boolean = tracks(HealthModules.PREGNANCY) &&
        pregnancyStartDate?.let { !today.isBefore(it) && java.time.temporal.ChronoUnit.DAYS.between(it, today) < 44 * 7 } == true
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
        /** 3: salud de la mujer (dolor de cabeza, sangrado, chequeos, anticonceptivo...). */
        const val CURRENT_VERSION = 3
    }
}
