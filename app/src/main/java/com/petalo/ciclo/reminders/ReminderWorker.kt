package com.petalo.ciclo.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.petalo.ciclo.PetaloApp
import com.petalo.ciclo.R
import com.petalo.core.content.CareMessages
import com.petalo.core.health.Wellness
import com.petalo.core.health.WellnessKind
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random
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
            ReminderType.HEALTH -> {
                val lines = HealthReminders.linesFor(ctx, data, today, memory)
                if (lines.isNotEmpty()) notify.show(type, lines.joinToString("\n"), pin)
            }
            ReminderType.LOVE -> if (settings.loveNotes && settings.loveNotesNotify &&
                memory.due(type, today, settings.loveNotesEveryDays)
            ) {
                container.facade.loveNote(data, today)?.let { note ->
                    val text = if (note.from.isBlank()) note.text else "${note.text}\n— ${note.from}"
                    notify.show(type, text, pin)
                    memory.mark(type, today)
                }
            }
            ReminderType.WELLNESS -> {
                val hour = LocalTime.now().hour
                val inWindow = hour in settings.wellnessStart..settings.wellnessEnd.coerceAtLeast(settings.wellnessStart)
                if (inWindow && Wellness.enabledKinds(settings).isNotEmpty()) {
                    val last = memory.lastWellness()
                    val tip = Wellness.tipFor(settings, hour, Random.Default, last.first, last.second)
                    if (tip != null) {
                        notify.show(type, "${tip.text}\nFuente: ${tip.source}", pin)
                        memory.rememberWellness(tip.kind, tip.text)
                    }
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

    /** Para avisos que se mandan una sola vez por fecha (por ejemplo, un chequeo). */
    fun once(key: String, today: LocalDate, everyDays: Int): Boolean {
        val last = prefs.getString("una_vez_$key", null)?.let(LocalDate::parse)
        if (last != null && ChronoUnit.DAYS.between(last, today) < everyDays) return false
        prefs.edit().putString("una_vez_$key", today.toString()).apply()
        return true
    }
    fun rememberPhase(phase: String) = prefs.edit().putString("fase", phase).apply()

    /** Último recordatorio de bienestar, para no repetir el mismo tipo ni el mismo texto seguidos. */
    fun lastWellness(): Pair<WellnessKind?, String?> =
        WellnessKind.fromId(prefs.getString("bienestar_tipo", null).orEmpty()) to prefs.getString("bienestar_texto", null)

    fun rememberWellness(kind: WellnessKind, text: String) =
        prefs.edit().putString("bienestar_tipo", kind.id).putString("bienestar_texto", text).apply()

    /** Para pedir el permiso de notificaciones una sola vez. */
    var askedPermission: Boolean
        get() = prefs.getBoolean("permiso_pedido", false)
        set(value) = prefs.edit().putBoolean("permiso_pedido", value).apply()
}
