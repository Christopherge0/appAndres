package com.petalo.ciclo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import kotlinx.coroutines.delay

/**
 * Entrada con rebote: el elemento sube, crece y aparece suavecito la primera vez
 * que se dibuja. [order] escalona varios elementos seguidos.
 */
fun Modifier.popIn(order: Int = 0): Modifier = composed {
    val enabled = rememberAnimationsEnabled()
    val progress = remember { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (enabled) {
            delay(order * 70L)
            progress.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow))
        }
    }
    graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * 60f
        scaleX = 0.92f + 0.08f * p
        scaleY = 0.92f + 0.08f * p
    }
}

/** Se encoge un poquito al tocarlo y rebota al soltar, como una gomita. */
fun Modifier.bouncyPress(interaction: MutableInteractionSource): Modifier = composed {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.93f else 1f,
        spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium),
        label = "gomita",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Respira despacito: crece y se encoge un poco, sin parar. */
fun Modifier.breathing(amount: Float = 0.04f, millis: Int = 1400): Modifier = composed {
    if (!rememberAnimationsEnabled()) return@composed this
    val t = rememberInfiniteTransition(label = "respira")
    val s by t.animateFloat(1f, 1f + amount, infiniteRepeatable(tween(millis), RepeatMode.Reverse), label = "escala")
    graphicsLayer {
        scaleX = s
        scaleY = s
    }
}

/** Emoji que se mueve de lado a lado, coqueto. */
@Composable
fun WiggleEmoji(emoji: String, modifier: Modifier = Modifier, style: TextStyle = TextStyle.Default) {
    val enabled = rememberAnimationsEnabled()
    val angle = if (enabled) {
        val t = rememberInfiniteTransition(label = "baile")
        val a by t.animateFloat(-10f, 10f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "angulo")
        a
    } else {
        0f
    }
    Text(emoji, style = style, modifier = modifier.graphicsLayer { rotationZ = angle })
}

/** Brillo que pasa sobre el texto, como escarcha. */
@Composable
fun rememberShimmerBrush(base: Color, shine: Color): Brush {
    if (!rememberAnimationsEnabled()) return Brush.linearGradient(listOf(base, base))
    val t = rememberInfiniteTransition(label = "brillo")
    val x by t.animateFloat(
        -400f, 1400f,
        infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "pos",
    )
    return Brush.linearGradient(
        colors = listOf(base, base, shine, base, base),
        start = Offset(x - 300f, 0f),
        end = Offset(x + 300f, 120f),
    )
}
