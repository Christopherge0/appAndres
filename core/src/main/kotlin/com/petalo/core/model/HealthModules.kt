package com.petalo.core.model

/** Una parte de la salud que ella puede encender para seguirla. */
data class HealthModule(val id: String, val label: String, val emoji: String, val description: String)

/**
 * Lo básico (regla, dolor, ánimo, síntomas) siempre está. Lo demás se enciende solo si ella
 * quiere, para que el Diario no se llene de cosas que no usa.
 */
object HealthModules {
    const val HEADACHE = "cabeza"
    const val BLEEDING = "sangrado"
    const val PELVIC = "pelvico"
    const val INTIMATE = "intima"
    const val MEDS = "medicinas"
    const val SKIN = "piel"
    const val PERI = "peri"
    const val CHECKUPS = "chequeos"
    const val FERTILITY = "fertilidad"
    const val PREGNANCY = "embarazo"

    val DEFAULTS = listOf(HEADACHE, BLEEDING)

    val all: List<HealthModule> = listOf(
        HealthModule(HEADACHE, "Dolor de cabeza y migraña", "🤕", "Qué tan fuerte, si hubo aura y qué lo pudo provocar. Te muestra si llega con la regla."),
        HealthModule(BLEEDING, "Cómo es mi sangrado", "🩸", "Coágulos, si empapas rápido o si hubo manchado entre reglas."),
        HealthModule(PELVIC, "Dolor pélvico", "🌀", "Dónde duele: vientre, espalda, al orinar, al ir al baño o en la intimidad."),
        HealthModule(INTIMATE, "Flujo y salud íntima", "🌼", "Cómo es tu flujo y molestias como ardor o picazón."),
        HealthModule(MEDS, "Medicinas y anticonceptivo", "💊", "Qué tomaste cada día y avisos para cambiar tu método."),
        HealthModule(SKIN, "Piel, vello y peso", "✨", "Acné, vello nuevo, caída de cabello y antojos, útil si tienes o sospechas SOP."),
        HealthModule(PERI, "Perimenopausia", "🌙", "Sofocos, sudores de noche, resequedad y cambios del ciclo."),
        HealthModule(FERTILITY, "Buscando embarazo", "🍼", "Pruebas de ovulación y tus días fértiles bien a la vista."),
        HealthModule(PREGNANCY, "Embarazo y posparto", "🤰", "Semanas de embarazo, fecha probable de parto y señales para consultar."),
        HealthModule(CHECKUPS, "Chequeos y senos", "🎀", "Recordatorios de tus citas y de conocer tus senos cada mes."),
    )

    fun byId(id: String): HealthModule? = all.firstOrNull { it.id == id }
}
