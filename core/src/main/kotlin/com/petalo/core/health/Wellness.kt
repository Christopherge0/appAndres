package com.petalo.core.health

import com.petalo.core.model.Settings
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.random.Random

/** Tipo de recordatorio de bienestar que ella puede encender. */
enum class WellnessKind(val id: String, val label: String, val emoji: String) {
    WATER("agua", "Tomar agua", "💧"),
    FOOD("comer", "Comer algo rico", "🍓"),
    MOVE("moverme", "Moverme y estirarme", "🩰"),
    BREATHE("respirar", "Respirar", "🌬️"),
    BREAK("pausa", "Pausitas", "☕"),
    STRESS("estres", "Consejos para el estrés", "👑"),
    ;

    companion object {
        fun fromId(id: String): WellnessKind? = entries.firstOrNull { it.id == id }
    }
}

/** Un recordatorio listo para mostrar, con sus fuentes. */
data class WellnessTip(val kind: WellnessKind, val text: String, val refs: List<Reference>) {
    val source: String get() = References.short(refs)
}

/**
 * Recordatorios de bienestar durante su horario: agua, comida, movimiento, respiracion,
 * pausas y estres. No dan cantidades ni indicaciones medicas.
 */
object Wellness {
    private val texts: Map<WellnessKind, List<String>> = mapOf(
        WellnessKind.WATER to listOf(
            "Hora de un vasito de agua, Pitufa. Tu cuerpo te lo agradece. 💧",
            "Pausa de hidratación: agua fresquita y seguimos brillando. ✨",
            "¿Ya tomaste agua? Tu botellita te extraña. 💖",
            "Un traguito de agua y una sonrisa. Así de fácil se cuida una Pitufita. 💖",
            "Minium, agüita fresca para la jefa más chiquita y más trabajadora. 💧",
            "Abi, tu botella te está mirando feo. Dale un traguito y quedan en paz. 😄",
        ),
        WellnessKind.FOOD to listOf(
            "Minium, ¿ya comiste? Ninguna reunión es más importante que tu almuerzo. 🍓",
            "Hora de comer algo rico y con calma, lejos de la pantalla. 🥗",
            "Una jefa bien comida decide mejor. Date tu ratito para comer. 💕",
            "No te saltes la comida, que tu energía también es parte del negocio. 🌸",
            "Pitufa, una frutita o algo rico te recarga más que otro café. 🍓",
            "Abi, comer con calma también es productivo. Tus ideas lo agradecen. 🥪",
        ),
        WellnessKind.MOVE to listOf(
            "Levántate un ratito: estira brazos, cuello y espalda. 🩰",
            "Llevas rato sentada. Camina un poquito, aunque sea a la cocina y de vuelta. 👟",
            "Mini pausa de movimiento: hombros arriba, hombros abajo, y a seguir. ✨",
            "Estírate como gatita al despertar. Tu espalda te lo agradece. 🐱",
            "Pitufita, ponte de puntitas y estírate hacia el cielo. Ahí ganas unos centímetros extra. 😄",
            "Minium, una vueltita corta y vuelves con la mente más fresca. 🌸",
        ),
        WellnessKind.BREATHE to listOf(
            "Respira conmigo: inhala lento, sostén un poquito y suelta despacio. Repite unas veces. 🌬️",
            "Un minuto para ti: respira hondo por la nariz y suelta por la boca, sin prisa. 🌷",
            "Antes de la próxima tarea, tres respiraciones lentas. Tú marcas el ritmo. 💗",
            "Abi, hombros abajo, mandíbula suelta y una respiración bien lenta. Así. 🌬️",
        ),
        WellnessKind.BREAK to listOf(
            "Pausita de cinco minutos: mira por la ventana y descansa los ojos. ☕",
            "Hasta las jefas necesitan recreo. Tómate un ratito sin pantalla. 🌸",
            "Pausa bonita: un tecito, una canción que te guste y de vuelta. 🎀",
            "Pitufa, cinco minutitos sin celular. El negocio sigue ahí cuando vuelvas. ☕",
        ),
        WellnessKind.STRESS to listOf(
            "Si todo es urgente, nada lo es: elige las tres cosas más importantes de hoy y empieza por una. 👑",
            "Delegar también es liderar. ¿Qué puedes pasarle a alguien de tu equipo hoy? 💼",
            "Decir que no a lo que no cabe es cuidarte a ti y a tu negocio. 💖",
            "Si algo te tiene cargada, cuéntaselo a alguien de confianza. Compartirlo aligera. 🤍",
            "Separa un ratito de hoy solo para ti, sin correos ni pendientes. Te lo mereces. 🌷",
            "Abi, no tienes que resolver todo hoy. Lo importante primero y lo demás con calma. 💗",
            "Pitufita, lo estás haciendo mejor de lo que crees. Un paso a la vez. 🌷",
        ),
    )

    private val refs: Map<WellnessKind, List<Reference>> = mapOf(
        WellnessKind.WATER to listOf(References.NHS_WATER),
        WellnessKind.FOOD to listOf(References.NHS_EATWELL),
        WellnessKind.MOVE to listOf(References.WHO_ACTIVITY),
        WellnessKind.BREATHE to listOf(References.NHS_BREATHING),
        WellnessKind.BREAK to listOf(References.NHS_STRESS, References.WHO_WORK),
        WellnessKind.STRESS to listOf(References.NHS_STRESS, References.WHO_STRESS, References.WHO_WORK),
    )

    fun enabledKinds(settings: Settings): List<WellnessKind> = settings.wellness.mapNotNull(WellnessKind::fromId)

    private fun window(settings: Settings): Pair<Int, Int> {
        val start = settings.wellnessStart.coerceIn(0, 23)
        val end = settings.wellnessEnd.coerceIn(start, 23)
        return start to end
    }

    /** Horas fijas del dia en que toca un recordatorio (modo con horario fijo). */
    fun slots(settings: Settings): List<Int> {
        val (start, end) = window(settings)
        val every = settings.wellnessEveryHours.coerceIn(1, 6)
        return (start..end step every).toList()
    }

    /**
     * Proxima hora en que toca avisar, o null si no hay nada encendido.
     * En modo espontaneo la espera varia entre la mitad y una vez y media de la frecuencia
     * elegida, con minutos al azar, siempre dentro de su horario.
     */
    fun nextRun(settings: Settings, now: LocalDateTime, random: Random = Random.Default): LocalDateTime? {
        if (enabledKinds(settings).isEmpty()) return null
        val (start, end) = window(settings)
        if (!settings.wellnessRandom) {
            val today = now.toLocalDate()
            slots(settings).map { today.atTime(LocalTime.of(it, 0)) }
                .firstOrNull { it.isAfter(now.plusSeconds(30)) }
                ?.let { return it }
            return today.plusDays(1).atTime(LocalTime.of(slots(settings).first(), 0))
        }
        val everyMinutes = settings.wellnessEveryHours.coerceIn(1, 6) * 60
        val windowStart = now.toLocalDate().atTime(LocalTime.of(start, 0))
        val windowEnd = now.toLocalDate().atTime(LocalTime.of(end, 59))
        val base = if (now.isBefore(windowStart)) windowStart else now
        val wait = random.nextInt(everyMinutes / 2, everyMinutes * 3 / 2 + 1).toLong()
        val candidate = if (now.isBefore(windowStart)) base.plusMinutes(random.nextInt(0, 60).toLong()) else base.plusMinutes(wait)
        if (!candidate.isAfter(windowEnd)) return candidate
        return now.toLocalDate().plusDays(1).atTime(LocalTime.of(start, 0)).plusMinutes(random.nextInt(0, 60).toLong())
    }

    /**
     * Elige el recordatorio de una hora. Cerca del almuerzo y de la cena va el de comer
     * si esta encendido; el resto del dia se elige al azar entre los demas tipos, sin repetir
     * el ultimo tipo ni el ultimo texto.
     */
    fun tipFor(
        settings: Settings,
        hour: Int,
        random: Random = Random.Default,
        lastKind: WellnessKind? = null,
        lastText: String? = null,
    ): WellnessTip? {
        val kinds = enabledKinds(settings)
        if (kinds.isEmpty()) return null
        val mealTime = hour in 12..13 || hour in 18..19
        val kind = if (mealTime && WellnessKind.FOOD in kinds && lastKind != WellnessKind.FOOD) {
            WellnessKind.FOOD
        } else {
            val others = kinds.filter { it != WellnessKind.FOOD }.ifEmpty { kinds }
            val fresh = others.filter { it != lastKind }.ifEmpty { others }
            fresh[random.nextInt(fresh.size)]
        }
        val list = texts.getValue(kind)
        val options = list.filter { it != lastText }.ifEmpty { list }
        return WellnessTip(kind, options[random.nextInt(options.size)], refs.getValue(kind))
    }

    fun textsOf(kind: WellnessKind): List<String> = texts.getValue(kind)
}
