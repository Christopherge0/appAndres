package com.petalo.ciclo.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.BodyTemperatureRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.MenstruationPeriodRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SkinTemperatureRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.petalo.core.model.Period
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.reflect.KClass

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

    /**
     * Datos del cuerpo que el Galaxy Watch mide y Samsung Health pasa a Health Connect.
     * Son opcionales: se piden aparte y la app funciona igual sin ellos.
     */
    val bodyPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(RestingHeartRateRecord::class),
        HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
        HealthPermission.getReadPermission(OxygenSaturationRecord::class),
        HealthPermission.getReadPermission(RespiratoryRateRecord::class),
        HealthPermission.getReadPermission(BodyTemperatureRecord::class),
        HealthPermission.getReadPermission(SkinTemperatureRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getReadPermission(BloodPressureRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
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

    /** Permisos del cuerpo que ya concedió (puede ser solo una parte). */
    suspend fun grantedBodyPermissions(): Set<String> =
        if (!isAvailable()) emptySet()
        else runCatching { client().permissionController.getGrantedPermissions() intersect bodyPermissions }
            .getOrDefault(emptySet())

    /** Lee lo más reciente de cada dato. Cada lectura va por separado: si una falla, las demás siguen. */
    suspend fun readBody(): BodySummary {
        val granted = grantedBodyPermissions()
        fun can(type: KClass<out Record>) = HealthPermission.getReadPermission(type) in granted

        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        val startOfDay = LocalDate.now().atStartOfDay(zone).toInstant()

        val steps = if (can(StepsRecord::class)) runCatching {
            client().aggregate(
                AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), TimeRangeFilter.between(startOfDay, now)),
            )[StepsRecord.COUNT_TOTAL]
        }.getOrNull() else null

        val heart = if (can(HeartRateRecord::class)) runCatching {
            recent(HeartRateRecord::class, days = 2)
                .flatMap { it.samples }
                .maxByOrNull { it.time }
        }.getOrNull() else null

        val resting = if (can(RestingHeartRateRecord::class)) runCatching {
            recent(RestingHeartRateRecord::class).maxByOrNull { it.time }?.beatsPerMinute
        }.getOrNull() else null

        val hrv = if (can(HeartRateVariabilityRmssdRecord::class)) runCatching {
            recent(HeartRateVariabilityRmssdRecord::class).maxByOrNull { it.time }?.heartRateVariabilityMillis
        }.getOrNull() else null

        val oxygen = if (can(OxygenSaturationRecord::class)) runCatching {
            recent(OxygenSaturationRecord::class).maxByOrNull { it.time }?.percentage?.value
        }.getOrNull() else null

        val breathing = if (can(RespiratoryRateRecord::class)) runCatching {
            recent(RespiratoryRateRecord::class).maxByOrNull { it.time }?.rate
        }.getOrNull() else null

        val bodyTemp = if (can(BodyTemperatureRecord::class)) runCatching {
            recent(BodyTemperatureRecord::class).maxByOrNull { it.time }?.temperature?.inCelsius
        }.getOrNull() else null

        val skinDelta = if (can(SkinTemperatureRecord::class)) runCatching {
            recent(SkinTemperatureRecord::class)
                .flatMap { it.deltas }
                .maxByOrNull { it.time }
                ?.delta?.inCelsius
        }.getOrNull() else null

        val weight = if (can(WeightRecord::class)) runCatching {
            recent(WeightRecord::class, days = 60).maxByOrNull { it.time }?.weight?.inKilograms
        }.getOrNull() else null

        val sleep = if (can(SleepSessionRecord::class)) runCatching {
            recent(SleepSessionRecord::class, days = 2)
                .maxByOrNull { it.endTime }
                ?.let { (Duration.between(it.startTime, it.endTime).toMinutes() / 6L) / 10f }
        }.getOrNull() else null

        val pressure = if (can(BloodPressureRecord::class)) runCatching {
            recent(BloodPressureRecord::class, days = 30).maxByOrNull { it.time }
        }.getOrNull() else null

        return BodySummary(
            stepsToday = steps,
            heartRate = heart?.beatsPerMinute,
            heartRateAt = heart?.time,
            restingHeartRate = resting,
            hrvMillis = hrv,
            oxygenPercent = oxygen,
            respiratoryRate = breathing,
            bodyTemperature = bodyTemp,
            skinTemperatureDelta = skinDelta,
            weightKg = weight,
            sleepHours = sleep,
            bpSystolic = pressure?.systolic?.inMillimetersOfMercury?.toInt(),
            bpDiastolic = pressure?.diastolic?.inMillimetersOfMercury?.toInt(),
            bpAt = pressure?.time,
        )
    }

    /**
     * Última presión de cada día de los últimos [days] días, tomada del reloj o de un tensiómetro
     * que la guarde en Health Connect. Vacío si no hay permiso.
     */
    suspend fun readBloodPressure(days: Long = 30): Map<LocalDate, Pair<Int, Int>> {
        val permission = HealthPermission.getReadPermission(BloodPressureRecord::class)
        if (permission !in grantedBodyPermissions()) return emptyMap()
        val zone = ZoneId.systemDefault()
        return runCatching {
            recent(BloodPressureRecord::class, days)
                .groupBy { it.time.atZone(zone).toLocalDate() }
                .mapValues { (_, list) ->
                    val last = list.maxBy { it.time }
                    last.systolic.inMillimetersOfMercury.toInt() to last.diastolic.inMillimetersOfMercury.toInt()
                }
        }.getOrDefault(emptyMap())
    }

    private suspend fun <T : Record> recent(type: KClass<T>, days: Long = 7): List<T> {
        val end = Instant.now()
        val start = end.minus(Duration.ofDays(days))
        return client().readRecords(
            ReadRecordsRequest(type, TimeRangeFilter.between(start, end), ascendingOrder = false, pageSize = 200),
        ).records
    }
}
