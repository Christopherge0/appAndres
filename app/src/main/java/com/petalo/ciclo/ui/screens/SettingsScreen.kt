package com.petalo.ciclo.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.petalo.ciclo.R
import com.petalo.ciclo.ui.components.LocalMascotInset
import com.petalo.ciclo.data.backup.BackupManager
import com.petalo.ciclo.domain.HealthSyncResult
import com.petalo.ciclo.ui.LockGuard
import com.petalo.ciclo.ui.components.ConfirmDialog
import com.petalo.ciclo.ui.components.PetaloCard
import com.petalo.ciclo.ui.components.SectionTitle
import com.petalo.ciclo.ui.components.SoftButton
import com.petalo.ciclo.ui.viewmodel.PetaloViewModelFactory
import com.petalo.ciclo.ui.viewmodel.SettingsEvent
import com.petalo.ciclo.ui.viewmodel.SettingsViewModel
import com.petalo.core.model.AppData
import com.petalo.core.model.ThemeMode
import kotlinx.coroutines.launch
import com.petalo.core.util.Dates
import java.time.LocalDate
import java.util.Locale

private enum class TimeTarget { PILL, LOG, CHEER }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(factory: PetaloViewModelFactory, data: AppData, onPinSet: () -> Unit) {
    val viewModel: SettingsViewModel = viewModel(factory = factory)
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val s = settings ?: data.settings
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showPin by rememberSaveable { mutableStateOf(false) }
    var confirmWipe by rememberSaveable { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<android.net.Uri?>(null) }
    var timeTarget by rememberSaveable { mutableStateOf<TimeTarget?>(null) }

    val msgExported = stringResource(R.string.settings_export_done)
    val msgImported = stringResource(R.string.settings_import_done)
    val msgImportError = stringResource(R.string.settings_import_error)
    val msgHealthMissing = stringResource(R.string.settings_health_missing)
    val msgHealthDenied = stringResource(R.string.settings_health_denied)
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            val text = when (event) {
                SettingsEvent.Exported -> msgExported
                SettingsEvent.Imported -> msgImported
                SettingsEvent.ImportFailed -> msgImportError
                is SettingsEvent.Health -> when (val r = event.result) {
                    is HealthSyncResult.Done -> context.getString(R.string.settings_health_result, r.sleepDays, r.periods)
                    HealthSyncResult.Unavailable -> msgHealthMissing
                    HealthSyncResult.NoPermission, HealthSyncResult.Failed -> msgHealthDenied
                }
            }
            snackbar.showSnackbar(text)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BackupManager.MIME)) { uri ->
        uri?.let(viewModel::export)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        pendingImport = uri
    }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val healthLauncher = rememberLauncherForActivityResult(viewModel.healthContract()) { granted ->
        if (granted.containsAll(viewModel.healthPermissions)) {
            viewModel.update { it.copy(healthConnect = true) }
            viewModel.syncHealth()
        } else {
            scope.launch { snackbar.showSnackbar(msgHealthDenied) }
        }
    }

    fun askNotifications() {
        if (Build.VERSION.SDK_INT >= 33) {
            LockGuard.skipNextLock()
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = LocalMascotInset.current)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Perfil
            PetaloCard {
                SectionTitle(stringResource(R.string.settings_profile), emoji = "👑")
                var name by remember { mutableStateOf(s.name) }
                LaunchedEffect(name) {
                    kotlinx.coroutines.delay(500)
                    if (name.trim() != s.name) viewModel.update { it.copy(name = name.trim().take(30)) }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(30) },
                    label = { Text(stringResource(R.string.settings_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.settings_default_cycle, s.defaultCycle))
                Slider(
                    value = s.defaultCycle.toFloat(),
                    onValueChange = { v -> viewModel.update { it.copy(defaultCycle = v.toInt()) } },
                    valueRange = 21f..45f,
                    steps = 23,
                )
                Text(stringResource(R.string.settings_default_period, s.defaultPeriod))
                Slider(
                    value = s.defaultPeriod.toFloat(),
                    onValueChange = { v -> viewModel.update { it.copy(defaultPeriod = v.toInt()) } },
                    valueRange = 2f..10f,
                    steps = 7,
                )
            }

            // Pantalla
            PetaloCard {
                SectionTitle(stringResource(R.string.settings_display), emoji = "🎨")
                SwitchRow(stringResource(R.string.settings_show_fertility), s.showFertility) { v -> viewModel.update { it.copy(showFertility = v) } }
                SwitchRow(stringResource(R.string.settings_partner_mode), s.partnerMode) { v -> viewModel.update { it.copy(partnerMode = v) } }
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                val modes = listOf(
                    ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                    ThemeMode.LIGHT to stringResource(R.string.theme_light),
                    ThemeMode.DARK to stringResource(R.string.theme_dark),
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { i, (mode, label) ->
                        SegmentedButton(
                            selected = s.theme == mode,
                            onClick = { viewModel.update { it.copy(theme = mode) } },
                            shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                            // Sin la palomita para que "Automático" quepa entero.
                            icon = {},
                        ) { Text(label, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium) }
                    }
                }
            }

            ModulesSettingsCard(s) { change -> viewModel.update(change) }
            MyHealthSettingsCard(s) { change -> viewModel.update(change) }
            LoveNotesSettingsCard(s, { change -> viewModel.update(change) }, ::askNotifications)
            WellnessSettingsCard(s, { change -> viewModel.update(change) }, ::askNotifications)
            MascotSettingsCard(s) { change -> viewModel.update(change) }

            // Recordatorios
            PetaloCard {
                SectionTitle(stringResource(R.string.settings_reminders), emoji = "⏰")
                val container = (context.applicationContext as com.petalo.ciclo.PetaloApp).container
                if ((s.remindPeriod || s.remindPill || s.remindLog || s.cheerDaily || s.phaseTips || s.moodSupport) &&
                    !container.notifications.canNotify()
                ) {
                    Text(
                        stringResource(R.string.settings_notifications_off),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                SwitchRow(stringResource(R.string.settings_remind_period), s.remindPeriod) { v ->
                    if (v) askNotifications()
                    viewModel.update { it.copy(remindPeriod = v) }
                }
                if (s.remindPeriod) {
                    Text(stringResource(R.string.settings_remind_days, s.remindPeriodDaysBefore))
                    Slider(
                        value = s.remindPeriodDaysBefore.toFloat(),
                        onValueChange = { v -> viewModel.update { it.copy(remindPeriodDaysBefore = v.toInt()) } },
                        valueRange = 1f..7f,
                        steps = 5,
                    )
                }
                SwitchRow(stringResource(R.string.settings_remind_pill), s.remindPill) { v ->
                    if (v) askNotifications()
                    viewModel.update { it.copy(remindPill = v) }
                }
                if (s.remindPill) {
                    TextButton(onClick = { timeTarget = TimeTarget.PILL }) {
                        Text(stringResource(R.string.settings_time, hhmm(s.pillHour, s.pillMinute)))
                    }
                }
                SwitchRow(stringResource(R.string.settings_remind_log), s.remindLog) { v ->
                    if (v) askNotifications()
                    viewModel.update { it.copy(remindLog = v) }
                }
                if (s.remindLog) {
                    TextButton(onClick = { timeTarget = TimeTarget.LOG }) {
                        Text(stringResource(R.string.settings_time, hhmm(s.logHour, s.logMinute)))
                    }
                    FrequencyRow(s.logEveryDays) { v -> viewModel.update { it.copy(logEveryDays = v) } }
                }
            }

            // Mensajitos de cariño: ella elige cuáles y cada cuánto.
            PetaloCard {
                SectionTitle(stringResource(R.string.settings_care), emoji = "💌")
                SwitchRow(stringResource(R.string.settings_cheer), s.cheerDaily) { v ->
                    if (v) askNotifications()
                    viewModel.update { it.copy(cheerDaily = v) }
                }
                if (s.cheerDaily) {
                    TextButton(onClick = { timeTarget = TimeTarget.CHEER }) {
                        Text(stringResource(R.string.settings_time, hhmm(s.cheerHour, 0)))
                    }
                    FrequencyRow(s.cheerEveryDays) { v -> viewModel.update { it.copy(cheerEveryDays = v) } }
                }
                SwitchRow(stringResource(R.string.settings_phase_tips), s.phaseTips) { v ->
                    if (v) askNotifications()
                    viewModel.update { it.copy(phaseTips = v) }
                }
                if (s.phaseTips) {
                    SwitchRow(stringResource(R.string.settings_phase_daily), s.phaseTipsDaily) { v ->
                        viewModel.update { it.copy(phaseTipsDaily = v) }
                    }
                }
                SwitchRow(stringResource(R.string.settings_mood_support), s.moodSupport) { v ->
                    if (v) askNotifications()
                    viewModel.update { it.copy(moodSupport = v) }
                }
                Text(
                    stringResource(if (s.hasPin) R.string.settings_care_private_pin else R.string.settings_care_private),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Seguridad
            PetaloCard {
                SectionTitle(stringResource(R.string.settings_security), emoji = "🔒")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftButton(
                        stringResource(if (s.hasPin) R.string.settings_pin_change else R.string.settings_pin_set),
                        onClick = { showPin = true },
                        modifier = Modifier.weight(1f),
                    )
                    if (s.hasPin) {
                        SoftButton(stringResource(R.string.settings_pin_remove), onClick = { viewModel.removePin() }, Modifier.weight(1f))
                    }
                }
                if (s.hasPin && BiometricHelper.canUse(context)) {
                    SwitchRow(stringResource(R.string.settings_biometric), s.useBiometric) { v -> viewModel.update { it.copy(useBiometric = v) } }
                }
            }

            // Galaxy Watch y Samsung Health
            PetaloCard {
                SectionTitle(stringResource(R.string.settings_devices), emoji = "⌚")
                SwitchRow(stringResource(R.string.settings_watch), s.watchSync) { v -> viewModel.update { it.copy(watchSync = v) } }
                Text(stringResource(R.string.settings_watch_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                SwitchRow(stringResource(R.string.settings_health), s.healthConnect) { v ->
                    when {
                        !v -> viewModel.update { it.copy(healthConnect = false) }
                        !viewModel.healthAvailable -> scope.launch { snackbar.showSnackbar(msgHealthMissing) }
                        else -> {
                            LockGuard.skipNextLock()
                            healthLauncher.launch(viewModel.healthPermissions)
                        }
                    }
                }
                Text(stringResource(R.string.settings_health_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (s.healthConnect) {
                    TextButton(onClick = { viewModel.syncHealth() }) { Text(stringResource(R.string.settings_health_sync)) }
                }
            }

            // Datos
            PetaloCard {
                SectionTitle(stringResource(R.string.settings_data), emoji = "💾")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftButton(stringResource(R.string.settings_export), onClick = {
                        LockGuard.skipNextLock()
                        exportLauncher.launch(BackupManager.suggestedName(LocalDate.now()))
                    }, Modifier.weight(1f))
                    SoftButton(stringResource(R.string.settings_import), onClick = {
                        LockGuard.skipNextLock()
                        importLauncher.launch(arrayOf(BackupManager.MIME, "text/plain", "application/octet-stream"))
                    }, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { confirmWipe = true }) {
                    Text(stringResource(R.string.settings_wipe), color = MaterialTheme.colorScheme.error)
                }
            }

            // Acerca de
            PetaloCard {
                SectionTitle(stringResource(R.string.settings_about), emoji = "🌸")
                Text(stringResource(R.string.settings_privacy_text), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.privacy_rights), style = MaterialTheme.typography.bodySmall)
                s.privacyAccepted?.let {
                    Text(
                        stringResource(R.string.privacy_accepted_on, Dates.long(LocalDate.parse(it))),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(6.dp))
                val version = remember {
                    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "1.0"
                }
                Text(stringResource(R.string.settings_version, version), style = MaterialTheme.typography.labelMedium)
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = LocalMascotInset.current))
    }

    if (showPin) {
        PinSetupDialog(
            onDone = { pin ->
                viewModel.setPin(pin)
                onPinSet()
                showPin = false
            },
            onDismiss = { showPin = false },
        )
    }
    if (confirmWipe) {
        ConfirmDialog(
            title = stringResource(R.string.settings_wipe),
            text = stringResource(R.string.settings_wipe_confirm),
            confirm = stringResource(R.string.delete),
            onConfirm = { viewModel.wipe(); confirmWipe = false },
            onDismiss = { confirmWipe = false },
        )
    }
    pendingImport?.let { uri ->
        ConfirmDialog(
            title = stringResource(R.string.settings_import),
            text = stringResource(R.string.settings_import_confirm),
            confirm = stringResource(R.string.accept),
            onConfirm = { viewModel.import(uri); pendingImport = null },
            onDismiss = { pendingImport = null },
        )
    }
    timeTarget?.let { target ->
        val (h, m) = when (target) {
            TimeTarget.PILL -> s.pillHour to s.pillMinute
            TimeTarget.LOG -> s.logHour to s.logMinute
            TimeTarget.CHEER -> s.cheerHour to 0
        }
        TimeDialog(
            hour = h,
            minute = m,
            onDone = { hour, minute ->
                viewModel.update {
                    when (target) {
                        TimeTarget.PILL -> it.copy(pillHour = hour, pillMinute = minute)
                        TimeTarget.LOG -> it.copy(logHour = hour, logMinute = minute)
                        TimeTarget.CHEER -> it.copy(cheerHour = hour)
                    }
                }
                timeTarget = null
            },
            onDismiss = { timeTarget = null },
        )
    }
}

private fun hhmm(h: Int, m: Int) = String.format(Locale.ROOT, "%02d:%02d", h, m)

/** Cada cuánto: diario, cada 2 días o una vez por semana. */
@Composable
private fun FrequencyRow(everyDays: Int, onChange: (Int) -> Unit) {
    val options = listOf(
        1 to stringResource(R.string.freq_daily),
        2 to stringResource(R.string.freq_two_days),
        7 to stringResource(R.string.freq_weekly),
    )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        options.forEachIndexed { i, (days, label) ->
            SegmentedButton(
                selected = everyDays == days,
                onClick = { onChange(days) },
                shape = SegmentedButtonDefaults.itemShape(i, options.size),
                icon = {},
            ) { Text(label, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium) }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(hour: Int, minute: Int, onDone: (Int, Int) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initialHour = hour, initialMinute = minute)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onDone(state.hour, state.minute) }) { Text(stringResource(R.string.accept)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        text = { TimePicker(state = state) },
    )
}

/** Pide el PIN dos veces antes de guardarlo. */
@Composable
fun PinSetupDialog(onDone: (String) -> Unit, onDismiss: () -> Unit) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<Int?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pin_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PinField(first, { first = it; error = null }, stringResource(R.string.pin_title))
                PinField(second, { second = it; error = null }, stringResource(R.string.pin_repeat))
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = when {
                    !com.petalo.core.security.PinHasher.isValidPin(first) -> R.string.pin_invalid
                    first != second -> R.string.pin_mismatch
                    else -> null
                }
                if (error == null) onDone(first)
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

