package com.petalo.ciclo.wear.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.MaterialTheme

val WearPink = Color(0xFFFF4FA3)
val WearBubblegum = Color(0xFFFF8CC6)
val WearBlush = Color(0xFFFFE4F1)
val WearLilac = Color(0xFFC9A7FF)
val WearPlum = Color(0xFF2A0F22)
val WearTrack = Color(0xFF4C1F3F)

private val PetaloWearColors = Colors(
    primary = WearPink,
    primaryVariant = WearBubblegum,
    secondary = WearLilac,
    secondaryVariant = WearLilac,
    background = Color.Black,
    surface = WearPlum,
    onPrimary = Color.White,
    onSecondary = WearPlum,
    onBackground = WearBlush,
    onSurface = WearBlush,
    onSurfaceVariant = WearBubblegum,
)

@Composable
fun PetaloWearTheme(content: @Composable () -> Unit) {
    MaterialTheme(colors = PetaloWearColors, content = content)
}
