package com.petalo.ciclo.data.wear

import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.petalo.ciclo.PetaloApp
import com.petalo.core.sync.WearProtocol
import kotlinx.coroutines.runBlocking

/** Recibe las acciones rápidas que se registran desde el reloj. */
class PhoneWearListenerService : WearableListenerService() {
    override fun onMessageReceived(event: MessageEvent) {
        if (event.path != WearProtocol.ACTION_PATH) return
        val action = WearProtocol.decodeAction(event.data) ?: return
        val facade = (application as PetaloApp).container.facade
        // Este método ya corre en un hilo de fondo, así que se puede esperar aquí.
        runBlocking { facade.handleWatchAction(action) }
    }
}
