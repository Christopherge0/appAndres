package com.petalo.ciclo.data.health

import java.time.Instant

/**
 * Lo último que Samsung Health (y el Galaxy Watch) dejó en Health Connect.
 * Cada dato es opcional: si el reloj no lo mide o no hay permiso, queda en null
 * y la pantalla simplemente no lo muestra.
 */
data class BodySummary(
    val stepsToday: Long? = null,
    val heartRate: Long? = null,
    val heartRateAt: Instant? = null,
    val restingHeartRate: Long? = null,
    val hrvMillis: Double? = null,
    val oxygenPercent: Double? = null,
    val respiratoryRate: Double? = null,
    val bodyTemperature: Double? = null,
    val skinTemperatureDelta: Double? = null,
    val weightKg: Double? = null,
    val sleepHours: Float? = null,
    val bpSystolic: Int? = null,
    val bpDiastolic: Int? = null,
    val bpAt: Instant? = null,
) {
    val isEmpty: Boolean
        get() = listOf(
            stepsToday, heartRate, restingHeartRate, hrvMillis, oxygenPercent,
            respiratoryRate, bodyTemperature, skinTemperatureDelta, weightKg, sleepHours, bpSystolic,
        ).all { it == null }
}
