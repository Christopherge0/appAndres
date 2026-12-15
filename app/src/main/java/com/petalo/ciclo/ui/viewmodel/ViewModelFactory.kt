package com.petalo.ciclo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.petalo.ciclo.PetaloApp

/**
 * Patrón Factory para los ViewModels: cada pantalla recibe la fachada
 * desde el contenedor, sin crear dependencias por su cuenta.
 */
class PetaloViewModelFactory : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val app = checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]) as PetaloApp
        val facade = app.container.facade
        return when {
            modelClass.isAssignableFrom(MainViewModel::class.java) -> MainViewModel(facade)
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> HomeViewModel(facade)
            modelClass.isAssignableFrom(CalendarViewModel::class.java) -> CalendarViewModel(facade)
            modelClass.isAssignableFrom(LogViewModel::class.java) -> LogViewModel(facade)
            modelClass.isAssignableFrom(StatsViewModel::class.java) -> StatsViewModel(facade)
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(facade)
            else -> error("ViewModel desconocido: ${modelClass.name}")
        } as T
    }
}
