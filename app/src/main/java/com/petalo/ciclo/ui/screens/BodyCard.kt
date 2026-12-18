package com.petalo.ciclo.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.petalo.ciclo.R
import com.petalo.ciclo.data.health.BodySummary
import com.petalo.ciclo.domain.BodyState
import com.petalo.ciclo.ui.LockGuard
import com.petalo.ciclo.ui.components.GradientButton
import com.petalo.ciclo.ui.components.PetaloCard
import com.petalo.ciclo.ui.components.SectionTitle
import com.petalo.ciclo.ui.components.StatTile
import com.petalo.ciclo.ui.viewmodel.StatsViewModel

/**
 * «Tu cuerpo»: lo que mide el Galaxy Watch y Samsung Health deja en Health Connect.
 * Solo aparece lo que su reloj de verdad mide; lo demás no se muestra.
 */
@Composable
fun BodyCard(viewModel: StatsViewModel, healthOn: Boolean) {
    val state by viewModel.body.collectAsStateWithLifecycle()
    LaunchedEffect(healthOn) { viewModel.refreshBody() }
    val launcher = rememberLauncherForActivityResult(viewModel.healthContract()) { viewModel.refreshBody() }

    when (val s = state) {
        BodyState.Off -> Unit
        BodyState.NeedsPermission -> PetaloCard {
            SectionTitle(stringResource(R.string.body_title), emoji = "💓")
            Text(stringResource(R.string.body_ask), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(10.dp))
            GradientButton(
                stringResource(R.string.body_allow),
                onClick = {
                    LockGuard.skipNextLock()
                    launcher.launch(viewModel.bodyPermissions())
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        is BodyState.Ready -> PetaloCard {
            SectionTitle(stringResource(R.string.body_title), emoji = "💓")
            if (s.summary.isEmpty) {
                Text(stringResource(R.string.body_empty), style = MaterialTheme.typography.bodyMedium)
            } else {
                BodyTiles(s.summary)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.body_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BodyTiles(b: BodySummary) {
    val tiles = buildList {
        b.stepsToday?.let { add(Triple("👟", stringResource(R.string.body_steps), "%,d".format(it))) }
        b.heartRate?.let { add(Triple("💗", stringResource(R.string.body_heart), stringResource(R.string.body_bpm, it))) }
        b.restingHeartRate?.let { add(Triple("🌙", stringResource(R.string.body_resting), stringResource(R.string.body_bpm, it))) }
        b.hrvMillis?.let { add(Triple("🌊", stringResource(R.string.body_hrv), stringResource(R.string.body_ms, it.toInt()))) }
        b.oxygenPercent?.let { add(Triple("🫧", stringResource(R.string.body_oxygen), "${it.toInt()} %")) }
        b.respiratoryRate?.let { add(Triple("🌬️", stringResource(R.string.body_breathing), stringResource(R.string.body_per_min, it.toInt()))) }
        b.bodyTemperature?.let { add(Triple("🌡️", stringResource(R.string.body_temp), "%.1f °C".format(it))) }
        b.skinTemperatureDelta?.let { add(Triple("✨", stringResource(R.string.body_skin), "%+.1f °C".format(it))) }
        b.sleepHours?.let { add(Triple("😴", stringResource(R.string.body_sleep), stringResource(R.string.body_hours, it))) }
        b.weightKg?.let { add(Triple("⚖️", stringResource(R.string.body_weight), "%.1f kg".format(it))) }
        if (b.bpSystolic != null && b.bpDiastolic != null) {
            add(Triple("🩺", stringResource(R.string.body_pressure), "${b.bpSystolic}/${b.bpDiastolic}"))
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (emoji, label, value) ->
                    StatTile(label, value, Modifier.weight(1f), emoji)
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
