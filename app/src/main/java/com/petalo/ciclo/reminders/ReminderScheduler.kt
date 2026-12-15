package com.petalo.ciclo.reminders

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.petalo.core.model.Settings
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * Gestor de recordatorios con WorkManager. Cada recordatorio es un trabajo
 * de una sola vez que, al terminar, se vuelve a programar para el día siguiente.
 */
class ReminderScheduler(context: Context) {
    private val work = WorkManager.getInstance(context)

    fun sync(settings: Settings) {
        toggle(ReminderType.PERIOD, settings.remindPeriod, LocalTime.of(PERIOD_HOUR, 0))
        toggle(ReminderType.PILL, settings.remindPill, LocalTime.of(settings.pillHour, settings.pillMinute))
        toggle(ReminderType.LOG, settings.remindLog, LocalTime.of(settings.logHour, settings.logMinute))
    }

    /** Vuelve a programar un recordatorio para su próxima hora (lo llama el worker). */
    fun scheduleNext(type: ReminderType, settings: Settings) = when (type) {
        ReminderType.PERIOD -> toggle(type, settings.remindPeriod, LocalTime.of(PERIOD_HOUR, 0), ExistingWorkPolicy.APPEND_OR_REPLACE)
        ReminderType.PILL -> toggle(type, settings.remindPill, LocalTime.of(settings.pillHour, settings.pillMinute), ExistingWorkPolicy.APPEND_OR_REPLACE)
        ReminderType.LOG -> toggle(type, settings.remindLog, LocalTime.of(settings.logHour, settings.logMinute), ExistingWorkPolicy.APPEND_OR_REPLACE)
    }

    fun cancelAll() = ReminderType.entries.forEach { work.cancelUniqueWork(nameOf(it)) }

    private fun toggle(
        type: ReminderType,
        enabled: Boolean,
        at: LocalTime,
        policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE,
    ) {
        if (!enabled) {
            work.cancelUniqueWork(nameOf(type))
            return
        }
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayUntil(at).toMillis(), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ReminderWorker.KEY_TYPE to type.name))
            .addTag(TAG)
            .build()
        work.enqueueUniqueWork(nameOf(type), policy, request)
    }

    private fun delayUntil(at: LocalTime): Duration {
        val now = LocalDateTime.now()
        var target = now.toLocalDate().atTime(at)
        if (!target.isAfter(now.plusSeconds(30))) target = target.plusDays(1)
        return Duration.between(now, target)
    }

    private fun nameOf(type: ReminderType) = "recordatorio-${type.name.lowercase()}"

    private companion object {
        const val TAG = "petalo-recordatorios"
        const val PERIOD_HOUR = 9
    }
}
