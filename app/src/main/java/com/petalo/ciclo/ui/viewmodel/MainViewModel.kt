package com.petalo.ciclo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.petalo.ciclo.domain.CycleFacade
import com.petalo.core.model.AppData
import com.petalo.core.model.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Estado general de la app: qué pantalla raíz se muestra. */
sealed interface AppUiState {
    data object Loading : AppUiState
    data object Onboarding : AppUiState
    data class Locked(val settings: Settings) : AppUiState
    /** Aviso de privacidad pendiente de aceptar (Ley 8968 de Costa Rica). */
    data object Privacy : AppUiState
    data class Ready(val data: AppData) : AppUiState
}

class MainViewModel(private val facade: CycleFacade) : ViewModel() {
    private val unlocked = MutableStateFlow(false)

    val state: StateFlow<AppUiState> = combine(facade.data, unlocked) { data, open ->
        when {
            data == null -> AppUiState.Loading
            !data.settings.onboarded -> AppUiState.Onboarding
            data.settings.hasPin && !open -> AppUiState.Locked(data.settings)
            data.settings.privacyAccepted == null -> AppUiState.Privacy
            else -> AppUiState.Ready(data)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AppUiState.Loading)

    fun tryUnlock(settings: Settings, pin: String): Boolean {
        val ok = facade.verifyPin(settings, pin)
        if (ok) unlocked.value = true
        return ok
    }

    fun unlockWithBiometric() { unlocked.value = true }

    /** Se llama al salir de la app: si hay PIN, la próxima vez se pide otra vez. */
    fun lock() { unlocked.value = false }

    /** Después de poner un PIN nuevo no hace falta pedirlo en esta misma sesión. */
    fun keepUnlocked() { unlocked.value = true }

    fun acceptPrivacy() = viewModelScope.launch { facade.acceptPrivacy() }

    /** Si no acepta, se borra todo y la app vuelve al inicio sin datos. */
    fun declinePrivacy() = viewModelScope.launch { facade.wipe() }

    fun completeOnboarding(name: String, lastStart: LocalDate?, cycle: Int, period: Int, fertility: Boolean) {
        viewModelScope.launch {
            unlocked.value = true
            facade.completeOnboarding(name, lastStart, cycle, period, fertility)
        }
    }
}
