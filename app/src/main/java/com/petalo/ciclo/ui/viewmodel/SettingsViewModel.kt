package com.petalo.ciclo.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.petalo.ciclo.domain.CycleFacade
import com.petalo.ciclo.domain.HealthSyncResult
import com.petalo.core.model.Settings
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Mensajes cortos que la pantalla muestra en un aviso inferior. */
sealed interface SettingsEvent {
    data object Exported : SettingsEvent
    data object Imported : SettingsEvent
    data object ImportFailed : SettingsEvent
    data class Health(val result: HealthSyncResult) : SettingsEvent
}

class SettingsViewModel(private val facade: CycleFacade) : ViewModel() {
    val settings: StateFlow<Settings?> = facade.data.filterNotNull().map { it.settings }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _events = MutableSharedFlow<SettingsEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<SettingsEvent> = _events

    val healthAvailable: Boolean get() = facade.healthAvailable()
    val healthPermissions: Set<String> get() = facade.healthPermissions()
    fun healthContract() = facade.healthContract()

    fun update(change: (Settings) -> Settings) = viewModelScope.launch { facade.updateSettings(change) }

    fun setPin(pin: String) = viewModelScope.launch { facade.setPin(pin) }
    fun removePin() = viewModelScope.launch { facade.removePin() }

    fun export(uri: Uri) = viewModelScope.launch {
        if (facade.export(uri)) _events.emit(SettingsEvent.Exported)
    }

    fun import(uri: Uri) = viewModelScope.launch {
        _events.emit(if (facade.import(uri)) SettingsEvent.Imported else SettingsEvent.ImportFailed)
    }

    fun wipe() = viewModelScope.launch { facade.wipe() }

    fun syncHealth() = viewModelScope.launch {
        _events.emit(SettingsEvent.Health(facade.syncHealth()))
    }
}
