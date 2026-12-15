package com.petalo.ciclo.wear.data

import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService
import com.petalo.ciclo.wear.watchRepository
import com.petalo.core.sync.WearProtocol

/** Se despierta cuando el teléfono publica un resumen nuevo (o lo borra). */
class WatchDataListenerService : WearableListenerService() {
    override fun onDataChanged(events: DataEventBuffer) {
        events.forEach { event ->
            if (event.dataItem.uri.path != WearProtocol.DATA_PATH) return@forEach
            when (event.type) {
                DataEvent.TYPE_CHANGED -> watchRepository.save(
                    DataMapItem.fromDataItem(event.dataItem).dataMap.getString(WearProtocol.KEY_JSON),
                )
                DataEvent.TYPE_DELETED -> watchRepository.save(null)
            }
        }
    }
}
