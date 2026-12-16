package com.petalo.core.content

import com.petalo.core.model.DayLog

/** Estado de Ululette según lo que ella anotó hoy. */
enum class MascotMood {
    /** Todavía no anota nada hoy. */
    CURIOUS,
    HAPPY,
    CALM,
    /** Sensible o irritable: compañía tranquila, sin insistir. */
    GENTLE,
    LOW,
    PAIN,
    PERIOD,
    SLEEPY,
    NIGHT,
}

/**
 * Mascota de la app. Elige el estado con una cadena de reglas en orden de prioridad
 * y devuelve frases cortas para la burbuja. No usa datos fuera del dispositivo.
 */
object Mascot {
    const val NAME = "Ululette"

    private val happyMoods = setOf("feliz", "tranquila", "energia")
    private val gentleMoods = setOf("sensible", "irritable")

    fun moodFor(log: DayLog?, inPeriod: Boolean, hour: Int): MascotMood {
        val pain = maxOf(log?.pain ?: 0, log?.headache ?: 0)
        return when {
            hour >= 22 || hour < 6 -> MascotMood.NIGHT
            pain >= 2 -> MascotMood.PAIN
            CareMessages.isLow(log?.mood) -> MascotMood.LOW
            log?.mood in gentleMoods -> MascotMood.GENTLE
            inPeriod -> MascotMood.PERIOD
            (log?.sleepHours ?: 8f) < 6f || log?.energy == 1 -> MascotMood.SLEEPY
            log?.mood in happyMoods -> MascotMood.HAPPY
            log?.mood == null -> MascotMood.CURIOUS
            else -> MascotMood.CALM
        }
    }

    private val lines: Map<MascotMood, List<String>> = mapOf(
        MascotMood.CURIOUS to listOf(
            "Miau, ¿cómo te sientes hoy? Tócame y lo anotamos juntas. 🐾",
            "Estoy curiosa: ¿qué tal tu día? Tócame y me cuentas.",
            "Aquí sentadita esperando a que me digas cómo estás. 💕",
        ),
        MascotMood.HAPPY to listOf(
            "¡Prrr! Hoy te ves feliz y yo ronroneo contigo. 💖",
            "Qué rico verte así. Me dan ganas de jugar. 🧶",
            "Hoy brillas, Abi. Yo te aplaudo con mis patitas. ✨",
        ),
        MascotMood.CALM to listOf(
            "Aquí estoy, acompañándote tranquilita. 🌸",
            "Me arreglo los bigotes mientras tú conquistas el día. 💅",
            "Un ratito de calma nos cae bien a las dos.",
        ),
        MascotMood.GENTLE to listOf(
            "Hoy te doy tu espacio, pero me quedo cerquita. 🤍",
            "No tienes que estar bien todo el tiempo. Yo me quedo aquí.",
            "Si quieres, te hago compañía calladita.",
        ),
        MascotMood.LOW to listOf(
            "Cuando una gata parpadea despacio quiere decir que te quiere. Mírame. 🤍",
            "Hoy me acurruco a tu lado. No estás sola.",
            "Respira conmigo un ratito: inhala... exhala... 🐾",
        ),
        MascotMood.PAIN to listOf(
            "Me quedo calientita a tu lado hasta que se te pase. 💗",
            "Hoy toca descansar. Yo cuido la puerta. 🐾",
            "Si el dolor no se calma, buscar a tu médica también es cuidarte.",
        ),
        MascotMood.PERIOD to listOf(
            "Te amaso la cobija para que estés cómoda. 🧸",
            "Días de regla, días de mimos. Yo me apunto. 🌷",
            "Tecito, cobija y yo en tus piernas. Plan perfecto.",
        ),
        MascotMood.SLEEPY to listOf(
            "Bostezo... hoy las dos necesitamos una siestita. 😴",
            "Dormiste poquito. ¿Nos estiramos un ratito?",
            "Hoy vamos despacito, sin prisa.",
        ),
        MascotMood.NIGHT to listOf(
            "Ya es tarde, Abi. Yo ya me dormí, ¿y tú? 💤",
            "Shhh... hora de descansar. Mañana seguimos. 🌙",
        ),
    )

    fun line(mood: MascotMood, seed: Int): String {
        val list = lines.getValue(mood)
        return list[Math.floorMod(seed, list.size)]
    }

    fun linesOf(mood: MascotMood): List<String> = lines.getValue(mood)
}
