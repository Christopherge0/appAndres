package com.petalo.ciclo.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.petalo.ciclo.PetaloApp
import com.petalo.ciclo.R
import com.petalo.core.content.CareMessages
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Decide si hoy toca avisar y vuelve a programarse para mañana. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val type = runCatching { ReminderType.valueOf(inputData.getString(KEY_TYPE).orEmpty()) }
            .getOrNull() ?: return Result.success()
        val container = (applicationContext as PetaloApp).container
        val data = container.repository.data.filterNotNull().first()
        val settings = data.settings
        val ctx = applicationContext
        val today = LocalDate.now()
        val memory = NotificationMemory(ctx)
        val pin = settings.hasPin
        val seed = today.dayOfYear + today.year
        val notify = container.notifications

        when (type) {
            ReminderType.PERIOD -> if (settings.remindPeriod) {
                val prediction = container.predictor.predict(data, today)
                if (prediction != null && !prediction.inPeriod && prediction.daysLate == 0) {
                    when (prediction.daysUntilNext) {
                        settings.remindPeriodDaysBefore ->
                            notify.show(type, ctx.getString(R.string.notif_period_days, prediction.daysUntilNext), pin)
                        0 -> notify.show(type, ctx.getString(R.string.notif_period_today), pin)
                    }
                }
            }
            ReminderType.PILL -> if (settings.remindPill && !data.logFor(today).pillTaken) {
                notify.show(type, ctx.getString(R.string.notif_pill), pin)
            }
            ReminderType.LOG -> if (settings.remindLog && data.logFor(today).mood == null &&
                memory.due(type, today, settings.logEveryDays)
            ) {
                notify.show(type, ctx.getString(R.string.notif_log), pin, openLog = true)
                memory.mark(type, today)
            }
            ReminderType.PHASE -> if (settings.phaseTips) {
                val phase = container.predictor.predict(data, today)?.phase
                if (phase != null && (settings.phaseTipsDaily || memory.lastPhase() != phase.name)) {
                    notify.show(type, CareMessages.phaseNudge(phase, seed, settings.showFertility), pin)
                    memory.rememberPhase(phase.name)
                }
            }
            ReminderType.CHEER, ReminderType.SUPPORT -> {
                val low = settings.moodSupport && CareMessages.recentlyLow(data, today)
                if (low) {
                    // Apoyo con cariño; si lleva varios días bajita, la invita a hablar con alguien.
                    val streak = CareMessages.lowMoodStreak(data, today)
                    val text = if (CareMessages.shouldReachOut(streak)) CareMessages.REACH_OUT else CareMessages.support(seed)
                    notify.show(ReminderType.SUPPORT, text, pin, openLog = true)
                    memory.mark(ReminderType.CHEER, today)
                } else if (settings.cheerDaily && memory.due(ReminderType.CHEER, today, settings.cheerEveryDays)) {
                    val phase = container.predictor.predict(data, today)?.phase
                    notify.show(ReminderType.CHEER, CareMessages.cheer(phase, seed), pin)
                    memory.mark(ReminderType.CHEER, today)
                }
            }
        }
        container.reminders.scheduleNext(type, settings)
        return Result.success()
    }

    companion object {
        const val KEY_TYPE = "tipo"
    }
}

/** Recuerda cuándo se mandó cada aviso, para respetar la frecuencia que ella eligió. */
class NotificationMemory(context: Context) {
    private val prefs = context.getSharedPreferences("petalo_avisos", Context.MODE_PRIVATE)

    fun due(type: ReminderType, today: LocalDate, everyDays: Int): Boolean {
        val last = prefs.getString("ultimo_${type.name}", null)?.let(LocalDate::parse) ?: return true
        return ChronoUnit.DAYS.between(last, today) >= everyDays.coerceAtLeast(1)
    }

    fun mark(type: ReminderType, today: LocalDate) =
        prefs.edit().putString("ultimo_${type.name}", today.toString()).apply()

    fun lastPhase(): String? = prefs.getString("fase", null)
    fun rememberPhase(phase: String) = prefs.edit().putString("fase", phase).apply()

    /** Para pedir el permiso de notificaciones una sola vez. */
    var askedPermission: Boolean
        get() = prefs.getBoolean("permiso_pedido", false)
        set(value) = prefs.edit().putBoolean("permiso_pedido", value).apply()
}
