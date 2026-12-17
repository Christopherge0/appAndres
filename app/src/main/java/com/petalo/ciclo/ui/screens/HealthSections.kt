package com.petalo.ciclo.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.petalo.ciclo.R
import com.petalo.ciclo.ui.components.PetaloCard
import com.petalo.ciclo.ui.components.SectionTitle
import com.petalo.core.health.HeadacheSummary
import com.petalo.core.health.HealthLibrary
import com.petalo.core.health.HealthSignal
import com.petalo.core.health.Pregnancy
import com.petalo.core.health.PregnancyInfo
import com.petalo.core.health.References
import com.petalo.core.health.SignalLevel
import com.petalo.core.util.Dates

/** Lo que la app notó en sus registros, de lo más urgente a lo informativo. */
@Composable
fun SignalsCard(signals: List<HealthSignal>) {
    if (signals.isEmpty()) {
        PetaloCard {
            SectionTitle(stringResource(R.string.health_signals), emoji = "💗")
            Text(stringResource(R.string.health_signals_none), style = MaterialTheme.typography.bodyLarge)
        }
        return
    }
    PetaloCard {
        SectionTitle(stringResource(R.string.health_signals), emoji = "💗")
        signals.forEachIndexed { index, signal ->
            if (index > 0) HorizontalDivider(Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)
            val levelText = when (signal.level) {
                SignalLevel.URGENT -> stringResource(R.string.health_level_urgent)
                SignalLevel.CONSULT -> stringResource(R.string.health_level_consult)
                SignalLevel.INFO -> stringResource(R.string.health_level_info)
            }
            val levelColor = when (signal.level) {
                SignalLevel.URGENT -> MaterialTheme.colorScheme.error
                SignalLevel.CONSULT -> MaterialTheme.colorScheme.primary
                SignalLevel.INFO -> MaterialTheme.colorScheme.secondary
            }
            Text("${signal.emoji}  ${signal.title}", style = MaterialTheme.typography.titleSmall)
            Text(levelText, style = MaterialTheme.typography.labelMedium, color = levelColor)
            Spacer(Modifier.height(4.dp))
            Text(signal.body, style = MaterialTheme.typography.bodyMedium)
            if (signal.refs.isNotEmpty()) SourceLine(signal.source)
        }
    }
}

@Composable
fun HeadacheCard(summary: HeadacheSummary) {
    PetaloCard {
        SectionTitle(stringResource(R.string.health_headache_title), emoji = "🤕")
        Text(stringResource(R.string.health_headache_days, summary.days, summary.strongDays), style = MaterialTheme.typography.bodyLarge)
        if (summary.auraDays > 0) Text(stringResource(R.string.health_headache_aura, summary.auraDays), style = MaterialTheme.typography.bodyMedium)
        if (summary.nearPeriodDays > 0) {
            Text(stringResource(R.string.health_headache_near, summary.nearPeriodPercent), style = MaterialTheme.typography.bodyMedium)
        }
        if (summary.topTriggers.isNotEmpty()) {
            Text(stringResource(R.string.health_headache_triggers, summary.topTriggers.joinToString(", ")), style = MaterialTheme.typography.bodyMedium)
        }
        SourceLine(References.NHS_MIGRAINE.short)
    }
}

@Composable
fun PregnancyCard(info: PregnancyInfo) {
    PetaloCard(container = MaterialTheme.colorScheme.secondaryContainer) {
        SectionTitle(stringResource(R.string.health_pregnancy_title), emoji = "🤰")
        Text(stringResource(R.string.health_pregnancy_weeks, info.weeks, info.days), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.health_pregnancy_due, Dates.long(info.dueDate), info.trimester), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.health_pregnancy_call), style = MaterialTheme.typography.labelLarge)
        Pregnancy.urgentSigns.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
        SourceLine(References.short(Pregnancy.refs))
    }
}

/** Señales para buscar atención el mismo día. Siempre a la vista en Mi salud. */
@Composable
fun UrgentSignsCard() {
    var open by rememberSaveable { mutableStateOf(false) }
    PetaloCard {
        ExpandHeader(stringResource(R.string.health_urgent_title), "🚨", open) { open = !open }
        AnimatedVisibility(open) {
            Column {
                HealthLibrary.urgentSigns.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                SourceLine(References.short(HealthLibrary.urgentRefs))
            }
        }
    }
}

/** Lecturas cortas. Cada una se abre con un toque y muestra sus fuentes. */
@Composable
fun LibraryCard() {
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    PetaloCard {
        SectionTitle(stringResource(R.string.health_library), emoji = "📚")
        HealthLibrary.articles.forEachIndexed { index, article ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val open = openId == article.id
            ExpandHeader(article.title, article.emoji, open) { openId = if (open) null else article.id }
            AnimatedVisibility(open) {
                Column(Modifier.padding(bottom = 10.dp)) {
                    Text(article.body, style = MaterialTheme.typography.bodyMedium)
                    if (article.refs.isNotEmpty()) SourceLine(article.source)
                }
            }
        }
    }
}

/** Lista completa de las guías que usa la app, con título y año. */
@Composable
fun SourcesCard() {
    var open by rememberSaveable { mutableStateOf(false) }
    PetaloCard {
        ExpandHeader(stringResource(R.string.health_sources), "🔎", open) { open = !open }
        AnimatedVisibility(open) {
            Column {
                Text(stringResource(R.string.health_sources_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                References.all.forEach { Text("• ${it.full}", style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

@Composable
internal fun SourceLine(text: String) {
    Spacer(Modifier.height(4.dp))
    Text(
        stringResource(R.string.source_label, text),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ExpandHeader(title: String, emoji: String, open: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$emoji  $title", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        Text(if (open) "▲" else "▼", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    }
}
