package com.petalo.core.health

/** Qué tan pronto conviene hacer algo. */
enum class SignalLevel {
    /** Un dato útil, sin apuro. */
    INFO,
    /** Vale la pena contárselo a su médico en una cita. */
    CONSULT,
    /** Conviene buscar atención hoy mismo. */
    URGENT,
}

/**
 * Algo que la app notó en sus registros. No es un diagnóstico: solo le dice qué vio
 * y qué recomiendan las guías de salud, para que ella decida con su médico.
 */
data class HealthSignal(
    val id: String,
    val level: SignalLevel,
    val emoji: String,
    val title: String,
    val body: String,
    /** De dónde sale la recomendación. Vacía si es un recordatorio que ella misma configuró. */
    val refs: List<Reference> = emptyList(),
) {
    val source: String get() = References.short(refs)
}
