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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.petalo.core.health.BpPoint

/**
 * Presión por lectura: una línea para la alta y otra para la baja, con líneas punteadas en
 * 120 y 80 (límite de lo normal). Con una sola lectura muestra los dos puntos.
 */
@Composable
fun PressureChart(points: List<BpPoint>, description: String, modifier: Modifier = Modifier) {
    val animate = rememberAnimationsEnabled()
    val grow = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(points) { if (animate) { grow.snapTo(0f); grow.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) } }
    val high = MaterialTheme.colorScheme.primary
    val low = MaterialTheme.colorScheme.tertiary
    val guide = MaterialTheme.colorScheme.onSurfaceVariant

    val top = maxOf(150, (points.maxOfOrNull { it.systolic } ?: 0) + 10)
    val bottom = minOf(50, (points.minOfOrNull { it.diastolic } ?: 100) - 10)

    Column(modifier.semantics { contentDescription = description }) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(160.dp),
        ) {
            fun y(value: Int) = size.height * (1f - (value - bottom) / (top - bottom).toFloat())
            listOf(120, 80).forEach { mark ->
                drawLine(
                    guide.copy(alpha = 0.5f), Offset(0f, y(mark)), Offset(size.width, y(mark)), 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
                )
            }
            if (points.isEmpty()) return@Canvas
            val slot = size.width / points.size
            fun x(i: Int) = i * slot + slot / 2
            val visible = (points.size * grow.value).toInt().coerceIn(1, points.size)
            for (i in 0 until visible) {
                val p = points[i]
                if (i > 0) {
                    val prev = points[i - 1]
                    drawLine(high, Offset(x(i - 1), y(prev.systolic)), Offset(x(i), y(p.systolic)), 5f)
                    drawLine(low, Offset(x(i - 1), y(prev.diastolic)), Offset(x(i), y(p.diastolic)), 5f)
                }
                drawCircle(high, 9f, Offset(x(i), y(p.systolic)))
                drawCircle(low, 9f, Offset(x(i), y(p.diastolic)))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            points.forEachIndexed { i, p ->
                val show = points.size <= 7 || i % 2 == points.lastIndex % 2
                Text(
                    if (show) "${p.systolic}/${p.diastolic}\n${p.date.dayOfMonth}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
