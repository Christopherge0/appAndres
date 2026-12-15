package com.petalo.ciclo.wear.complication

import android.app.PendingIntent
import android.content.Intent
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.petalo.ciclo.wear.data.WatchText
import com.petalo.ciclo.wear.ui.WearMainActivity
import com.petalo.ciclo.wear.watchRepository

/** Muestra el día del ciclo dentro de cualquier esfera compatible. */
class PetaloComplicationService : SuspendingComplicationDataSourceService() {

    override fun getPreviewData(type: ComplicationType): ComplicationData? = build(type, 12, 28, "Regla en 16 días")

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        val p = watchRepository.predict() ?: return build(request.complicationType, 0, 28, "Abre Pétalo")
        return build(request.complicationType, p.cycleDay, p.ringLength, WatchText.headline(this, p))
    }

    private fun build(type: ComplicationType, day: Int, length: Int, description: String): ComplicationData? {
        val text = PlainComplicationText.Builder(if (day > 0) "D$day" else "♥").build()
        val desc = PlainComplicationText.Builder(description).build()
        val tap = PendingIntent.getActivity(
            this, 0, Intent(this, WearMainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(text, desc)
                .setTitle(PlainComplicationText.Builder("ciclo").build())
                .setTapAction(tap)
                .build()
            ComplicationType.RANGED_VALUE -> RangedValueComplicationData.Builder(
                value = day.toFloat().coerceIn(0f, length.toFloat()),
                min = 0f,
                max = length.toFloat(),
                contentDescription = desc,
            )
                .setText(text)
                .setTapAction(tap)
                .build()
            else -> null
        }
    }
}
