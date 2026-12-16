package com.petalo.ciclo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.petalo.ciclo.R
import com.petalo.ciclo.ui.components.ChipFlow
import com.petalo.ciclo.ui.components.EmojiChip
import com.petalo.ciclo.ui.components.LevelSelector
import com.petalo.ciclo.ui.components.PetaloCard
import com.petalo.ciclo.ui.components.SectionTitle
import com.petalo.ciclo.ui.viewmodel.LogState
import com.petalo.ciclo.ui.viewmodel.LogViewModel
import com.petalo.core.health.HealthSignal
import com.petalo.core.model.Catalog
import com.petalo.core.model.HealthModules
import com.petalo.core.model.Option

/** Tarjetas de los módulos que ella encendió en Ajustes. Lo demás no aparece. */
@Composable
fun ModuleCards(s: LogState, viewModel: LogViewModel) {
    val settings = s.settings
    val log = s.log
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (settings.tracks(HealthModules.HEADACHE)) {
            PetaloCard {
                SectionTitle(stringResource(R.string.module_headache), emoji = "🤕")
                LevelSelector(Catalog.headacheLevels, log.headache, { v -> viewModel.edit { it.copy(headache = v) } })
                if (log.headache > 0) {
                    Spacer(Modifier.height(10.dp))
                    ChipFlow {
                        EmojiChip(
                            label = stringResource(R.string.module_headache_aura),
                            emoji = "✨",
                            selected = log.headacheAura,
                            onClick = { viewModel.edit { it.copy(headacheAura = !it.headacheAura) } },
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Hint(stringResource(R.string.module_headache_triggers))
                    MultiChips(Catalog.headacheTriggers, log.headacheTriggers) { ids -> viewModel.edit { it.copy(headacheTriggers = ids) } }
                }
            }
        }
        if (settings.tracks(HealthModules.BLEEDING) && (log.flow > 0 || s.period != null || log.bleeding.isNotEmpty())) {
            PetaloCard {
                SectionTitle(stringResource(R.string.module_bleeding), emoji = "🩸")
                MultiChips(Catalog.bleedingSigns, log.bleeding) { ids -> viewModel.edit { it.copy(bleeding = ids) } }
            }
        } else if (settings.tracks(HealthModules.BLEEDING)) {
            PetaloCard {
                SectionTitle(stringResource(R.string.module_spotting), emoji = "🩸")
                val spotting = Catalog.bleedingSigns.filter { it.id in setOf("entre_reglas", "tras_relaciones") }
                MultiChips(spotting, log.bleeding) { ids -> viewModel.edit { it.copy(bleeding = ids) } }
            }
        }
        if (settings.tracks(HealthModules.PELVIC)) {
            PetaloCard {
                SectionTitle(stringResource(R.string.module_pelvic), emoji = "🌀")
                MultiChips(Catalog.painPlaces, log.painPlaces) { ids -> viewModel.edit { it.copy(painPlaces = ids) } }
            }
        }
        if (settings.tracks(HealthModules.INTIMATE)) {
            PetaloCard {
                SectionTitle(stringResource(R.string.module_discharge), emoji = "🌼")
                ChipFlow {
                    Catalog.discharge.forEach { option ->
                        EmojiChip(
                            label = option.label,
                            emoji = option.emoji,
                            selected = log.discharge == option.id,
                            single = true,
                            onClick = { viewModel.edit { it.copy(discharge = if (it.discharge == option.id) null else option.id) } },
                        )
                    }
                }
            }
        }
        if (settings.tracks(HealthModules.MEDS) && settings.myMeds.isNotEmpty()) {
            PetaloCard {
                SectionTitle(stringResource(R.string.module_meds), emoji = "💊")
                ChipFlow {
                    settings.myMeds.forEach { med ->
                        EmojiChip(
                            label = med,
                            emoji = "💊",
                            selected = med in log.meds,
                            onClick = { viewModel.edit { it.copy(meds = if (med in it.meds) it.meds - med else it.meds + med) } },
                        )
                    }
                }
            }
        }
        if (settings.tracks(HealthModules.FERTILITY)) {
            PetaloCard {
                SectionTitle(stringResource(R.string.module_ovulation_test), emoji = "🍼")
                ChipFlow {
                    EmojiChip(stringResource(R.string.module_test_positive), "➕", log.ovulationTest == true, single = true,
                        onClick = { viewModel.edit { it.copy(ovulationTest = if (it.ovulationTest == true) null else true) } })
                    EmojiChip(stringResource(R.string.module_test_negative), "➖", log.ovulationTest == false, single = true,
                        onClick = { viewModel.edit { it.copy(ovulationTest = if (it.ovulationTest == false) null else false) } })
                }
            }
        }
        if (settings.tracks(HealthModules.CHECKUPS)) {
            PetaloCard {
                SectionTitle(stringResource(R.string.module_breast), emoji = "🎀")
                ChipFlow {
                    EmojiChip(stringResource(R.string.module_breast_done), "💗", log.breastCheck,
                        onClick = { viewModel.edit { it.copy(breastCheck = !it.breastCheck) } })
                }
            }
        }
    }
}

/** Aviso rojo cuando lo anotado hoy pide atención médica pronto. */
@Composable
fun UrgentCard(signals: List<HealthSignal>) {
    if (signals.isEmpty()) return
    PetaloCard(container = MaterialTheme.colorScheme.errorContainer) {
        signals.forEach { signal ->
            SectionTitle(signal.title, emoji = signal.emoji)
            Text(signal.body, style = MaterialTheme.typography.bodyLarge)
            if (signal.refs.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.source_label, signal.source), style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun MultiChips(options: List<Option>, selected: List<String>, onChange: (List<String>) -> Unit) {
    ChipFlow {
        options.forEach { option ->
            val on = option.id in selected
            EmojiChip(
                label = option.label,
                emoji = option.emoji,
                selected = on,
                onClick = { onChange(if (on) selected - option.id else selected + option.id) },
            )
        }
    }
}
