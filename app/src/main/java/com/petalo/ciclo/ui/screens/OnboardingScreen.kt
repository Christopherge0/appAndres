package com.petalo.ciclo.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.petalo.ciclo.R
import com.petalo.ciclo.ui.components.FallingHearts
import com.petalo.ciclo.ui.components.GradientButton
import com.petalo.ciclo.ui.components.PetaloCard
import com.petalo.ciclo.ui.components.SoftButton
import com.petalo.ciclo.ui.components.heartPath
import com.petalo.ciclo.ui.components.rememberAnimationsEnabled
import com.petalo.ciclo.ui.theme.Petalo
import com.petalo.ciclo.ui.theme.ScriptStyle
import com.petalo.core.util.Dates
import java.time.LocalDate

/** Bienvenida en tres pasos con transiciones suaves. */
@Composable
fun OnboardingScreen(onDone: (String, LocalDate?, Int, Int, Boolean) -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf("") }
    var lastStart by rememberSaveable { mutableStateOf<String?>(null) }
    var cycle by rememberSaveable { mutableIntStateOf(28) }
    var period by rememberSaveable { mutableIntStateOf(5) }
    var fertility by rememberSaveable { mutableStateOf(true) }
    var picking by rememberSaveable { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        FallingHearts(Modifier.fillMaxSize(), color = Petalo.cycle.sparkle, count = 22)
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            BeatingHeart()
            StepDots(step)
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val fwd = targetState > initialState
                    (slideInHorizontally(tween(350)) { if (fwd) it else -it } + fadeIn()) togetherWith
                        (slideOutHorizontally(tween(350)) { if (fwd) -it else it } + fadeOut())
                },
                label = "pasos",
            ) { current ->
                when (current) {
                    0 -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            stringResource(R.string.onb_title),
                            style = ScriptStyle.copy(fontSize = MaterialTheme.typography.displaySmall.fontSize),
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                        )
                        Text(stringResource(R.string.onb_subtitle), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        PetaloCard { Text("🔒  " + stringResource(R.string.onb_privacy), style = MaterialTheme.typography.bodyLarge) }
                        GradientButton(stringResource(R.string.next), onClick = { step = 1 }, modifier = Modifier.fillMaxWidth())
                    }
                    1 -> PetaloCard {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it.take(30) },
                            label = { Text(stringResource(R.string.onb_name)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(stringResource(R.string.onb_last_period), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        SoftButton(
                            lastStart?.let { Dates.long(LocalDate.parse(it)) } ?: stringResource(R.string.onb_pick_date),
                            onClick = { picking = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TextButton(onClick = { lastStart = null; step = 2 }) { Text(stringResource(R.string.onb_no_date)) }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SoftButton(stringResource(R.string.previous), onClick = { step = 0 }, modifier = Modifier.weight(1f))
                            GradientButton(stringResource(R.string.next), onClick = { step = 2 }, modifier = Modifier.weight(1f))
                        }
                    }
                    else -> PetaloCard {
                        Text(stringResource(R.string.onb_cycle, cycle), style = MaterialTheme.typography.titleMedium)
                        Slider(value = cycle.toFloat(), onValueChange = { cycle = it.toInt() }, valueRange = 21f..45f, steps = 23)
                        Text(stringResource(R.string.onb_period, period), style = MaterialTheme.typography.titleMedium)
                        Slider(value = period.toFloat(), onValueChange = { period = it.toInt() }, valueRange = 2f..10f, steps = 7)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.onb_fertility), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            Switch(checked = fertility, onCheckedChange = { fertility = it })
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SoftButton(stringResource(R.string.previous), onClick = { step = 1 }, modifier = Modifier.weight(1f))
                            GradientButton(
                                stringResource(R.string.onb_start),
                                onClick = { onDone(name, lastStart?.let(LocalDate::parse), cycle, period, fertility) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }

    if (picking) {
        PastDatePicker(
            onPicked = { lastStart = it.toString(); picking = false },
            onDismiss = { picking = false },
            initial = lastStart?.let(LocalDate::parse) ?: LocalDate.now(),
        )
    }
}

@Composable
private fun BeatingHeart() {
    val animate = rememberAnimationsEnabled()
    val transition = rememberInfiniteTransition(label = "corazon")
    val scale = if (animate) {
        transition.animateFloat(1f, 1.12f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "late").value
    } else 1f
    val pink = MaterialTheme.colorScheme.primary
    val light = MaterialTheme.colorScheme.primaryContainer
    Box(
        Modifier
            .size(120.dp)
            .scale(scale)
            .background(light, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(70.dp)) { drawPath(heartPath(center, size.width), pink) }
    }
}

@Composable
private fun StepDots(step: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(3) { i ->
            Box(
                Modifier
                    .size(if (i == step) 22.dp else 10.dp, 10.dp)
                    .background(
                        if (i <= step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        CircleShape,
                    ),
            )
        }
    }
}
