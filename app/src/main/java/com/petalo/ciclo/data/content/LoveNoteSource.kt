package com.petalo.ciclo.data.content

import android.content.Context
import com.petalo.core.content.LoveNoteBook
import com.petalo.core.content.LoveNotes

/** Lee una sola vez el archivo editable de mensajes especiales que viene dentro de la app. */
class LoveNoteSource(private val context: Context) {
    val book: LoveNoteBook by lazy {
        runCatching {
            context.assets.open(FILE).bufferedReader(Charsets.UTF_8).use { LoveNotes.parse(it.readText()) }
        }.getOrDefault(LoveNoteBook())
    }

    private companion object {
        const val FILE = "mensajes_para_ella.txt"
    }
}
