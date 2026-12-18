package com.petalo.ciclo.domain

import android.net.Uri
import com.petalo.ciclo.data.CycleRepository
import com.petalo.ciclo.data.backup.BackupManager
import com.petalo.ciclo.data.content.LoveNoteSource
import com.petalo.ciclo.data.health.BodySummary
import com.petalo.ciclo.data.health.HealthConnectManager
import com.petalo.ciclo.data.wear.WearSyncManager
import com.petalo.ciclo.reminders.ReminderScheduler
import com.petalo.core.editing.CycleCommand
import com.petalo.core.content.LoveNotes
import com.petalo.core.content.NoteMoment
import com.petalo.core.content.PastNote
import com.petalo.core.health.HealthSignal
import com.petalo.core.health.HealthSignals
import com.petalo.core.model.AppData
import com.petalo.core.model.DayLog
import com.petalo.core.model.Period
import com.petalo.core.model.Settings
import com.petalo.core.prediction.CyclePredictor
import com.petalo.core.prediction.Prediction
import com.petalo.core.report.DoctorReportBuilder
import com.petalo.core.security.PinHasher
import com.petalo.core.sync.WearProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Mensaje especial ya elegido para hoy. */
data class LoveNote(val text: String, val from: String)

/** Buzon con el mensaje de hoy, los que ya le salieron y todos los del archivo. */
data class LoveMailbox(
    val from: String,
    val today: String?,
    val past: List<PastNote>,
    val all: Map<NoteMoment, List<String>>,
)

/** Resultado de sincronizar con Health Connect. */
sealed interface HealthSyncResult {
    data class Done(val sleepDays: Int, val periods: Int) : HealthSyncResult
    data object Unavailable : HealthSyncResult
    data object NoPermission : HealthSyncResult
    data object Failed : HealthSyncResult
}

/** Estado de la tarjeta «Tu cuerpo»: datos del Galaxy Watch vía Health Connect. */
sealed interface BodyState {
    /** Health Connect no está o ella no lo activó: la tarjeta no se muestra. */
    data object Off : BodyState
    data object NeedsPermission : BodyState
    data class Ready(val summary: BodySummary) : BodyState
}

/**
 * Patrón Facade: una sola entrada sencilla para las pantallas.
 * Por dentro coordina el repositorio, las predicciones, los recordatorios,
 * los respaldos, Health Connect y el reloj.
 */
class CycleFacade(
    private val repository: CycleRepository,
    private val predictor: CyclePredictor,
    private val reminders: ReminderScheduler,
    private val backup: BackupManager,
    private val health: HealthConnectManager,
    private val wear: WearSyncManager,
    private val loveNotes: LoveNoteSource,
    private val scope: CoroutineScope,
) {
    val data: StateFlow<AppData?> = repository.data

    /** Observadores: cuando cambian los datos se actualizan recordatorios y reloj. */
    fun start() {
        scope.launch {
            data.filterNotNull()
                .map { reminderKey(it.settings) }
                .distinctUntilChanged()
                .collect { reminders.sync(data.value?.settings ?: Settings()) }
        }
        scope.launch {
            data.filterNotNull()
                .map { if (it.settings.watchSync) WearProtocol.snapshotOf(it, LocalDate.now()) else null }
                .distinctUntilChanged()
                .collect { snapshot -> if (snapshot != null) wear.publish(snapshot) else wear.clear() }
        }
    }

    private fun reminderKey(s: Settings) = listOf(
        s.remindPeriod, s.remindPeriodDaysBefore, s.remindPill, s.pillHour, s.pillMinute,
        s.remindLog, s.logHour, s.logMinute, s.logEveryDays,
        s.cheerDaily, s.cheerHour, s.cheerEveryDays, s.phaseTips, s.phaseTipsDaily, s.moodSupport,
        s.remindContraception, s.remindCheckups, s.remindBreastCheck, s.modules,
        s.loveNotes, s.loveNotesNotify, s.loveNotesHour,
        s.wellness, s.wellnessStart, s.wellnessEnd, s.wellnessEveryHours, s.wellnessRandom,
    )

    suspend fun current(): AppData = data.filterNotNull().first()

    fun predict(appData: AppData, today: LocalDate = LocalDate.now()): Prediction? =
        predictor.predict(appData, today)

    fun cycles(appData: AppData) = predictor.cycles(appData)
    fun stats(appData: AppData) = predictor.stats(appData)

    // --- Ciclo -------------------------------------------------------------

    suspend fun startPeriod(date: LocalDate) = repository.execute(CycleCommand.StartPeriod(date))
    suspend fun endPeriod(date: LocalDate) = repository.execute(CycleCommand.EndPeriod(date))
    suspend fun removePeriod(period: Period) = repository.execute(CycleCommand.RemovePeriod(period.start))
    suspend fun toggleExcluded(start: String) = repository.execute(CycleCommand.ToggleExcluded(start))
    suspend fun saveLog(log: DayLog) = repository.execute(CycleCommand.SaveLog(log))
    suspend fun editLog(date: LocalDate, edit: (DayLog) -> DayLog) =
        repository.execute(CycleCommand.EditLog(date, edit))

    suspend fun handleWatchAction(action: WearProtocol.WatchAction) = repository.execute(action.toCommand())

    // --- Salud y mensajes -----------------------------------------------------

    fun healthSignals(appData: AppData, today: LocalDate = LocalDate.now()): List<HealthSignal> =
        HealthSignals().evaluate(appData, today)

    /** Mensaje especial del día según cómo está ella. null si están apagados o no hay mensajes. */
    fun loveNote(appData: AppData, today: LocalDate = LocalDate.now()): LoveNote? {
        if (!appData.settings.loveNotes) return null
        val book = loveNotes.book
        val text = book.pick(LoveNotes.momentFor(appData, today), LoveNotes.seedFor(today)) ?: return null
        return LoveNote(text, book.from)
    }

    /** Los mensajes anteriores cuentan desde el dia en que ella acepto el aviso de privacidad. */
    fun loveMailbox(appData: AppData, today: LocalDate = LocalDate.now()): LoveMailbox? {
        if (!appData.settings.loveNotes) return null
        val book = loveNotes.book
        if (book.isEmpty) return null
        val since = appData.settings.privacyAccepted
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: today
        return LoveMailbox(
            from = book.from,
            today = LoveNotes.noteFor(book, appData, today),
            past = LoveNotes.history(book, appData, today, since),
            all = book.notes,
        )
    }

    suspend fun acceptPrivacy() = repository.updateSettings { it.copy(privacyAccepted = LocalDate.now().toString()) }

    // --- Ajustes -----------------------------------------------------------

    suspend fun updateSettings(change: (Settings) -> Settings) = repository.updateSettings(change)

    suspend fun completeOnboarding(
        name: String,
        lastStart: LocalDate?,
        cycle: Int,
        period: Int,
        showFertility: Boolean,
    ) {
        if (lastStart != null) {
            repository.execute(CycleCommand.StartPeriod(lastStart))
            val end = lastStart.plusDays((period - 1).toLong())
            if (end.isBefore(LocalDate.now())) repository.execute(CycleCommand.EndPeriod(end))
        }
        repository.updateSettings {
            it.copy(
                onboarded = true,
                name = name.trim().take(30),
                defaultCycle = cycle,
                defaultPeriod = period,
                showFertility = showFertility,
            )
        }
    }

    // --- Seguridad ---------------------------------------------------------

    suspend fun setPin(pin: String) {
        val salt = PinHasher.newSalt()
        val hash = PinHasher.hash(pin, salt)
        repository.updateSettings { it.copy(pinHash = hash, pinSalt = salt) }
    }

    suspend fun removePin() =
        repository.updateSettings { it.copy(pinHash = null, pinSalt = null, useBiometric = false) }

    fun verifyPin(settings: Settings, pin: String): Boolean {
        val salt = settings.pinSalt ?: return true
        val hash = settings.pinHash ?: return true
        return PinHasher.matches(pin, salt, hash)
    }

    // --- Datos -------------------------------------------------------------

    suspend fun export(uri: Uri): Boolean = backup.export(current(), uri)

    /** Restaura un respaldo. Conserva el PIN actual para no dejar a nadie afuera. */
    suspend fun import(uri: Uri): Boolean {
        val restored = backup.read(uri) ?: return false
        val pin = current().settings
        repository.replaceAll(
            restored.copy(
                settings = restored.settings.copy(
                    onboarded = true,
                    pinHash = pin.pinHash,
                    pinSalt = pin.pinSalt,
                    useBiometric = pin.useBiometric && pin.hasPin,
                ),
            ),
        )
        return true
    }

    suspend fun wipe() {
        reminders.cancelAll()
        wear.clear()
        repository.wipe()
    }

    fun doctorReport(appData: AppData): String =
        DoctorReportBuilder(appData, LocalDate.now(), predictor).months(6).build()

    // --- Health Connect ----------------------------------------------------

    fun healthAvailable() = health.isAvailable()
    fun healthPermissions() = health.permissions
    fun healthContract() = health.permissionContract()

    suspend fun syncHealth(): HealthSyncResult {
        if (!health.isAvailable()) return HealthSyncResult.Unavailable
        if (!health.hasPermissions()) return HealthSyncResult.NoPermission
        return runCatching {
            val sleep = health.readSleep()
            sleep.forEach { (date, hours) ->
                repository.execute(CycleCommand.EditLog(date) { log -> log.copy(sleepHours = hours) })
            }
            val written = health.writePeriods(current().periods)
            HealthSyncResult.Done(sleep.size, written)
        }.getOrDefault(HealthSyncResult.Failed)
    }

    fun bodyPermissions() = health.bodyPermissions

    suspend fun bodyState(): BodyState {
        if (!health.isAvailable() || !current().settings.healthConnect) return BodyState.Off
        if (health.grantedBodyPermissions().isEmpty()) return BodyState.NeedsPermission
        importBloodPressure()
        return runCatching { BodyState.Ready(health.readBody()) }.getOrDefault(BodyState.Ready(BodySummary()))
    }

    /**
     * Pasa al Diario la presión que el reloj o un tensiómetro dejaron en Health Connect.
     * No pisa una presión que ella escribió a mano.
     */
    suspend fun importBloodPressure(): Int {
        if (!health.isAvailable() || !current().settings.healthConnect) return 0
        val readings = runCatching { health.readBloodPressure() }.getOrDefault(emptyMap())
        var added = 0
        readings.forEach { (date, value) ->
            val log = current().logFor(date)
            if (!log.hasBloodPressure || log.bpImported) {
                if (log.bpSystolic != value.first || log.bpDiastolic != value.second) {
                    repository.execute(
                        CycleCommand.EditLog(date) { it.copy(bpSystolic = value.first, bpDiastolic = value.second, bpImported = true) },
                    )
                    added++
                }
            }
        }
        return added
    }

    suspend fun connectedWatches() = wear.connectedWatches()
}
