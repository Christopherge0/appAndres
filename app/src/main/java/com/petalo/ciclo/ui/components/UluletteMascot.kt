package com.petalo.ciclo.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.petalo.core.content.Mascot
import com.petalo.core.content.MascotMood
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Una animación del atlas de Ululette: una tira horizontal de cuadros del mismo tamaño. */
private data class Clip(val name: String, val frames: Int, val fps: Int)

private data class Atlas(val frameWidth: Int, val frameHeight: Int, val clips: Map<String, Clip>)

/** Paso de la rutina: qué animación y cuántas vueltas. */
private data class Step(val clip: String, val repeats: Int)

/** Rutina de animaciones según el estado (patrón Strategy). */
private fun routineFor(mood: MascotMood): List<Step> = when (mood) {
    MascotMood.CURIOUS -> listOf(Step("head_tilt", 1), Step("idle_sit", 2), Step("lick", 1), Step("idle_sit", 2))
    MascotMood.HAPPY -> listOf(Step("happy_purr", 2), Step("idle_sit", 1), Step("chin_up", 1), Step("knead", 2))
    MascotMood.CALM -> listOf(Step("idle_sit", 3), Step("lick", 1), Step("idle_sit", 2), Step("slow_blink", 1))
    MascotMood.GENTLE -> listOf(Step("loaf", 3), Step("slow_blink", 1))
    MascotMood.LOW -> listOf(Step("slow_blink", 1), Step("loaf", 3))
    MascotMood.PAIN -> listOf(Step("loaf", 2), Step("sleep", 4))
    MascotMood.PERIOD -> listOf(Step("knead", 3), Step("loaf", 2))
    MascotMood.SLEEPY -> listOf(Step("stretch", 1), Step("loaf", 2), Step("sleep", 3))
    MascotMood.NIGHT -> listOf(Step("sleep", 6))
}

private const val ASSET_DIR = "ululette"

private fun loadAtlas(context: Context): Atlas {
    val json = JSONObject(context.assets.open("$ASSET_DIR/ululette.json").bufferedReader().use { it.readText() })
    val anims = json.getJSONObject("animations")
    val clips = anims.keys().asSequence().associateWith { name ->
        val a = anims.getJSONObject(name)
        Clip(name, a.getInt("frames"), a.getInt("fps"))
    }
    return Atlas(json.getInt("frameWidth"), json.getInt("frameHeight"), clips)
}

private fun loadStrip(context: Context, name: String): ImageBitmap? = runCatching {
    context.assets.open("$ASSET_DIR/$name.webp").use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
}.getOrNull()

/**
 * Ululette sentada en la esquina de abajo de todas las pantallas. Reacciona al estado del día; al tocarla
 * hace un gesto y cambia la frase. Mientras se desplaza la pantalla se vuelve casi
 * transparente para no tapar el contenido.
 */
@Composable
fun UluletteMascot(
    mood: MascotMood,
    scrolling: Boolean,
    onTapWhenCurious: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val animate = rememberAnimationsEnabled()
    var atlas by remember { mutableStateOf<Atlas?>(null) }
    LaunchedEffect(Unit) { atlas = withContext(Dispatchers.IO) { runCatching { loadAtlas(context) }.getOrNull() } }

    // Caché corta: solo las tiras de la rutina actual, para no ocupar memoria de más.
    val strips = remember(mood) { mutableMapOf<String, ImageBitmap>() }
    var current by remember { mutableStateOf<Pair<ImageBitmap, Clip>?>(null) }
    var frame by remember { mutableIntStateOf(0) }
    var tapCount by remember { mutableIntStateOf(0) }
    var bubbleSeed by remember(mood) { mutableIntStateOf((System.currentTimeMillis() / 60000L).toInt()) }
    var showBubble by remember(mood) { mutableStateOf(true) }

    suspend fun strip(name: String): Pair<ImageBitmap, Clip>? {
        val clip = atlas?.clips?.get(name) ?: return null
        val image = strips[name] ?: withContext(Dispatchers.IO) { loadStrip(context, name) }?.also { strips[name] = it }
        return image?.let { it to clip }
    }

    suspend fun play(name: String, repeats: Int) {
        val pair = strip(name)
        if (pair == null) {
            delay(1000)
            return
        }
        current = pair
        val (_, clip) = pair
        val frameMs = (1000L / clip.fps.coerceAtLeast(1))
        repeat(repeats.coerceAtLeast(1)) {
            for (i in 0 until clip.frames) {
                frame = i
                delay(frameMs)
            }
        }
    }

    LaunchedEffect(atlas, mood, tapCount, animate) {
        if (atlas == null) return@LaunchedEffect
        if (!animate) {
            strip(routineFor(mood).first().clip)?.let { current = it; frame = 0 }
            return@LaunchedEffect
        }
        if (tapCount > 0 && mood != MascotMood.NIGHT) play("chin_up", 1)
        val routine = routineFor(mood)
        while (true) {
            for (step in routine) play(step.clip, step.repeats)
        }
    }

    LaunchedEffect(showBubble, bubbleSeed) {
        if (showBubble) {
            delay(7000)
            showBubble = false
        }
    }

    val alpha by animateFloatAsState(if (scrolling) 0.25f else 1f, label = "ululette-alpha")
    Column(modifier.alpha(alpha), horizontalAlignment = Alignment.End) {
        AnimatedVisibility(
            visible = showBubble && !scrolling,
            enter = fadeIn() + scaleIn(transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 1f)),
            exit = fadeOut() + scaleOut(transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 1f)),
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 3.dp,
                modifier = Modifier.widthIn(max = 220.dp),
            ) {
                Text(
                    Mascot.line(mood, bubbleSeed),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        val pair = current
        val ratio = atlas?.let { it.frameWidth.toFloat() / it.frameHeight } ?: 0.58f
        Canvas(
            Modifier
                .size(width = (MASCOT_HEIGHT * ratio).dp, height = MASCOT_HEIGHT.dp)
                .semantics { contentDescription = "${Mascot.NAME}, tu gatita: ${Mascot.line(mood, bubbleSeed)}" }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    if (mood == MascotMood.CURIOUS) onTapWhenCurious()
                    tapCount++
                    bubbleSeed++
                    showBubble = true
                },
        ) {
            if (pair != null) {
                val (image, clip) = pair
                val fw = image.width / clip.frames
                drawImage(
                    image,
                    srcOffset = IntOffset(fw * frame.coerceIn(0, clip.frames - 1), 0),
                    srcSize = IntSize(fw, image.height),
                    dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                    filterQuality = FilterQuality.Medium,
                )
            }
        }
    }
}

/** Alto de la gatita en dp: pequeño para no estorbar en pantallas como la del Galaxy S26 Ultra. */
const val MASCOT_HEIGHT = 92

/** Espacio que cada pantalla deja al final para que nada quede detrás de la gatita. */
val MascotReservedSpace = (MASCOT_HEIGHT + 16).dp

/** Margen inferior que las pantallas agregan a su contenido desplazable cuando la gatita está visible. */
val LocalMascotInset = compositionLocalOf { 0.dp }
