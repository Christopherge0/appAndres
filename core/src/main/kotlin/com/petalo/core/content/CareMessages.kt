package com.petalo.core.content

import com.petalo.core.model.AppData
import com.petalo.core.prediction.Phase
import java.time.LocalDate

/**
 * Patrón Factory para los mensajitos de cariño: frases de ánimo, consejos de la
 * fase y apoyo cuando se siente bajita. Son cálidos y sin diagnósticos.
 */
object CareMessages {

    /** Ánimos que cuentan como «bajita» para los mensajes de apoyo. */
    val lowMoods: Set<String> = setOf("triste", "ansiosa")

    /** Con cuántos días seguidos de ánimo bajo se le sugiere hablar con alguien. */
    const val REACH_OUT_DAYS = 3

    fun isLow(mood: String?): Boolean = mood in lowMoods

    /**
     * Días seguidos con ánimo bajo. Cuenta desde hoy; si hoy todavía no registró
     * ánimo, cuenta desde ayer. Un día sin registro corta la racha.
     */
    fun lowMoodStreak(data: AppData, today: LocalDate): Int {
        var day = if (data.logFor(today).mood == null) today.minusDays(1) else today
        var count = 0
        while (isLow(data.logFor(day).mood) && count < 60) {
            count++
            day = day.minusDays(1)
        }
        return count
    }

    fun shouldReachOut(streak: Int): Boolean = streak >= REACH_OUT_DAYS

    /** ¿Se sintió bajita hoy o ayer? */
    fun recentlyLow(data: AppData, today: LocalDate): Boolean =
        isLow(data.logFor(today).mood) || isLow(data.logFor(today.minusDays(1)).mood)

    private val cheers = listOf(
        "Tú puedes con todo hoy, bonita ✨",
        "Eres más fuerte de lo que crees 💪💗",
        "Hoy brillas, aunque no lo sientas 🌟",
        "Date un abrazo de mi parte, te lo mereces 🤍",
        "Paso a pasito también se llega 🌷",
        "Tu sonrisa ilumina todo, no lo olvides 😊",
        "Hoy es un buen día para consentirte un poquito 🍓",
        "Eres suficiente tal como eres 💕",
        "Lo estás haciendo increíble, en serio ✨",
        "Respira hondo, linda: todo va a estar bien 🌸",
        "Mereces cosas bonitas, hoy y siempre 🎀",
        "Cree en ti como yo creo en ti 💗",
        "Eres una persona maravillosa, recuérdalo 🌺",
        "Un vasito de agua y a conquistar el día 💧✨",
        "Hoy cuídate como cuidas a los que quieres 💝",
        "Tu esfuerzo cuenta, aunque nadie lo vea 🌟",
        "Que hoy te pase algo lindo, te lo mereces 🍰",
        "Eres puro amor y puro poder 💖",
    )

    private val gentle = listOf(
        "Hoy está bien ir despacito. Tu cuerpo está trabajando mucho 🌸",
        "Mantita, algo calientito y mucho cariño para ti hoy 🤍",
        "No tienes que poder con todo hoy. Descansar también cuenta 💗",
        "Eres valiente aunque te sientas cansadita 🌷",
        "Consiéntete sin culpa: hoy te toca 🍫",
        "Sé suave contigo, bonita. Lo estás haciendo bien 💕",
    )

    private val support = listOf(
        "Ayer no fue fácil, y está bien. Hoy mereces cariño extra 🤍",
        "Si hoy pesa un poquito, no estás sola. Aquí hay alguien que te quiere 💗",
        "Los días grises también pasan. Tómatelo con calma, linda 🌧️🌸",
        "Haz una cosita linda por ti hoy, aunque sea pequeña 🍓",
        "Está bien no estar bien todo el tiempo. Eres importante 💕",
        "Respira hondo tres veces. Poquito a poco 🌷",
    )

    /** Texto amable para cuando lleva varios días bajita. Sin números de teléfono. */
    const val REACH_OUT =
        "Llevas unos días sintiéndote bajita. No tienes que cargarlo sola: hablar con alguien de confianza o con un profesional de salud puede ayudar mucho 💗"

    /** Por si en algún momento no se siente a salvo. */
    const val SAFETY =
        "Si en algún momento sientes que no estás a salvo, busca ayuda de emergencia de inmediato o pídele a alguien cercano que te acompañe."

    /** Frase de ánimo del día. En la regla y antes de ella se usan frases más suaves. */
    fun cheer(phase: Phase?, seed: Int): String {
        val soft = phase == Phase.MENSTRUAL || phase == Phase.PMS
        val list = if (soft && seed % 2 == 0) gentle else cheers
        return list[Math.floorMod(seed, list.size)]
    }

    fun support(seed: Int): String = support[Math.floorMod(seed, support.size)]

    /** Recordatorio de la fase con un consejo para ella. */
    fun phaseNudge(phase: Phase, seed: Int, showFertility: Boolean): String {
        val tip = TipFactory.create(phase, showFertility)
        val advice = tip.selfCare[Math.floorMod(seed, tip.selfCare.size)]
        return "${tip.emoji} ${tip.title}: $advice"
    }
}
