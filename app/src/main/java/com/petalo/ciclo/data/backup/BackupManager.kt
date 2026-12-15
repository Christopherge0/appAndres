package com.petalo.ciclo.data.backup

import android.content.Context
import android.net.Uri
import com.petalo.core.model.AppData
import com.petalo.core.sync.DataCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Gestor de respaldos: guarda y lee un archivo JSON donde la persona elija
 * (con el selector de archivos del sistema). La app nunca sube nada a internet.
 */
class BackupManager(context: Context) {
    private val resolver = context.applicationContext.contentResolver

    suspend fun export(data: AppData, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            resolver.openOutputStream(uri, "wt")?.use { it.write(DataCodec.encode(data).encodeToByteArray()) }
                ?: error("sin acceso")
        }.isSuccess
    }

    suspend fun read(uri: Uri): AppData? = withContext(Dispatchers.IO) {
        runCatching {
            resolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
        }.getOrNull()?.let(DataCodec::decodeOrNull)
    }

    companion object {
        const val MIME = "application/json"
        fun suggestedName(date: java.time.LocalDate) = "petalo-respaldo-$date.json"
    }
}
