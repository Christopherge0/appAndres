package com.petalo.core.sync

import com.petalo.core.model.AppData
import kotlinx.serialization.json.Json

/** Convierte los datos a texto JSON y de vuelta (archivo local, respaldo y reloj). */
object DataCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
        coerceInputValues = true
    }

    fun encode(data: AppData): String = json.encodeToString(AppData.serializer(), data)

    fun decode(text: String): AppData = migrate(json.decodeFromString(AppData.serializer(), text))

    /** Pone al día los datos guardados por versiones anteriores. */
    fun migrate(data: AppData): AppData {
        var d = data
        if (d.version < 2) {
            // Antes el aviso de la regla venía apagado; ahora viene activado de fábrica.
            d = d.copy(version = 2, settings = d.settings.copy(remindPeriod = true))
        }
        if (d.version < 3) {
            // Llega "salud de la mujer": los campos nuevos ya traen su valor por defecto.
            d = d.copy(version = 3)
        }
        return d
    }

    /** Igual que [decode] pero sin lanzar errores. */
    fun decodeOrNull(text: String): AppData? = runCatching { decode(text) }.getOrNull()
}
