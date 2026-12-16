package com.petalo.ciclo.reminders

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.petalo.core.health.Wellness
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

    /** Los tipos que tienen su propio trabajo diario (el apoyo viaja con la frase de ánimo). */
    private val scheduled = listOf(
        ReminderType.PERIOD, ReminderType.PILL, ReminderType.LOG, ReminderType.CHEER, ReminderType.PHASE,
        ReminderType.HEALTH, ReminderType.LOVE, ReminderType.WELLNESS,
    )

    fun sync(settings: Settings) {
        scheduled.forEach { toggle(it, enabled(it, settings), delayFor(it, settings)) }
    }

    /** Vuelve a programar un recordatorio para su próxima hora (lo llama el worker). */
    fun scheduleNext(type: ReminderType, settings: Settings) =
        toggle(type, enabled(type, settings), delayFor(type, settings), ExistingWorkPolicy.APPEND_OR_REPLACE)

    private fun enabled(type: ReminderType, s: Settings) = when (type) {
        ReminderType.PERIOD -> s.remindPeriod
        ReminderType.PILL -> s.remindPill
        ReminderType.LOG -> s.remindLog
        ReminderType.CHEER, ReminderType.SUPPORT -> s.cheerDaily || s.moodSupport
        ReminderType.PHASE -> s.phaseTips
        ReminderType.HEALTH -> s.remindContraception || s.remindCheckups || s.remindBreastCheck
        ReminderType.LOVE -> s.loveNotes && s.loveNotesNotify
        ReminderType.WELLNESS -> Wellness.enabledKinds(s).isNotEmpty()
    }

    /** Los recordatorios de bienestar llevan su propia hora (espontánea o fija); el resto es diario. */
    private fun delayFor(type: ReminderType, s: Settings): Duration {
        if (type == ReminderType.WELLNESS) {
            val now = LocalDateTime.now()
            val next = Wellness.nextRun(s, now) ?: now.plusDays(1)
            return Duration.between(now, next).coerceAtLeast(Duration.ofMinutes(1))
        }
        return delayUntil(timeOf(type, s))
    }

    private fun timeOf(type: ReminderType, s: Settings): LocalTime = when (type) {
        ReminderType.PERIOD, ReminderType.PHASE, ReminderType.HEALTH -> LocalTime.of(PERIOD_HOUR, 0)
        ReminderType.LOVE -> LocalTime.of(s.loveNotesHour.coerceIn(0, 23), 0)
        ReminderType.PILL -> LocalTime.of(s.pillHour, s.pillMinute)
        ReminderType.LOG -> LocalTime.of(s.logHour, s.logMinute)
        ReminderType.CHEER, ReminderType.SUPPORT -> LocalTime.of(s.cheerHour, 0)
        ReminderType.WELLNESS -> LocalTime.of(s.wellnessStart.coerceIn(0, 23), 0)
    }

    fun cancelAll() = ReminderType.entries.forEach { work.cancelUniqueWork(nameOf(it)) }

    private fun toggle(
        type: ReminderType,
        enabled: Boolean,
        delay: Duration,
        policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE,
    ) {
        if (!enabled) {
            work.cancelUniqueWork(nameOf(type))
            return
        }
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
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
