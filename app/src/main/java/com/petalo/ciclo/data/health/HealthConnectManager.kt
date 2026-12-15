package com.petalo.ciclo.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.MenstruationPeriodRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.petalo.core.model.Period
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId

/**
 * Gestor de Health Connect. Samsung Health (y el Galaxy Watch) comparten ahí
 * el sueño medido; Pétalo lo lee y escribe las fechas de las reglas.
 * Todo queda en el teléfono: Health Connect es local.
 */
class HealthConnectManager(private val context: Context) {

    val permissions: Set<String> = setOf(
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getWritePermission(MenstruationPeriodRecord::class),
    )

    fun isAvailable(): Boolean =
        HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE

    fun permissionContract() = PermissionController.createRequestPermissionResultContract()

    private fun client() = HealthConnectClient.getOrCreate(context)

    suspend fun hasPermissions(): Boolean = isAvailable() &&
        runCatching { client().permissionController.getGrantedPermissions().containsAll(permissions) }
            .getOrDefault(false)

    /** Horas de sueño por día (el día en que despertó) de los últimos [days] días. */
    suspend fun readSleep(days: Long = 30): Map<LocalDate, Float> {
        val zone = ZoneId.systemDefault()
        val end = LocalDate.now().plusDays(1).atStartOfDay(zone).toInstant()
        val start = LocalDate.now().minusDays(days).atStartOfDay(zone).toInstant()
        val response = client().readRecords(
            ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.between(start, end)),
        )
        return response.records
            .groupBy { it.endTime.atZone(zone).toLocalDate() }
            .mapValues { (_, list) ->
                val minutes = list.sumOf { Duration.between(it.startTime, it.endTime).toMinutes() }
                (minutes / 6L) / 10f
            }
    }

    /** Escribe (o actualiza) cada regla con fecha de fin. Devuelve cuántas escribió. */
    suspend fun writePeriods(periods: List<Period>): Int {
        val zone = ZoneId.systemDefault()
        val records = periods.filter { it.end != null }.map { p ->
            val startTime = p.startDate.atStartOfDay(zone)
            val endTime = p.endDate!!.plusDays(1).atStartOfDay(zone)
            MenstruationPeriodRecord(
                startTime = startTime.toInstant(),
                startZoneOffset = startTime.offset,
                endTime = endTime.toInstant(),
                endZoneOffset = endTime.offset,
                metadata = Metadata(clientRecordId = "petalo-${p.start}"),
            )
        }
        if (records.isNotEmpty()) client().insertRecords(records)
        return records.size
    }
}
