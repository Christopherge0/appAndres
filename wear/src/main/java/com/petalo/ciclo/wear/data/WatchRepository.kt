package com.petalo.ciclo.wear.data

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.petalo.ciclo.wear.complication.PetaloComplicationService
import com.petalo.ciclo.wear.tile.PetaloTileService
import com.petalo.core.prediction.CyclePredictor
import com.petalo.core.prediction.Prediction
import com.petalo.core.sync.WearProtocol
import com.petalo.core.sync.WearProtocol.ActionType
import com.petalo.core.sync.WearProtocol.WatchAction
import com.petalo.core.sync.WearProtocol.WatchSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate

/**
 * Repositorio del reloj: guarda el último resumen que mandó el teléfono,
 * calcula el ciclo con el mismo núcleo y envía las acciones rápidas.
 */
class WatchRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("petalo_reloj", Context.MODE_PRIVATE)
    private val predictor = CyclePredictor()
    private val state = MutableStateFlow(prefs.getString(KEY, null)?.let(WearProtocol::decodeSnapshot))
    val snapshot: StateFlow<WatchSnapshot?> = state.asStateFlow()

    fun predict(today: LocalDate = LocalDate.now()): Prediction? =
        state.value?.let { predictor.predict(it.toAppData(), today) }

    fun save(json: String?) {
        val decoded = json?.let(WearProtocol::decodeSnapshot)
        prefs.edit().putString(KEY, if (decoded != null) json else null).apply()
        state.value = decoded
        refreshSurfaces()
    }

    /** Lee el resumen guardado en la capa de datos (por si el servicio no corrió). */
    suspend fun pull() {
        runCatching {
            val uri = Uri.Builder().scheme(PutDataRequest.WEAR_URI_SCHEME).path(WearProtocol.DATA_PATH).build()
            val items = Wearable.getDataClient(context).getDataItems(uri).await()
            val json = items.firstOrNull()?.let { DataMapItem.fromDataItem(it).dataMap.getString(WearProtocol.KEY_JSON) }
            items.release()
            if (json != null) save(json)
        }
    }

    /** Envía una acción al teléfono. Devuelve false si no hay teléfono conectado. */
    suspend fun send(action: WatchAction): Boolean {
        val nodes = runCatching { Wearable.getNodeClient(context).connectedNodes.await() }.getOrDefault(emptyList())
        if (nodes.isEmpty()) return false
        val bytes = WearProtocol.encodeAction(action)
        val sent = nodes.map { node ->
            runCatching {
                Wearable.getMessageClient(context).sendMessage(node.id, WearProtocol.ACTION_PATH, bytes).await()
            }.isSuccess
        }
        if (sent.any { it }) applyLocally(action)
        return sent.any { it }
    }

    /** Muestra el cambio al instante; el teléfono luego manda el resumen oficial. */
    private fun applyLocally(action: WatchAction) {
        val current = state.value ?: return
        val updated = when (action.type) {
            ActionType.START_PERIOD, ActionType.END_PERIOD ->
                current.copy(periods = action.toCommand().applyTo(current.toAppData()).periods)
            ActionType.PILL_TAKEN -> current.copy(pillToday = true)
            else -> current
        }
        save(WearProtocol.encodeSnapshot(updated))
    }

    private fun refreshSurfaces() {
        runCatching { TileService.getUpdater(context).requestUpdate(PetaloTileService::class.java) }
        runCatching {
            ComplicationDataSourceUpdateRequester
                .create(context, ComponentName(context, PetaloComplicationService::class.java))
                .requestUpdateAll()
        }
    }

    private companion object {
        const val KEY = "resumen"
    }
}
