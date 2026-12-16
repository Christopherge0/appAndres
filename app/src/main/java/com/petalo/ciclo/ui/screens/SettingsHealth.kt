package com.petalo.ciclo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.petalo.ciclo.R
import com.petalo.ciclo.ui.components.ChipFlow
import com.petalo.ciclo.ui.components.EmojiChip
import com.petalo.ciclo.ui.components.PetaloCard
import com.petalo.ciclo.ui.components.SectionTitle
import com.petalo.ciclo.ui.components.SoftButton
import com.petalo.core.health.WellnessKind
import com.petalo.core.model.Catalog
import com.petalo.core.model.Checkup
import com.petalo.core.model.HealthModules
import com.petalo.core.model.Settings
import com.petalo.core.util.Dates
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

typealias SettingsUpdate = ((Settings) -> Settings) -> Unit

/** Qué partes de su salud quiere seguir. Lo básico siempre está. */
@Composable
fun ModulesSettingsCard(s: Settings, update: SettingsUpdate) {
    PetaloCard {
        SectionTitle(stringResource(R.string.settings_modules), emoji = "🌷")
        Text(stringResource(R.string.settings_modules_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        HealthModules.all.forEachIndexed { index, module ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${module.emoji}  ${module.label}", style = MaterialTheme.typography.bodyLarge)
                    Text(module.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = s.tracks(module.id),
                    onCheckedChange = { on ->
                        update { it.copy(modules = if (on) (it.modules + module.id).distinct() else it.modules - module.id) }
                    },
                )
            }
        }
    }
}

/** Ajustes de los módulos encendidos: método, medicinas, chequeos, embarazo y preguntas. */
@Composable
fun MyHealthSettingsCard(s: Settings, update: SettingsUpdate) {
    var picking by rememberSaveable { mutableStateOf<String?>(null) }
    PetaloCard {
        SectionTitle(stringResource(R.string.settings_my_health), emoji = "🩺")

        if (s.tracks(HealthModules.MEDS)) {
            Label(stringResource(R.string.settings_contraception))
            ChipFlow {
                Catalog.contraceptives.forEach { option ->
                    EmojiChip(option.label, option.emoji, s.contraception == option.id, single = true,
                        onClick = { update { it.copy(contraception = option.id) } })
                }
            }
            if (s.contraception in Catalog.withChangeDate) {
                Spacer(Modifier.height(6.dp))
                SoftButton(
                    s.contraceptionNextDate?.let { stringResource(R.string.settings_contraception_next, Dates.long(it)) }
                        ?: stringResource(R.string.settings_contraception_pick),
                    onClick = { picking = "metodo" },
                    modifier = Modifier.fillMaxWidth(),
                )
                SwitchLine(stringResource(R.string.settings_contraception_remind), s.remindContraception) { v -> update { it.copy(remindContraception = v) } }
            }
            Spacer(Modifier.height(10.dp))
            Label(stringResource(R.string.settings_meds))
            DebouncedField(
                initial = s.myMeds.joinToString(", "),
                label = stringResource(R.string.settings_meds_hint),
                onSave = { text -> update { it.copy(myMeds = text.split(',').map(String::trim).filter(String::isNotEmpty).distinct().take(15)) } },
            )
            Spacer(Modifier.height(10.dp))
        }

        if (s.tracks(HealthModules.CHECKUPS)) {
            Label(stringResource(R.string.settings_checkups))
            Text(stringResource(R.string.settings_checkups_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Catalog.checkupPresets.forEach { preset ->
                val mine = s.checkups.firstOrNull { it.id == preset.id }
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(preset.label, style = MaterialTheme.typography.bodyLarge)
                        if (mine != null) {
                            Text(
                                mine.lastDate?.let { stringResource(R.string.settings_checkup_last, Dates.long(it), mine.everyMonths) }
                                    ?: stringResource(R.string.settings_checkup_no_date),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            TextButton(onClick = { picking = "chequeo:${preset.id}" }) { Text(stringResource(R.string.settings_checkup_set_last)) }
                        }
                    }
                    Switch(
                        checked = mine != null,
                        onCheckedChange = { on ->
                            update { st ->
                                st.copy(checkups = if (on) st.checkups + preset else st.checkups.filterNot { it.id == preset.id })
                            }
                        },
                    )
                }
            }
            SwitchLine(stringResource(R.string.settings_checkups_remind), s.remindCheckups) { v -> update { it.copy(remindCheckups = v) } }
            SwitchLine(stringResource(R.string.settings_breast_remind), s.remindBreastCheck) { v -> update { it.copy(remindBreastCheck = v) } }
            Spacer(Modifier.height(10.dp))
        }

        if (s.tracks(HealthModules.PREGNANCY)) {
            Label(stringResource(R.string.settings_pregnancy))
            SoftButton(
                s.pregnancyStartDate?.let { stringResource(R.string.settings_pregnancy_start, Dates.long(it)) }
                    ?: stringResource(R.string.settings_pregnancy_pick),
                onClick = { picking = "embarazo" },
                modifier = Modifier.fillMaxWidth(),
            )
            if (s.pregnancyStart != null) {
                TextButton(onClick = { update { it.copy(pregnancyStart = null) } }) { Text(stringResource(R.string.settings_pregnancy_clear)) }
            }
            Spacer(Modifier.height(10.dp))
        }

        Label(stringResource(R.string.settings_doctor_questions))
        DebouncedField(
            initial = s.doctorQuestions,
            label = stringResource(R.string.settings_doctor_questions_hint),
            minLines = 3,
            onSave = { text -> update { it.copy(doctorQuestions = text.take(1500)) } },
        )
    }

    picking?.let { target ->
        val initial = when {
            target == "metodo" -> s.contraceptionNextDate
            target == "embarazo" -> s.pregnancyStartDate
            else -> s.checkups.firstOrNull { "chequeo:${it.id}" == target }?.lastDate
        } ?: LocalDate.now()
        AnyDatePicker(
            initial = initial,
            onPicked = { date ->
                update { st ->
                    when {
                        target == "metodo" -> st.copy(contraceptionNext = date.toString())
                        target == "embarazo" -> st.copy(pregnancyStart = date.toString())
                        else -> st.copy(
                            checkups = st.checkups.map { c: Checkup ->
                                if ("chequeo:${c.id}" == target) c.copy(last = date.toString()) else c
                            },
                        )
                    }
                }
                picking = null
            },
            onDismiss = { picking = null },
        )
    }
}

/** Los mensajes especiales: la tarjeta en Inicio y el aviso, que ella puede apagar. */
@Composable
fun LoveNotesSettingsCard(s: Settings, update: SettingsUpdate, onAskNotifications: () -> Unit) {
    PetaloCard {
        SectionTitle(stringResource(R.string.settings_love), emoji = "💌")
        SwitchLine(stringResource(R.string.settings_love_card), s.loveNotes) { v -> update { it.copy(loveNotes = v) } }
        if (s.loveNotes) {
            SwitchLine(stringResource(R.string.settings_love_notify), s.loveNotesNotify) { v ->
                if (v) onAskNotifications()
                update { it.copy(loveNotesNotify = v) }
            }
            if (s.loveNotesNotify) {
                Text(stringResource(R.string.settings_love_every, s.loveNotesEveryDays))
                Slider(
                    value = s.loveNotesEveryDays.toFloat(),
                    onValueChange = { v -> update { it.copy(loveNotesEveryDays = v.toInt()) } },
                    valueRange = 1f..7f,
                    steps = 5,
                )
            }
        }
        Text(stringResource(R.string.settings_love_private), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun WellnessSettingsCard(s: Settings, update: SettingsUpdate, onAskNotifications: () -> Unit) {
    PetaloCard {
        SectionTitle(stringResource(R.string.settings_wellness), emoji = "🌷")
        Text(stringResource(R.string.settings_wellness_hint), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(8.dp))
        ChipFlow {
            WellnessKind.entries.forEach { kind ->
                val on = kind.id in s.wellness
                EmojiChip(kind.label, kind.emoji, on, onClick = {
                    if (!on) onAskNotifications()
                    update { it.copy(wellness = if (on) it.wellness - kind.id else it.wellness + kind.id) }
                })
            }
        }
        if (s.wellness.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            SwitchLine(stringResource(R.string.settings_wellness_random), s.wellnessRandom) { v ->
                update { it.copy(wellnessRandom = v) }
            }
            Text(
                stringResource(if (s.wellnessRandom) R.string.settings_wellness_random_on else R.string.settings_wellness_random_off),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.settings_wellness_start, s.wellnessStart))
            Slider(
                value = s.wellnessStart.toFloat(),
                onValueChange = { v ->
                    val start = v.toInt()
                    update { it.copy(wellnessStart = start, wellnessEnd = maxOf(it.wellnessEnd, start + 1)) }
                },
                valueRange = 5f..12f,
                steps = 6,
            )
            Text(stringResource(R.string.settings_wellness_end, s.wellnessEnd))
            Slider(
                value = s.wellnessEnd.toFloat(),
                onValueChange = { v ->
                    val end = v.toInt()
                    update { it.copy(wellnessEnd = end, wellnessStart = minOf(it.wellnessStart, end - 1)) }
                },
                valueRange = 15f..23f,
                steps = 7,
            )
            Text(stringResource(R.string.settings_wellness_every, s.wellnessEveryHours))
            Slider(
                value = s.wellnessEveryHours.toFloat(),
                onValueChange = { v -> update { it.copy(wellnessEveryHours = v.toInt()) } },
                valueRange = 1f..6f,
                steps = 4,
            )
        }
        Text(stringResource(R.string.settings_wellness_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun MascotSettingsCard(s: Settings, update: SettingsUpdate) {
    PetaloCard {
        SectionTitle(stringResource(R.string.settings_mascot), emoji = "🐱")
        SwitchLine(stringResource(R.string.settings_mascot_show), s.showMascot) { v -> update { it.copy(showMascot = v) } }
        Text(stringResource(R.string.settings_mascot_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun SwitchLine(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Campo de texto que guarda un momento después de dejar de escribir. */
@Composable
private fun DebouncedField(initial: String, label: String, onSave: (String) -> Unit, minLines: Int = 1) {
    var text by remember { mutableStateOf(initial) }
    LaunchedEffect(text) {
        delay(600)
        if (text != initial) onSave(text)
    }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it.take(1500) },
        label = { Text(label) },
        minLines = minLines,
        singleLine = minLines == 1,
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnyDatePicker(initial: LocalDate, onPicked: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initial.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPicked(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) } ?: onDismiss()
            }) { Text(stringResource(R.string.accept)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    ) { DatePicker(state = state) }
}
