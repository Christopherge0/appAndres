package com.petalo.ciclo.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.petalo.ciclo.R
import com.petalo.ciclo.ui.MainActivity

/**
 * Tipos de recordatorio que puede crear la fábrica.
 * [personal]: habla del ciclo o del ánimo; con PIN no se ve en la pantalla bloqueada.
 * [alwaysSecret]: no se ve en la pantalla bloqueada aunque no haya PIN.
 */
enum class ReminderType(val id: Int, val personal: Boolean, val alwaysSecret: Boolean = false) {
    PERIOD(1, true),
    PILL(2, true),
    LOG(3, true),
    CHEER(4, false),
    PHASE(5, true),
    SUPPORT(6, true),
    /** Método anticonceptivo, chequeos y autoexamen: nunca en la pantalla bloqueada. */
    HEALTH(7, true, alwaysSecret = true),
    /** Mensajes especiales de su pareja: nunca en la pantalla bloqueada. */
    LOVE(8, true, alwaysSecret = true),
    /** Agua, comida, moverse, respirar y pausas: no dice nada sensible. */
    WELLNESS(9, false),
}

/**
 * Patrón Factory: crea las notificaciones. Los textos son discretos y en la
 * pantalla de bloqueo solo se ve "Pétalo".
 */
class NotificationFactory(private val context: Context) {

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.channel_description)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    fun canNotify(): Boolean {
        val granted = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /**
     * Muestra un aviso. [openLog] abre directo el Diario. Si ella tiene PIN, los avisos
     * personales no aparecen en la pantalla bloqueada (solo al desbloquear).
     */
    fun show(type: ReminderType, text: String, hasPin: Boolean = false, openLog: Boolean = false) {
        if (!canNotify()) return
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(MainActivity.EXTRA_OPEN_LOG, openLog)
        val pending = PendingIntent.getActivity(
            context, type.id, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val title = context.getString(R.string.notif_title)
        val publicVersion = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_heart)
            .setContentTitle(title)
            .build()
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_heart)
            .setColor(ContextCompat.getColor(context, R.color.petalo_pink))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setVisibility(
                if (type.alwaysSecret || (hasPin && type.personal)) NotificationCompat.VISIBILITY_SECRET
                else NotificationCompat.VISIBILITY_PRIVATE,
            )
            .setPublicVersion(publicVersion)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(type.id, notification)
        } catch (_: SecurityException) {
            // Sin permiso de notificaciones: no se muestra nada.
        }
    }

    companion object {
        const val CHANNEL_ID = "recordatorios"
    }
}
