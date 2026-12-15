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

    fun decode(text: String): AppData = json.decodeFromString(AppData.serializer(), text)

    /** Igual que [decode] pero sin lanzar errores. */
    fun decodeOrNull(text: String): AppData? = runCatching { decode(text) }.getOrNull()
}
