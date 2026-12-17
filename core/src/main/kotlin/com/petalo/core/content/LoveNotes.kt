package com.petalo.core.content

import com.petalo.core.model.AppData
import com.petalo.core.model.Catalog
import com.petalo.core.prediction.CyclePredictor
import java.time.LocalDate

/** Momento del dia para el que se escribio un mensaje especial. */
enum class NoteMoment(val key: String) {
    PERIOD("regla"),
    PAIN("dolor"),
    SYMPTOMS("sintomas"),
    LOW("animo_bajo"),
    GOOD("dia_bueno"),
    ANY("cualquier_dia"),
    ;

    companion object {
        fun fromKey(key: String): NoteMoment? = entries.firstOrNull { it.key == key.trim().lowercase() }
    }
}

/** Mensajes especiales leidos del archivo editable, agrupados por momento. */
data class LoveNoteBook(
    val from: String = "",
    val notes: Map<NoteMoment, List<String>> = emptyMap(),
) {
    val isEmpty: Boolean get() = notes.values.all { it.isEmpty() }

    /**
     * Elige un mensaje para el momento indicado. Si ese momento no tiene mensajes,
     * usa los de cualquier dia. [seed] hace que el mensaje cambie de un dia a otro.
     */
    fun pick(moment: NoteMoment, seed: Int): String? {
        val list = notes[moment].orEmpty().ifEmpty { notes[NoteMoment.ANY].orEmpty() }
        if (list.isEmpty()) return null
        return list[Math.floorMod(seed, list.size)]
    }
}

/**
 * Lee el archivo de mensajes especiales y decide cual corresponde a cada dia.
 *
 * Formato del archivo:
 * - Las lineas que empiezan con # son comentarios.
 * - "de: Nombre" define quien firma.
 * - Un encabezado entre corchetes, por ejemplo [regla], abre una seccion.
 * - Cada linea no vacia dentro de una seccion es un mensaje.
 */
object LoveNotes {
    private val predictor = CyclePredictor()
    private const val MAX_LENGTH = 400

    fun parse(text: String): LoveNoteBook {
        var from = ""
        var current: NoteMoment? = null
        val notes = mutableMapOf<NoteMoment, MutableList<String>>()
        text.lineSequence().map { it.trim() }.forEach { line ->
            when {
                line.isEmpty() || line.startsWith("#") -> Unit
                line.startsWith("[") && line.endsWith("]") ->
                    current = NoteMoment.fromKey(line.removePrefix("[").removeSuffix("]"))
                line.lowercase().startsWith("de:") -> from = line.substringAfter(':').trim().take(40)
                current != null -> notes.getOrPut(current!!) { mutableListOf() }.add(line.take(MAX_LENGTH))
            }
        }
        return LoveNoteBook(from, notes)
    }

    /** El momento se decide con lo que ella anoto hoy y con su ciclo. */
    fun momentFor(data: AppData, today: LocalDate): NoteMoment {
        val log = data.logFor(today)
        val inPeriod = predictor.predict(data, today)?.inPeriod == true
        return when {
            // Con dolor fuerte va primero el mensaje de dolor; los chistes se quedan para otro dia.
            log.pain >= 3 || log.headache >= 3 -> NoteMoment.PAIN
            CareMessages.isLow(log.mood) -> NoteMoment.LOW
            log.pain >= 2 || log.headache >= 2 -> NoteMoment.PAIN
            log.symptoms.any { id -> Catalog.autoimmuneSymptoms.any { it.id == id } } -> NoteMoment.SYMPTOMS
            inPeriod -> NoteMoment.PERIOD
            log.mood in setOf("feliz", "tranquila", "energia") -> NoteMoment.GOOD
            else -> NoteMoment.ANY
        }
    }

    fun seedFor(today: LocalDate): Int = today.year * 400 + today.dayOfYear

    /** Mensaje que corresponde a un dia concreto, el mismo que se muestra ese dia. */
    fun noteFor(book: LoveNoteBook, data: AppData, day: LocalDate): String? =
        book.pick(momentFor(data, day), seedFor(day))

    /**
     * Mensajes de dias anteriores, del mas reciente al mas antiguo, desde [since].
     * Se calculan con la misma regla del dia, asi que no hace falta guardarlos.
     * Un texto repetido aparece una sola vez, con su fecha mas reciente.
     */
    fun history(book: LoveNoteBook, data: AppData, today: LocalDate, since: LocalDate, limit: Int = 60): List<PastNote> {
        val seen = mutableSetOf<String>()
        noteFor(book, data, today)?.let { seen += it }
        val result = mutableListOf<PastNote>()
        var day = today.minusDays(1)
        var steps = 0
        while (!day.isBefore(since) && steps < limit) {
            noteFor(book, data, day)?.let { if (seen.add(it)) result += PastNote(day, it) }
            day = day.minusDays(1)
            steps++
        }
        return result
    }
}

/** Mensaje que ya le salio un dia anterior. */
data class PastNote(val date: LocalDate, val text: String)
