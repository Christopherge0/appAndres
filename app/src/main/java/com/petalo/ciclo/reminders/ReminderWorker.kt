package com.petalo.ciclo.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.petalo.ciclo.PetaloApp
import com.petalo.ciclo.R
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** Decide si hoy toca avisar y vuelve a programarse para mañana. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val type = runCatching { ReminderType.valueOf(inputData.getString(KEY_TYPE).orEmpty()) }
            .getOrNull() ?: return Result.success()
        val container = (applicationContext as PetaloApp).container
        val data = container.repository.data.filterNotNull().first()
        val settings = data.settings
        val ctx = applicationContext

        when (type) {
            ReminderType.PERIOD -> if (settings.remindPeriod) {
                val prediction = container.predictor.predict(data, LocalDate.now())
                if (prediction != null && !prediction.inPeriod && prediction.daysLate == 0) {
                    val days = prediction.daysUntilNext
                    when (days) {
                        settings.remindPeriodDaysBefore ->
                            container.notifications.show(type, ctx.getString(R.string.notif_period_days, days))
                        0 -> container.notifications.show(type, ctx.getString(R.string.notif_period_today))
                    }
                }
            }
            ReminderType.PILL -> if (settings.remindPill && !data.logFor(LocalDate.now()).pillTaken) {
                container.notifications.show(type, ctx.getString(R.string.notif_pill))
            }
            ReminderType.LOG -> if (settings.remindLog && data.logFor(LocalDate.now()).isEmpty) {
                container.notifications.show(type, ctx.getString(R.string.notif_log))
            }
        }
        container.reminders.scheduleNext(type, settings)
        return Result.success()
    }

    companion object {
        const val KEY_TYPE = "tipo"
    }
}
