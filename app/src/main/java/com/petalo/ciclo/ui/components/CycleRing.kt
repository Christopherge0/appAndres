package com.petalo.ciclo.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Anillo del ciclo: cada día es un segmento con el color de su fase.
 * Al aparecer se dibuja con un barrido y el día de hoy late suavemente.
 */
@Composable
fun CycleRing(
    dayColors: List<Color>,
    todayIndex: Int,
    trackColor: Color,
    markerColor: Color,
    description: String,
    modifier: Modifier = Modifier,
    diameter: Dp = 260.dp,
    stroke: Dp = 22.dp,
    content: @Composable () -> Unit,
) {
    val animate = rememberAnimationsEnabled()
    val sweep = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(dayColors.size, todayIndex) {
        if (animate) {
            sweep.snapTo(0f)
            sweep.animateTo(1f, tween(1400, easing = FastOutSlowInEasing))
        }
    }
    val pulse = rememberInfiniteTransition(label = "latido")
    val scale = if (animate) {
        pulse.animateFloat(
            initialValue = 1f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "escala",
        ).value
    } else 1f

    Box(
        modifier
            .size(diameter)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val strokePx = stroke.toPx()
            val inset = strokePx / 2 + 10.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            drawArc(trackColor, 0f, 360f, false, topLeft, arcSize, style = Stroke(strokePx))

            val n = dayColors.size.coerceAtLeast(1)
            val per = 360f / n
            val visible = (n * sweep.value)
            dayColors.forEachIndexed { i, color ->
                if (i >= visible) return@forEachIndexed
                val fraction = (visible - i).coerceAtMost(1f)
                drawArc(
                    color = color,
                    startAngle = -90f + i * per + 1f,
                    sweepAngle = (per - 2f).coerceAtLeast(0.5f) * fraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(strokePx, cap = StrokeCap.Butt),
                )
            }

            if (todayIndex in 0 until n && sweep.value > todayIndex / n.toFloat()) {
                val angle = Math.toRadians((-90f + (todayIndex + 0.5f) * per).toDouble())
                val radius = arcSize.width / 2
                val c = Offset(
                    center.x + (radius * cos(angle)).toFloat(),
                    center.y + (radius * sin(angle)).toFloat(),
                )
                drawCircle(Color.White, strokePx * 0.62f * scale, c)
                drawPath(heartPath(c, strokePx * 0.75f * scale), markerColor)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) { content() }
    }
}

@Composable
fun RingCenterText(top: String, big: String, bottom: String) {
    Text(top, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(big, style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
    Text(
        bottom,
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface,
    )
}
