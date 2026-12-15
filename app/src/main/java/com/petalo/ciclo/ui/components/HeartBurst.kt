package com.petalo.ciclo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lluvia de corazones y destellos que salen disparados desde el centro.
 * Se dispara cada vez que [trigger] cambia (y es mayor que 0).
 */
@Composable
fun HeartBurst(trigger: Int, colors: List<Color>, modifier: Modifier = Modifier) {
    val enabled = rememberAnimationsEnabled()
    val progress = remember { Animatable(1f) }
    val pieces = remember(trigger) {
        val rnd = Random(trigger * 31 + 7)
        List(22) {
            Piece(
                angle = rnd.nextFloat() * 2f * Math.PI.toFloat(),
                distance = 0.25f + rnd.nextFloat() * 0.35f,
                size = 18f + rnd.nextFloat() * 26f,
                spin = -120f + rnd.nextFloat() * 240f,
                color = colors[it % colors.size],
                sparkle = it % 4 == 0,
            )
        }
    }
    LaunchedEffect(trigger) {
        if (trigger > 0 && enabled) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1300, easing = FastOutSlowInEasing))
        }
    }
    Canvas(modifier) {
        val p = progress.value
        if (p >= 1f) return@Canvas
        val center = Offset(size.width / 2f, size.height * 0.33f)
        val reach = minOf(size.width, size.height)
        pieces.forEach { piece ->
            val d = piece.distance * reach * p
            // Un poquito de gravedad para que caigan al final.
            val pos = center + Offset(cos(piece.angle) * d, sin(piece.angle) * d + 220f * p * p)
            val alpha = (1f - p).coerceIn(0f, 1f)
            val s = piece.size * (0.6f + 0.6f * (1f - p))
            rotate(piece.spin * p, pos) {
                drawPath(
                    if (piece.sparkle) sparklePath(pos, s) else heartPath(pos, s),
                    piece.color.copy(alpha = alpha),
                )
            }
        }
    }
}

private data class Piece(
    val angle: Float,
    val distance: Float,
    val size: Float,
    val spin: Float,
    val color: Color,
    val sparkle: Boolean,
)
