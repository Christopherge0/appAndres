package com.petalo.ciclo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petalo.core.calendar.DayKind
import com.petalo.core.model.ThemeMode

/** Colores propios del ciclo, separados del esquema de Material. */
@Immutable
data class CycleColors(
    val period: Color,
    val periodPredicted: Color,
    val fertile: Color,
    val ovulation: Color,
    val pms: Color,
    val onPeriod: Color,
    val background: Brush,
    val sparkle: Color,
) {
    fun of(kind: DayKind): Color = when (kind) {
        DayKind.PERIOD -> period
        DayKind.PERIOD_PREDICTED -> periodPredicted
        DayKind.FERTILE -> fertile
        DayKind.OVULATION -> ovulation
        DayKind.PMS -> pms
        DayKind.NONE -> Color.Transparent
    }
}

private val LightCycle = CycleColors(
    period = Strawberry,
    periodPredicted = Bubblegum.copy(alpha = 0.45f),
    fertile = LilacLight,
    ovulation = Lilac,
    pms = PeachLight,
    onPeriod = Color.White,
    background = Brush.verticalGradient(listOf(PetalWhite, BlushLight, Color(0xFFFFF7FB))),
    sparkle = HotPink,
)

private val DarkCycle = CycleColors(
    period = HotPink,
    periodPredicted = HotPink.copy(alpha = 0.35f),
    fertile = Lilac.copy(alpha = 0.35f),
    ovulation = Lilac,
    pms = Peach.copy(alpha = 0.35f),
    onPeriod = Color.White,
    background = Brush.verticalGradient(listOf(Plum, Color(0xFF341228), Plum)),
    sparkle = Bubblegum,
)

val LocalCycleColors = staticCompositionLocalOf { LightCycle }

private val LightScheme = lightColorScheme(
    primary = HotPink,
    onPrimary = Color.White,
    primaryContainer = CottonCandy,
    onPrimaryContainer = RoseText,
    secondary = Lilac,
    onSecondary = Color.White,
    secondaryContainer = LilacLight,
    onSecondaryContainer = RoseText,
    tertiary = Peach,
    tertiaryContainer = PeachLight,
    onTertiaryContainer = RoseText,
    background = PetalWhite,
    onBackground = RoseText,
    surface = Color.White,
    onSurface = RoseText,
    surfaceVariant = BlushLight,
    onSurfaceVariant = RoseMuted,
    surfaceContainer = Color(0xFFFFF5FA),
    surfaceContainerHigh = BlushLight,
    outline = Bubblegum,
    outlineVariant = CottonCandy,
    error = Magenta,
)

private val DarkScheme = darkColorScheme(
    primary = Bubblegum,
    onPrimary = Plum,
    primaryContainer = Berry,
    onPrimaryContainer = BlushLight,
    secondary = Lilac,
    onSecondary = Plum,
    secondaryContainer = Color(0xFF4B3470),
    onSecondaryContainer = LilacLight,
    tertiary = Peach,
    tertiaryContainer = Color(0xFF6B3A24),
    onTertiaryContainer = PeachLight,
    background = Plum,
    onBackground = BlushLight,
    surface = PlumSurface,
    onSurface = BlushLight,
    surfaceVariant = PlumHigh,
    onSurfaceVariant = CottonCandy,
    surfaceContainer = PlumSurface,
    surfaceContainerHigh = PlumHigh,
    outline = Bubblegum,
    outlineVariant = Berry,
    error = Bubblegum,
)

private val PetaloShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

private val base = Typography()
private val PetaloType = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Black, fontFamily = FontFamily.SansSerif),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp),
    bodyLarge = base.bodyLarge.copy(lineHeight = 24.sp, fontWeight = FontWeight.Medium),
    bodyMedium = base.bodyMedium.copy(fontWeight = FontWeight.Medium),
)

val ScriptStyle = TextStyle(fontFamily = FontFamily.Cursive, fontWeight = FontWeight.Bold)

@Composable
fun PetaloTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    CompositionLocalProvider(LocalCycleColors provides if (dark) DarkCycle else LightCycle) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = PetaloType,
            shapes = PetaloShapes,
        ) {
            // Color de texto por defecto legible en los dos temas.
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground, content = content)
        }
    }
}

object Petalo {
    val cycle: CycleColors @Composable get() = LocalCycleColors.current
}
