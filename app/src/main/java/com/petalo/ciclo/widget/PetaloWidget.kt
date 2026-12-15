package com.petalo.ciclo.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.petalo.ciclo.PetaloApp
import com.petalo.ciclo.R
import com.petalo.ciclo.ui.MainActivity
import com.petalo.core.prediction.Prediction
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** Lo que muestra el widget. Si hay PIN, no muestra detalles del ciclo. */
private data class WidgetInfo(val prediction: Prediction?, val locked: Boolean)

/** Widget rosa para la pantalla de inicio del teléfono. */
class PetaloWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as PetaloApp).container
        val data = container.repository.data.filterNotNull().first()
        val info = WidgetInfo(
            prediction = container.predictor.predict(data, LocalDate.now()),
            locked = data.settings.hasPin,
        )
        provideContent { Content(context, info) }
    }

    @Composable
    private fun Content(context: Context, info: WidgetInfo) {
        val p = info.prediction
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(28.dp)
                .background(BLUSH)
                .padding(14.dp)
                .clickable(actionStartActivity<MainActivity>()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("🌸 " + context.getString(R.string.app_name), style = TextStyle(color = ColorProvider(PINK), fontWeight = FontWeight.Bold, fontSize = 14.sp))
            Spacer(GlanceModifier.height(6.dp))
            when {
                info.locked || p == null -> Text(
                    context.getString(if (p == null) R.string.widget_empty else R.string.widget_private),
                    style = TextStyle(color = ColorProvider(TEXT), fontSize = 13.sp, textAlign = TextAlign.Center),
                )
                else -> {
                    Text(
                        context.getString(R.string.cycle_day, p.cycleDay),
                        style = TextStyle(color = ColorProvider(TEXT), fontWeight = FontWeight.Bold, fontSize = 26.sp),
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = (p.cycleDay.toFloat() / p.ringLength).coerceIn(0f, 1f),
                        modifier = GlanceModifier.fillMaxWidth().height(8.dp),
                        color = ColorProvider(PINK),
                        backgroundColor = ColorProvider(COTTON),
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    Text(
                        headline(context, p),
                        style = TextStyle(color = ColorProvider(MUTED), fontSize = 13.sp, textAlign = TextAlign.Center),
                    )
                }
            }
        }
    }

    private fun headline(context: Context, p: Prediction): String = when {
        p.inPeriod -> context.getString(R.string.period_day, p.cycleDay)
        p.daysLate > 0 -> context.getString(R.string.late_days, p.daysLate)
        p.daysUntilNext == 0 -> context.getString(R.string.next_today)
        p.daysUntilNext == 1 -> context.getString(R.string.next_tomorrow)
        else -> context.getString(R.string.next_in_days, p.daysUntilNext)
    }

    companion object {
        private val PINK = Color(0xFFFF4FA3)
        private val BLUSH = Color(0xFFFFF0F7)
        private val COTTON = Color(0xFFFFD1E8)
        private val TEXT = Color(0xFF4A1238)
        private val MUTED = Color(0xFF8A4F72)

        /** Refresca todos los widgets (se llama cuando cambian los datos). */
        suspend fun refresh(context: Context) {
            runCatching { PetaloWidget().updateAll(context) }
        }
    }
}

class PetaloWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PetaloWidget()
}
