package com.petalo.ciclo.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.sin
import kotlin.random.Random

private class Particle(
    val x: Float,
    val speed: Float,
    val size: Float,
    val sway: Float,
    val phase: Float,
    val heart: Boolean,
    val alpha: Float,
    val start: Float,
)

/**
 * Fondo animado: corazones y destellos que caen despacio.
 * Si el teléfono tiene las animaciones apagadas, se quedan quietos.
 */
@Composable
fun FallingHearts(
    modifier: Modifier = Modifier,
    color: Color,
    count: Int = 18,
) {
    val animate = rememberAnimationsEnabled()
    val particles = remember {
        val rnd = Random(7)
        List(count) {
            Particle(
                x = rnd.nextFloat(),
                speed = 0.025f + rnd.nextFloat() * 0.04f,
                size = 10f + rnd.nextFloat() * 18f,
                sway = 8f + rnd.nextFloat() * 22f,
                phase = rnd.nextFloat() * 6.28f,
                heart = rnd.nextFloat() < 0.6f,
                alpha = 0.18f + rnd.nextFloat() * 0.3f,
                start = rnd.nextFloat(),
            )
        }
    }
    var time by remember { mutableLongStateOf(0L) }
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        val first = withFrameNanos { it }
        while (true) withFrameNanos { time = it - first }
    }
    Canvas(modifier) {
        val t = time / 1_000_000_000f
        particles.forEach { p ->
            val progress = (p.start + t * p.speed) % 1f
            val y = -40f + progress * (size.height + 80f)
            val x = p.x * size.width + sin(t + p.phase) * p.sway
            val c = Offset(x, y)
            val tint = color.copy(alpha = p.alpha)
            rotate(degrees = sin(t * 0.8f + p.phase) * 20f, pivot = c) {
                drawPath(if (p.heart) heartPath(c, p.size) else sparklePath(c, p.size), tint)
            }
        }
    }
}
