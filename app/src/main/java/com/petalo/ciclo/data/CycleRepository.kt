package com.petalo.ciclo.data

import com.petalo.ciclo.data.local.JsonFileDataSource
import com.petalo.core.editing.CycleCommand
import com.petalo.core.model.AppData
import com.petalo.core.model.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Patrón Repository: la única puerta a los datos guardados.
 * Las pantallas observan [data] y cambian todo a través de comandos.
 */
interface CycleRepository {
    /** null mientras se lee el archivo por primera vez. */
    val data: StateFlow<AppData?>
    suspend fun execute(command: CycleCommand)
    suspend fun updateSettings(change: (Settings) -> Settings)
    suspend fun replaceAll(newData: AppData)
    suspend fun wipe()
}

class JsonCycleRepository(
    private val source: JsonFileDataSource,
    scope: CoroutineScope,
) : CycleRepository {
    private val state = MutableStateFlow<AppData?>(null)
    override val data: StateFlow<AppData?> = state.asStateFlow()
    private val mutex = Mutex()

    init {
        scope.launch { mutex.withLock { state.value = source.read() } }
    }

    private suspend fun mutate(change: (AppData) -> AppData) = mutex.withLock {
        val current = state.value ?: source.read()
        val next = change(current)
        if (next != current) {
            source.write(next)
            state.update { next }
        }
    }

    override suspend fun execute(command: CycleCommand) = mutate { command.applyTo(it) }

    override suspend fun updateSettings(change: (Settings) -> Settings) =
        mutate { it.copy(settings = change(it.settings)) }

    override suspend fun replaceAll(newData: AppData) = mutate { newData }

    override suspend fun wipe() = mutex.withLock {
        source.delete()
        state.value = AppData()
    }
}
