package com.petalo.core.content

import com.petalo.core.prediction.Phase

/** Consejos amables para cada fase. No son consejos médicos. */
data class PhaseTip(
    val phase: Phase,
    val title: String,
    val emoji: String,
    val summary: String,
    val selfCare: List<String>,
    val partner: List<String>,
)

/** Patrón Factory: crea el contenido de cada fase en un solo lugar. */
object TipFactory {

    const val DISCLAIMER =
        "Cada cuerpo es distinto. Las fechas son estimaciones: esta app no sirve como anticonceptivo ni como diagnóstico. Si algo preocupa, lo mejor es consultar a un médico."

    fun phaseName(phase: Phase): String = when (phase) {
        Phase.MENSTRUAL -> "Días de regla"
        Phase.FOLLICULAR -> "Fase folicular"
        Phase.FERTILE -> "Días fértiles"
        Phase.OVULATION -> "Ovulación estimada"
        Phase.LUTEAL -> "Fase lútea"
        Phase.PMS -> "Antes de la regla"
    }

    fun create(phase: Phase, showFertility: Boolean = true): PhaseTip {
        val shown = if (!showFertility && (phase == Phase.FERTILE || phase == Phase.OVULATION)) Phase.FOLLICULAR else phase
        return when (shown) {
            Phase.MENSTRUAL -> PhaseTip(
                shown, phaseName(shown), "🌸",
                "Es normal tener menos energía o cólicos estos días. Toca consentirse.",
                listOf(
                    "Calor en el vientre y descanso pueden aliviar los cólicos.",
                    "Tomar agua y comer algo rico y nutritivo ayuda con el cansancio.",
                    "Moverse suave, como caminar o estirarse, a veces alivia.",
                ),
                listOf(
                    "Ofrécele algo calientito: un té, una cobija o su comida favorita.",
                    "Encárgate de algo de la casa sin que te lo pida.",
                    "Pregúntale qué necesita en vez de adivinar.",
                    "Ten a mano lo que use para la regla, sin hacer drama.",
                ),
            )
            Phase.FOLLICULAR -> PhaseTip(
                shown, phaseName(shown), "🌷",
                "Después de la regla muchas personas sienten más energía y buen ánimo.",
                listOf(
                    "Buen momento para planes, ejercicio o proyectos nuevos.",
                    "Aprovecha la energía, pero sin olvidar descansar.",
                ),
                listOf(
                    "Proponle una salida o una actividad que le encante.",
                    "Es buen momento para planear algo juntos.",
                ),
            )
            Phase.FERTILE -> PhaseTip(
                shown, phaseName(shown), "💗",
                "Según el cálculo, son los días con más probabilidad de embarazo. Es solo una estimación.",
                listOf(
                    "Si no buscan embarazo, usen un método anticonceptivo confiable: esta app no lo es.",
                    "Muchas personas se sienten más sociables y con más ánimo estos días.",
                ),
                listOf(
                    "Si no buscan embarazo, usen protección. Esta app no sirve como anticonceptivo.",
                    "Un plan bonito juntos suele caer muy bien.",
                ),
            )
            Phase.OVULATION -> PhaseTip(
                shown, phaseName(shown), "✨",
                "Hoy sería la ovulación según el cálculo. Puede variar varios días.",
                listOf(
                    "Algunas personas sienten una molestia leve a un lado del vientre; es común.",
                    "Si no buscan embarazo, usen un método anticonceptivo confiable.",
                ),
                listOf(
                    "Si no buscan embarazo, usen protección.",
                    "Hazle un cumplido sincero, siempre suma.",
                ),
            )
            Phase.LUTEAL -> PhaseTip(
                shown, phaseName(shown), "🍓",
                "La energía puede ir bajando poco a poco. Más calma, más mimos.",
                listOf(
                    "Dormir bien y comer a horas regulares ayuda.",
                    "Está bien elegir planes más tranquilos.",
                ),
                listOf(
                    "Planes tranquilos en casa pueden caer muy bien.",
                    "Ten paciencia si está más cansada.",
                ),
            )
            Phase.PMS -> PhaseTip(
                shown, phaseName(shown), "🎀",
                "Algunas personas sienten hinchazón, sensibilidad o cambios de ánimo antes de la regla.",
                listOf(
                    "Comer menos sal y cafeína puede ayudar con la hinchazón.",
                    "Date permiso de descansar y consentirte.",
                ),
                listOf(
                    "Sé paciente y no tomes como personal un cambio de ánimo.",
                    "Un detalle pequeño, como su antojo favorito, se agradece mucho.",
                    "Escúchala sin intentar resolverlo todo.",
                ),
            )
        }
    }
}
