package com.petalo.ciclo.reminders

import android.content.Context
import com.petalo.ciclo.R
import com.petalo.core.model.AppData
import com.petalo.core.model.Catalog
import com.petalo.core.model.HealthModules
import com.petalo.core.util.Dates
import java.time.LocalDate

/**
 * Decide los recordatorios de salud del día: cambio del método, chequeos y autoexamen de senos.
 * Los textos son discretos y la notificación nunca se ve en la pantalla bloqueada.
 */
object HealthReminders {
    private val contraceptionDays = setOf(3L, 1L, 0L)

    fun linesFor(context: Context, data: AppData, today: LocalDate, memory: NotificationMemory): List<String> = buildList {
        val s = data.settings
        val next = s.contraceptionNextDate
        if (s.remindContraception && s.contraception in Catalog.withChangeDate && next != null) {
            val days = Dates.daysBetween(today, next)
            if (days in contraceptionDays) {
                add(
                    if (days == 0L) context.getString(R.string.notif_contraception_today)
                    else context.getString(R.string.notif_contraception_days, days.toInt()),
                )
            }
        }
        if (s.remindCheckups && s.tracks(HealthModules.CHECKUPS)) {
            s.checkups.forEach { checkup ->
                val due = checkup.nextDate ?: return@forEach
                if (!due.isAfter(today) && memory.once("chequeo_${checkup.id}", today, 30)) {
                    add(context.getString(R.string.notif_checkup, checkup.label))
                }
            }
        }
        if (s.remindBreastCheck && s.tracks(HealthModules.CHECKUPS)) {
            val lastStart = data.sortedPeriods.lastOrNull()?.startDate
            val day = if (lastStart != null && Dates.daysBetween(lastStart, today) < 40) Dates.daysBetween(lastStart, today) == 7L
            else today.dayOfMonth == 1
            if (day && memory.once("senos", today, 20)) add(context.getString(R.string.notif_breast))
        }
    }
}
