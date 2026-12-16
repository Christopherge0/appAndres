package com.petalo.core.health

import com.petalo.core.util.Dates
import java.time.LocalDate

data class PregnancyInfo(val weeks: Int, val days: Int, val dueDate: LocalDate, val trimester: Int)

/** Cuenta semanas desde la última regla, como lo hace el control prenatal (regla de Naegele: 280 días). */
object Pregnancy {
    fun info(lastPeriod: LocalDate, today: LocalDate): PregnancyInfo {
        val total = Dates.daysBetween(lastPeriod, today).toInt().coerceAtLeast(0)
        val weeks = total / 7
        return PregnancyInfo(
            weeks = weeks,
            days = total % 7,
            dueDate = lastPeriod.plusDays(280),
            trimester = when {
                weeks < 14 -> 1
                weeks < 28 -> 2
                else -> 3
            },
        )
    }

    /** Fuentes de las señales y del conteo de semanas. */
    val refs: List<Reference> = listOf(References.NHS_PREG_URGENT, References.WHO_ANC)

    /** Señales del NHS para llamar a su matrona, médico o ir a emergencias durante el embarazo. */
    val urgentSigns: List<String> = listOf(
        "Sangrado vaginal.",
        "Dolor de cabeza fuerte que no se quita, cambios en la vista o hinchazón repentina de cara, manos o pies.",
        "Dolor fuerte en el vientre.",
        "Fiebre o picazón fuerte en todo el cuerpo.",
        "El bebé se mueve menos de lo normal.",
        "Pérdida de líquido por la vagina.",
    )
}
