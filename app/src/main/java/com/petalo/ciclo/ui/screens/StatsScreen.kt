package com.petalo.ciclo.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.petalo.ciclo.R
import com.petalo.ciclo.ui.LockGuard
import com.petalo.ciclo.ui.components.Bar
import com.petalo.ciclo.ui.components.BarChart
import com.petalo.ciclo.ui.components.Disclaimer
import com.petalo.ciclo.ui.components.GradientButton
import com.petalo.ciclo.ui.components.PetaloCard
import com.petalo.ciclo.ui.components.SectionTitle
import com.petalo.ciclo.ui.components.StatTile
import com.petalo.ciclo.ui.viewmodel.PetaloViewModelFactory
import com.petalo.ciclo.ui.viewmodel.StatsState
import com.petalo.ciclo.ui.viewmodel.StatsViewModel
import com.petalo.core.prediction.Regularity
import com.petalo.core.report.Count
import com.petalo.core.util.Dates

@Composable
fun StatsScreen(factory: PetaloViewModelFactory) {
    val viewModel: StatsViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val s = state ?: return
    val context = LocalContext.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        s.pregnancy?.let { PregnancyCard(it) }
        SignalsCard(s.signals)
        UrgentSignsCard()
        Tiles(s)
        if (s.cycles.isEmpty()) {
            PetaloCard { Text(stringResource(R.string.stats_empty)) }
        } else {
            PetaloCard {
                SectionTitle(stringResource(R.string.stats_chart), emoji = "📊")
                val recent = s.cycles.take(8).reversed()
                BarChart(
                    bars = recent.map { Bar(Dates.short(it.start), it.length, muted = !it.counted) },
                    average = s.stats.avgCycle,
                    description = recent.joinToString { "${Dates.short(it.start)}: ${it.length} días" },
                )
            }
            History(s, viewModel::toggleExcluded)
        }
        s.headache?.let { HeadacheCard(it) }
        BodyCard(viewModel, healthOn = s.data.settings.healthConnect)
        if (s.symptoms.isNotEmpty()) CountCard(stringResource(R.string.stats_symptoms), "🌷", s.symptoms)
        if (s.moods.isNotEmpty()) CountCard(stringResource(R.string.stats_moods), "💖", s.moods)
        if (s.temperatures.isNotEmpty() || s.averageSleep != null) {
            PetaloCard {
                if (s.averageSleep != null) {
                    Text(stringResource(R.string.stats_sleep, s.averageSleep), style = MaterialTheme.typography.bodyLarge)
                }
                if (s.temperatures.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    SectionTitle(stringResource(R.string.stats_temperature), emoji = "🌡️")
                    s.temperatures.takeLast(10).forEach {
                        Text("${Dates.short(it.date)}: ${"%.2f".format(it.value)} °C", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        val reportTitle = stringResource(R.string.report_share_title)
        val reportSubject = stringResource(R.string.report_subject)
        GradientButton(
            stringResource(R.string.report_button),
            onClick = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, reportSubject)
                    putExtra(Intent.EXTRA_TEXT, viewModel.report(s.data))
                }
                LockGuard.skipNextLock()
                context.startActivity(Intent.createChooser(send, reportTitle))
            },
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Filled.Share,
        )
        LibraryCard()
        SourcesCard()
        Disclaimer()
    }
}

@Composable
private fun Tiles(s: StatsState) {
    val regularity = when (s.stats.regularity) {
        Regularity.REGULAR -> stringResource(R.string.regularity_regular)
        Regularity.IRREGULAR -> stringResource(R.string.regularity_irregular)
        Regularity.UNKNOWN -> stringResource(R.string.regularity_unknown)
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(stringResource(R.string.stats_avg_cycle), stringResource(R.string.days_count, s.stats.avgCycle), Modifier.weight(1f), "🔄")
            StatTile(stringResource(R.string.stats_avg_period), stringResource(R.string.days_count, s.stats.avgPeriod), Modifier.weight(1f), "🌸")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(stringResource(R.string.stats_regularity), regularity, Modifier.weight(1f), "✨")
            StatTile(stringResource(R.string.stats_cycles), s.stats.cyclesUsed.toString(), Modifier.weight(1f), "📅")
        }
    }
}

@Composable
private fun History(s: StatsState, onToggle: (String) -> Unit) {
    PetaloCard {
        SectionTitle(stringResource(R.string.stats_history), emoji = "📖")
        Text(
            stringResource(R.string.stats_exclude_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        s.cycles.take(12).forEachIndexed { index, cycle ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val text = if (cycle.periodLength != null) {
                    stringResource(R.string.cycle_row_period, Dates.short(cycle.start), cycle.length, cycle.periodLength!!)
                } else {
                    stringResource(R.string.cycle_row, Dates.short(cycle.start), cycle.length)
                }
                Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                FilterChip(
                    selected = cycle.excluded,
                    onClick = { onToggle(cycle.start.toString()) },
                    label = { Text(stringResource(R.string.stats_exclude)) },
                )
            }
        }
    }
}

@Composable
private fun CountCard(title: String, emoji: String, counts: List<Count>) {
    PetaloCard {
        SectionTitle(title, emoji = emoji)
        val max = counts.maxOf { it.days }.coerceAtLeast(1)
        counts.forEach {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                Text("${it.emoji} ${it.label}", Modifier.weight(0.45f), style = MaterialTheme.typography.bodyMedium)
                LinearProgressIndicator(
                    progress = { it.days / max.toFloat() },
                    modifier = Modifier
                        .weight(0.4f)
                        .height(10.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primaryContainer,
                    drawStopIndicator = {},
                )
                Text(" ${it.days} d", Modifier.weight(0.15f), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
