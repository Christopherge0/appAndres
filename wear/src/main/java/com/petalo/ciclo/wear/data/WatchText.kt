package com.petalo.ciclo.wear.data

import android.content.Context
import com.petalo.ciclo.wear.R
import com.petalo.core.prediction.Prediction

/** Textos cortos compartidos por la app, el mosaico y la complicación. */
object WatchText {
    fun headline(context: Context, p: Prediction): String = when {
        p.inPeriod -> context.getString(R.string.period_day, p.cycleDay)
        p.daysLate > 0 -> context.getString(R.string.late, p.daysLate)
        p.daysUntilNext == 0 -> context.getString(R.string.next_today)
        p.daysUntilNext == 1 -> context.getString(R.string.next_tomorrow)
        else -> context.getString(R.string.next_in, p.daysUntilNext)
    }

    fun progress(p: Prediction): Float = (p.cycleDay.toFloat() / p.ringLength).coerceIn(0f, 1f)
}
