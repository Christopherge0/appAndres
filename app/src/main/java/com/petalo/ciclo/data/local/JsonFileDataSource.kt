package com.petalo.ciclo.data.local

import android.content.Context
import android.util.AtomicFile
import com.petalo.core.model.AppData
import com.petalo.core.sync.DataCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Fuente de datos local: un archivo JSON privado dentro de la app.
 * AtomicFile evita que un cierre a medias deje el archivo dañado.
 */
class JsonFileDataSource(context: Context) {
    private val file = AtomicFile(File(context.filesDir, FILE_NAME))

    suspend fun read(): AppData = withContext(Dispatchers.IO) {
        if (!file.baseFile.exists()) return@withContext AppData()
        val text = runCatching { file.readFully().decodeToString() }.getOrNull()
        text?.let(DataCodec::decodeOrNull) ?: AppData()
    }

    suspend fun write(data: AppData) = withContext(Dispatchers.IO) {
        val out = file.startWrite()
        try {
            out.write(DataCodec.encode(data).encodeToByteArray())
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
            throw e
        }
    }

    suspend fun delete() = withContext(Dispatchers.IO) { file.delete() }

    private companion object {
        const val FILE_NAME = "petalo.json"
    }
}
