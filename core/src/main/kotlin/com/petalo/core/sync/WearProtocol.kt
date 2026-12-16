package com.petalo.core.sync

import com.petalo.core.editing.CycleCommand
import com.petalo.core.model.AppData
import com.petalo.core.model.Period
import com.petalo.core.model.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

/**
 * Lo que viaja entre el teléfono y el reloj. El teléfono manda solo lo necesario
 * para calcular el día del ciclo; el reloj manda acciones rápidas.
 */
object WearProtocol {
    const val DATA_PATH = "/petalo/resumen"
    const val ACTION_PATH = "/petalo/accion"
    const val KEY_JSON = "json"
    const val KEY_TIME = "ts"

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Serializable
    data class WatchSnapshot(
        val periods: List<Period>,
        val defaultCycle: Int,
        val defaultPeriod: Int,
        val showFertility: Boolean,
        val name: String,
        val pillToday: Boolean = false,
        val pillReminder: Boolean = false,
    ) {
        fun toAppData(): AppData = AppData(
            periods = periods,
            settings = Settings(
                onboarded = true,
                name = name,
                defaultCycle = defaultCycle,
                defaultPeriod = defaultPeriod,
                showFertility = showFertility,
            ),
        )
    }

    enum class ActionType { START_PERIOD, END_PERIOD, PILL_TAKEN, MOOD, PAIN, FLOW, HEADACHE }

    @Serializable
    data class WatchAction(val type: ActionType, val date: String, val value: String? = null) {
        /** Factory method: traduce la acción del reloj a un comando del núcleo. */
        fun toCommand(): CycleCommand {
            val day = LocalDate.parse(date)
            return when (type) {
                ActionType.START_PERIOD -> CycleCommand.StartPeriod(day)
                ActionType.END_PERIOD -> CycleCommand.EndPeriod(day)
                ActionType.PILL_TAKEN -> CycleCommand.EditLog(day) { it.copy(pillTaken = true) }
                ActionType.MOOD -> CycleCommand.EditLog(day) { it.copy(mood = value) }
                ActionType.PAIN -> CycleCommand.EditLog(day) { it.copy(pain = value?.toIntOrNull()?.coerceIn(0, 3) ?: 0) }
                ActionType.FLOW -> CycleCommand.EditLog(day) { it.copy(flow = value?.toIntOrNull()?.coerceIn(0, 4) ?: 0) }
                ActionType.HEADACHE -> CycleCommand.EditLog(day) { it.copy(headache = value?.toIntOrNull()?.coerceIn(0, 3) ?: 0) }
            }
        }
    }

    fun snapshotOf(data: AppData, today: LocalDate): WatchSnapshot = WatchSnapshot(
        periods = data.periods.sortedBy { it.start }.takeLast(12),
        defaultCycle = data.settings.defaultCycle,
        defaultPeriod = data.settings.defaultPeriod,
        showFertility = data.settings.showFertility,
        name = data.settings.name,
        pillToday = data.logFor(today).pillTaken,
        pillReminder = data.settings.remindPill,
    )

    fun encodeSnapshot(s: WatchSnapshot): String = json.encodeToString(WatchSnapshot.serializer(), s)
    fun decodeSnapshot(text: String): WatchSnapshot? =
        runCatching { json.decodeFromString(WatchSnapshot.serializer(), text) }.getOrNull()

    fun encodeAction(a: WatchAction): ByteArray = json.encodeToString(WatchAction.serializer(), a).toByteArray()
    fun decodeAction(bytes: ByteArray): WatchAction? =
        runCatching { json.decodeFromString(WatchAction.serializer(), String(bytes)) }.getOrNull()
}
