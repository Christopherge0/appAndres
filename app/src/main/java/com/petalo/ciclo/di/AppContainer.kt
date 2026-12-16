package com.petalo.ciclo.di

import android.content.Context
import com.petalo.ciclo.data.CycleRepository
import com.petalo.ciclo.data.JsonCycleRepository
import com.petalo.ciclo.data.backup.BackupManager
import com.petalo.ciclo.data.content.LoveNoteSource
import com.petalo.ciclo.data.health.HealthConnectManager
import com.petalo.ciclo.data.local.JsonFileDataSource
import com.petalo.ciclo.data.wear.WearSyncManager
import com.petalo.ciclo.domain.CycleFacade
import com.petalo.ciclo.reminders.NotificationFactory
import com.petalo.ciclo.reminders.ReminderScheduler
import com.petalo.core.prediction.CyclePredictor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import com.petalo.ciclo.widget.PetaloWidget

/**
 * Inyección de dependencias manual (Service Locator sencillo).
 * Cada pieza se crea una sola vez y se comparte en toda la app.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    /** Alcance de toda la app para trabajos que no dependen de una pantalla. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val predictor = CyclePredictor()
    val repository: CycleRepository = JsonCycleRepository(JsonFileDataSource(appContext), appScope)
    val notifications = NotificationFactory(appContext)
    val reminders = ReminderScheduler(appContext)
    val backup = BackupManager(appContext)
    val health = HealthConnectManager(appContext)
    val wear = WearSyncManager(appContext)
    val loveNotes = LoveNoteSource(appContext)

    val facade = CycleFacade(
        repository = repository,
        predictor = predictor,
        reminders = reminders,
        backup = backup,
        health = health,
        wear = wear,
        loveNotes = loveNotes,
        scope = appScope,
    )

    fun start() {
        notifications.ensureChannel()
        facade.start()
        // Observador: el widget se actualiza cada vez que cambian los datos.
        appScope.launch {
            repository.data.filterNotNull().distinctUntilChanged().collect { PetaloWidget.refresh(appContext) }
        }
    }
}
