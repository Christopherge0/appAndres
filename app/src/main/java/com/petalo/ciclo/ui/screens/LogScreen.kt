package com.petalo.ciclo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.petalo.ciclo.R
import com.petalo.ciclo.ui.components.LocalMascotInset
import com.petalo.ciclo.ui.components.ChipFlow
import com.petalo.ciclo.ui.components.EmojiChip
import com.petalo.ciclo.ui.components.LevelSelector
import com.petalo.ciclo.ui.components.PetaloCard
import com.petalo.ciclo.ui.components.SectionTitle
import com.petalo.ciclo.ui.components.SoftButton
import com.petalo.ciclo.ui.theme.Petalo
import com.petalo.ciclo.ui.viewmodel.LogState
import com.petalo.ciclo.ui.viewmodel.LogViewModel
import com.petalo.core.model.Option
import com.petalo.core.health.BloodPressure
import com.petalo.core.model.Catalog
import com.petalo.core.model.DayLog
import com.petalo.core.util.Dates
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
fun LogScreen(viewModel: LogViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val s = state ?: return

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = LocalMascotInset.current)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        DateHeader(s, onPrev = { viewModel.shift(-1) }, onNext = { viewModel.shift(1) })
        if (s.isFuture) {
            PetaloCard { Text(stringResource(R.string.log_future)) }
        } else {
            LogBody(s, viewModel)
        }
    }
}

@Composable
private fun LogBody(s: LogState, viewModel: LogViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        UrgentCard(s.urgent)
        PeriodSection(s, viewModel)
        PetaloCard {
            SectionTitle(stringResource(R.string.section_flow), emoji = "💧")
            LevelSelector(Catalog.flowLevels, s.log.flow, { v -> viewModel.edit { it.copy(flow = v) } }, Petalo.cycle.period)
            Spacer(Modifier.height(14.dp))
            SectionTitle(stringResource(R.string.section_pain), emoji = "🩹")
            LevelSelector(Catalog.painLevels, s.log.pain, { v -> viewModel.edit { it.copy(pain = v) } })
            Spacer(Modifier.height(14.dp))
            SectionTitle(stringResource(R.string.section_energy), emoji = "⚡")
            LevelSelector(Catalog.energyLevels, s.log.energy, { v -> viewModel.edit { it.copy(energy = v) } }, MaterialTheme.colorScheme.secondary)
        }
        PetaloCard {
            SectionTitle(stringResource(R.string.section_mood), emoji = "💖")
            ChipFlow {
                Catalog.moods.forEach { mood ->
                    EmojiChip(
                        label = mood.label,
                        emoji = mood.emoji,
                        selected = s.log.mood == mood.id,
                        single = true,
                        onClick = { viewModel.edit { it.copy(mood = if (it.mood == mood.id) null else mood.id) } },
                    )
                }
            }
        }
        SupportCard(s)
        ModuleCards(s, viewModel)
        PetaloCard {
            SectionTitle(stringResource(R.string.section_symptoms), emoji = "🌷")
            val (autoimmune, general) = Catalog.symptomsFor(s.settings.modules).partition { it.group == Catalog.AUTOIMMUNE }
            SymptomChips(general, s.log.symptoms, viewModel)
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.section_symptoms_autoimmune),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(6.dp))
            SymptomChips(autoimmune, s.log.symptoms, viewModel)
        }
        MoreSection(s.date, s.log, viewModel)
        Text(
            stringResource(R.string.saved_auto),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

@Composable
private fun DateHeader(s: LogState, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrev) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.previous))
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.log_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(Dates.long(s.date), style = MaterialTheme.typography.bodyMedium)
        }
        IconButton(onClick = onNext, enabled = s.date.isBefore(LocalDate.now())) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.next))
        }
    }
}

@Composable
private fun PeriodSection(s: LogState, viewModel: LogViewModel) {
    PetaloCard {
        SectionTitle(stringResource(R.string.section_period), emoji = "🌸")
        val period = s.period
        if (period == null) {
            SoftButton(stringResource(R.string.period_started_here), onClick = { viewModel.startPeriodHere() }, Modifier.fillMaxWidth())
        } else {
            Text(
                when {
                    s.periodStartsHere -> stringResource(R.string.period_started_here)
                    s.periodEndsHere -> stringResource(R.string.period_ended_here)
                    else -> stringResource(R.string.period_in_progress)
                },
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!s.periodStartsHere && !s.periodEndsHere) {
                    SoftButton(stringResource(R.string.period_ended_here), onClick = { viewModel.endPeriodHere() }, Modifier.weight(1f))
                }
                SoftButton(stringResource(R.string.period_remove), onClick = { viewModel.removePeriod(period) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MoreSection(date: LocalDate, log: DayLog, viewModel: LogViewModel) {
    PetaloCard {
        SectionTitle(stringResource(R.string.section_more), emoji = "🎀")
        ToggleRow(stringResource(R.string.pill_taken), log.pillTaken) { v -> viewModel.edit { it.copy(pillTaken = v) } }
        ToggleRow(stringResource(R.string.intimacy), log.intimacy) { v -> viewModel.edit { it.copy(intimacy = v) } }
        Spacer(Modifier.height(8.dp))

        // Los campos de texto guardan un momento después de dejar de escribir.
        var sleep by remember(date) { mutableStateOf(log.sleepHours?.toString().orEmpty()) }
        var temp by remember(date) { mutableStateOf(log.temperature?.toString().orEmpty()) }
        var note by remember(date) { mutableStateOf(log.note) }
        LaunchedEffect(sleep, temp, note) {
            delay(600)
            val s = sleep.replace(',', '.').toFloatOrNull()?.coerceIn(0f, 24f)
            val t = temp.replace(',', '.').toFloatOrNull()?.takeIf { it in 34f..43f }
            viewModel.edit { it.copy(sleepHours = s, temperature = t, note = note.take(1000)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = sleep,
                onValueChange = { sleep = it.take(5) },
                label = { Text(stringResource(R.string.sleep_hours)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = temp,
                onValueChange = { temp = it.take(5) },
                label = { Text(stringResource(R.string.temperature)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        PressureFields(date, log, viewModel)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(R.string.note)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/**
 * Si hoy marcó que se siente triste o ansiosa, un mensajito cálido.
 * Si ya van varios días, le sugiere con cariño hablar con alguien.
 */
@Composable
private fun SupportCard(s: LogState) {
    val isToday = s.date == LocalDate.now()
    if (!isToday || !com.petalo.core.content.CareMessages.isLow(s.log.mood)) return
    val reachOut = com.petalo.core.content.CareMessages.shouldReachOut(s.lowStreak)
    PetaloCard(container = MaterialTheme.colorScheme.secondaryContainer) {
        SectionTitle(stringResource(R.string.support_title), emoji = "🤍")
        Text(
            if (reachOut) com.petalo.core.content.CareMessages.REACH_OUT
            else com.petalo.core.content.CareMessages.support(s.date.dayOfYear),
            style = MaterialTheme.typography.bodyLarge,
        )
        if (reachOut) {
            Spacer(Modifier.height(8.dp))
            Text(
                com.petalo.core.content.CareMessages.SAFETY,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun SymptomChips(options: List<Option>, selected: List<String>, viewModel: LogViewModel) {
    ChipFlow {
        options.forEach { symptom ->
            EmojiChip(
                label = symptom.label,
                emoji = symptom.emoji,
                selected = symptom.id in selected,
                onClick = {
                    viewModel.edit {
                        it.copy(symptoms = if (symptom.id in it.symptoms) it.symptoms - symptom.id else it.symptoms + symptom.id)
                    }
                },
            )
        }
    }
}

/** Presión alta, baja y pulso. Se guarda cuando las dos cifras son válidas. */
@Composable
private fun PressureFields(date: LocalDate, log: DayLog, viewModel: LogViewModel) {
    var sys by remember(date, log.bpImported) { mutableStateOf(log.bpSystolic?.toString().orEmpty()) }
    var dia by remember(date, log.bpImported) { mutableStateOf(log.bpDiastolic?.toString().orEmpty()) }
    var pulse by remember(date) { mutableStateOf(log.bpPulse?.toString().orEmpty()) }
    LaunchedEffect(sys, dia, pulse) {
        delay(600)
        val s = sys.toIntOrNull()
        val d = dia.toIntOrNull()
        val p = pulse.toIntOrNull()?.takeIf { it in BloodPressure.PULSE_RANGE }
        val both = BloodPressure.isValid(s, d)
        val cleared = sys.isBlank() && dia.isBlank()
        if (both || cleared) {
            viewModel.edit { current ->
                val changed = current.bpSystolic != (if (both) s else null) || current.bpDiastolic != (if (both) d else null)
                current.copy(
                    bpSystolic = if (both) s else null,
                    bpDiastolic = if (both) d else null,
                    bpPulse = p,
                    bpImported = if (changed) false else current.bpImported,
                )
            }
        } else if (log.bpPulse != p) {
            viewModel.edit { it.copy(bpPulse = p) }
        }
    }
    Text(stringResource(R.string.bp_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(4.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = sys,
            onValueChange = { v -> sys = v.filter { it.isDigit() }.take(3) },
            label = { Text(stringResource(R.string.bp_systolic)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = dia,
            onValueChange = { v -> dia = v.filter { it.isDigit() }.take(3) },
            label = { Text(stringResource(R.string.bp_diastolic)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = pulse,
            onValueChange = { v -> pulse = v.filter { it.isDigit() }.take(3) },
            label = { Text(stringResource(R.string.bp_pulse)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
    val category = BloodPressure.category(log)
    if (category != null) {
        val source = if (log.bpImported) stringResource(R.string.bp_from_health) else ""
        Text(
            stringResource(R.string.bp_category, category.emoji, category.label) + source,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else if (sys.isNotBlank() && dia.isNotBlank()) {
        Text(stringResource(R.string.bp_invalid), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    } else {
        Text(stringResource(R.string.bp_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
