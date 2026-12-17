package com.petalo.ciclo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.petalo.core.health.SymptomRow
import java.time.LocalDate

/**
 * Cuadrícula de síntomas por día: una fila por síntoma y una columna por día, con un punto
 * relleno el día que lo anotó. Funciona desde el primer registro.
 */
@Composable
fun SymptomGrid(rows: List<SymptomRow>, dates: List<LocalDate>, description: String, modifier: Modifier = Modifier) {
    val animate = rememberAnimationsEnabled()
    val grow = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(rows) { if (animate) { grow.snapTo(0f); grow.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) } }
    val on = MaterialTheme.colorScheme.primary
    val off = MaterialTheme.colorScheme.outlineVariant

    Column(modifier.semantics { contentDescription = description }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${row.option.emoji} ${row.option.label}",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(118.dp),
                )
                Canvas(
                    Modifier
                        .weight(1f)
                        .height(18.dp),
                ) {
                    val slot = size.width / row.marks.size
                    val r = minOf(slot, size.height) * 0.36f
                    row.marks.forEachIndexed { i, marked ->
                        val center = Offset(i * slot + slot / 2, size.height / 2)
                        if (marked) drawCircle(on, r * grow.value, center) else drawCircle(off, r * 0.35f, center)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("", Modifier.width(118.dp))
            Row(Modifier.weight(1f)) {
                dates.forEachIndexed { i, d ->
                    Text(
                        if (i % 2 == 1 || i == dates.lastIndex) d.dayOfMonth.toString() else "",
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
