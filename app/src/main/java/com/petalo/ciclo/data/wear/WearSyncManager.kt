package com.petalo.ciclo.data.wear

import android.content.Context
import android.net.Uri
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.petalo.core.sync.WearProtocol
import kotlinx.coroutines.tasks.await

/**
 * Gestor de sincronización con el Galaxy Watch (Wear OS).
 * Publica un resumen pequeño en la capa de datos de Google Play services,
 * que viaja por Bluetooth entre el teléfono y el reloj emparejados.
 */
class WearSyncManager(context: Context) {
    private val dataClient = Wearable.getDataClient(context)
    private val nodeClient = Wearable.getNodeClient(context)

    suspend fun publish(snapshot: WearProtocol.WatchSnapshot) {
        runCatching {
            val request = PutDataMapRequest.create(WearProtocol.DATA_PATH).apply {
                dataMap.putString(WearProtocol.KEY_JSON, WearProtocol.encodeSnapshot(snapshot))
                dataMap.putLong(WearProtocol.KEY_TIME, System.currentTimeMillis())
            }.asPutDataRequest().setUrgent()
            dataClient.putDataItem(request).await()
        }
    }

    /** Borra el resumen del reloj cuando se apaga la sincronización. */
    suspend fun clear() {
        runCatching {
            val uri = Uri.Builder().scheme(PutDataRequest.WEAR_URI_SCHEME).path(WearProtocol.DATA_PATH).build()
            dataClient.deleteDataItems(uri).await()
        }
    }

    suspend fun connectedWatches(): Int =
        runCatching { nodeClient.connectedNodes.await().size }.getOrDefault(0)
}
