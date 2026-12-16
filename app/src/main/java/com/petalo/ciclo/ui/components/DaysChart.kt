package com.petalo.ciclo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petalo.core.report.DayPoint

/**
 * Grafica de los ultimos dias: un punto arriba para la regla, una barra para el dolor y otra
 * para el dolor de cabeza (escala 0 a 3). Debajo van el animo y el numero del dia.
 * Funciona con un solo dia anotado.
 */
@Composable
fun DaysChart(
    days: List<DayPoint>,
    showHeadache: Boolean,
    description: String,
    modifier: Modifier = Modifier,
) {
    val animate = rememberAnimationsEnabled()
    val grow = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(days) { if (animate) { grow.snapTo(0f); grow.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) } }
    val pain = MaterialTheme.colorScheme.primary
    val headache = MaterialTheme.colorScheme.tertiary
    val period = MaterialTheme.colorScheme.error
    val empty = MaterialTheme.colorScheme.outlineVariant

    Column(modifier.semantics { contentDescription = description }) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(110.dp),
        ) {
            if (days.isEmpty()) return@Canvas
            val slot = size.width / days.size
            val top = 16.dp.toPx()
            val chartH = size.height - top
            val barW = slot * if (showHeadache) 0.3f else 0.5f
            days.forEachIndexed { i, d ->
                val center = i * slot + slot / 2
                if (d.inPeriod || d.flow > 0) {
                    val r = (3 + d.flow.coerceAtMost(4)).dp.toPx() * 0.8f
                    drawCircle(period, radius = r, center = Offset(center, top / 2))
                }
                if (!d.logged) {
                    drawCircle(empty, radius = 2.dp.toPx(), center = Offset(center, size.height - 3.dp.toPx()))
                    return@forEachIndexed
                }
                val painH = chartH * (d.pain / 3f) * grow.value
                val headH = chartH * (d.headache / 3f) * grow.value
                val minH = 3.dp.toPx()
                val painLeft = if (showHeadache) center - barW else center - barW / 2
                drawRoundRect(
                    color = if (d.pain > 0) pain else empty,
                    topLeft = Offset(painLeft, size.height - painH.coerceAtLeast(minH)),
                    size = Size(barW, painH.coerceAtLeast(minH)),
                    cornerRadius = CornerRadius(barW / 2),
                )
                if (showHeadache) {
                    drawRoundRect(
                        color = if (d.headache > 0) headache else empty,
                        topLeft = Offset(center, size.height - headH.coerceAtLeast(minH)),
                        size = Size(barW, headH.coerceAtLeast(minH)),
                        cornerRadius = CornerRadius(barW / 2),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            days.forEach { d ->
                Text(
                    d.moodEmoji ?: " ",
                    Modifier.weight(1f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            days.forEach { d ->
                Text(
                    d.date.dayOfMonth.toString(),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
