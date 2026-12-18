package com.petalo.core.health

/** Una lectura corta. Información general, nunca un diagnóstico. */
data class Article(
    val id: String,
    val emoji: String,
    val title: String,
    val body: String,
    val refs: List<Reference> = emptyList(),
) {
    val source: String get() = References.short(refs)
}

/**
 * Lecturas cortitas con fuentes serias. Están dentro de la app, así que se leen sin internet.
 */
object HealthLibrary {
    /** Fuentes de la lista de señales urgentes. */
    val urgentRefs: List<Reference> = listOf(References.NHS_MIGRAINE, References.CDC_HMB, References.NHS_UTI, References.NHS_DEPRESSION)

    val urgentSigns: List<String> = listOf(
        "Un dolor de cabeza que llega de golpe y es el peor que has tenido, o que viene con problemas para hablar, ver, o mover un lado del cuerpo.",
        "Empapar una toalla o tampón cada hora por varias horas, o sangrar mucho y sentirte mareada, sin aire o desmayarte.",
        "Un dolor muy fuerte y repentino en el vientre, sobre todo si podrías estar embarazada, o con fiebre o desmayo.",
        "Ardor al orinar con fiebre, escalofríos o dolor en la espalda o los costados.",
        "Pensamientos de hacerte daño: llama al número de emergencias de tu país o busca a alguien de confianza ya.",
    )

    val articles: List<Article> = listOf(
        Article(
            "ciclo_normal", "🌸", "¿Qué es un ciclo normal?",
            "En adultas, un ciclo suele durar entre 21 y 35 días y la regla entre 2 y 7 días. Varía un poquito de un mes a otro y eso es normal. " +
                "Los primeros años después de la primera regla y antes de la menopausia los ciclos pueden ser más irregulares.",
            listOf(References.ACOG_AUB),
        ),
        Article(
            "sangrado", "🩸", "¿Cuándo es mucho sangrado?",
            "Señales de sangrado abundante: cambiar la toalla o tampón antes de 2 horas, empaparla cada hora, usar doble protección, levantarte de noche a cambiarte, coágulos del tamaño de una moneda grande o reglas de más de 7 días. " +
                "También el cansancio y la falta de aire pueden ser señal de anemia. Tiene tratamiento, así que vale la pena consultarlo.",
            listOf(References.CDC_HMB, References.NICE_HMB),
        ),
        Article(
            "migrana", "🤕", "Migraña y regla",
            "Muchas mujeres tienen migraña entre 2 días antes y 3 días después de que les baja: se llama migraña menstrual y suele durar más. " +
                "Anotar cuándo te duele ayuda a encontrar el patrón. Consulta si te da más de una vez por semana, si empeora o si te llega seguido con la regla. " +
                "Si tienes migraña con aura y usas un anticonceptivo con estrógeno, cuéntaselo a tu médico.",
            listOf(References.NHS_MIGRAINE, References.WHO_MEC),
        ),
        Article(
            "endometriosis", "🌀", "Dolor que no es normal",
            "El dolor de regla fuerte que no te deja trabajar o estudiar, el dolor al tener relaciones, al orinar o al ir al baño durante la regla, o el dolor pélvico la mayor parte del mes pueden ser señales de endometriosis. " +
                "Llevar un registro de dónde y cuándo duele ayuda mucho en la consulta.",
            listOf(References.NHS_ENDO, References.NICE_ENDO, References.WHO_ENDO),
        ),
        Article(
            "sop", "✨", "Síndrome de ovario poliquístico (SOP)",
            "Algunas señales que se ven juntas: ciclos muy irregulares o ausentes, acné fuerte, vello nuevo en cara o cuerpo, caída de cabello y cambios de peso. " +
                "Solo un médico puede diagnosticarlo. Si ves varias de estas señales, tu registro de ciclos y síntomas es justo lo que te van a pedir.",
            listOf(References.NHS_PCOS, References.WHO_PCOS),
        ),
        Article(
            "flujo", "🌼", "Tu flujo cambia con el ciclo",
            "Es normal que cambie: más seco después de la regla, cremoso, y transparente y elástico cerca de la ovulación. " +
                "Consulta si cambia de color (verde, amarillo o gris), huele mal, se vuelve grumoso, o viene con picazón, ardor o dolor. No hace falta hacerse duchas vaginales.",
            listOf(References.NHS_DISCHARGE),
        ),
        Article(
            "peri", "🌙", "Perimenopausia",
            "Son los años antes de la menopausia. Pueden aparecer cambios en la regla, sofocos, sudores de noche, problemas de sueño, cambios de ánimo, resequedad vaginal y dolores de cabeza más seguidos. " +
                "Hay ayuda para los síntomas, así que vale la pena consultarlo. Cualquier sangrado después de un año sin regla debe revisarse.",
            listOf(References.NHS_MENOPAUSE, References.NICE_MENOPAUSE),
        ),
        Article(
            "senos", "🎀", "Conocer tus senos",
            "Mírate y tócate los senos de vez en cuando para saber cómo son normalmente, por ejemplo una semana después de la regla. " +
                "Consulta si notas un bulto, cambios en la piel o el pezón, secreción, o un dolor que no se va. Tu médico te dirá cuándo empezar con mamografías.",
            listOf(References.NHS_BREAST),
        ),
        Article(
            "cervix", "🌷", "Citología y prueba de VPH",
            "Estas pruebas encuentran cambios a tiempo, antes de que sean un problema. La OMS recomienda hacerlas con regularidad desde los 30 años, o desde los 25 según tu país. " +
                "Pregúntale a tu médico cada cuánto te toca y anótalo en Chequeos.",
            listOf(References.WHO_CERVICAL),
        ),
        Article(
            "animo", "🤍", "Ánimo y ciclo",
            "Es común sentirse más sensible unos días antes de la regla. Si esos días la tristeza, la ansiedad o el enojo son tan fuertes que afectan tu vida o tus relaciones, se puede tratar: cuéntaselo a tu médico. " +
                "Y si te sientes mal varios días seguidos, hablar con alguien de confianza ayuda mucho.",
            listOf(References.NHS_PMS, References.NHS_DEPRESSION),
        ),
        Article(
            "anemia", "🥬", "Reglas abundantes y cansancio",
            "Sangrar mucho cada mes puede bajar el hierro y causar anemia: cansancio, mareo, falta de aire o palidez. " +
                "Un examen de sangre sencillo lo muestra. No tomes hierro por tu cuenta sin preguntarle a tu médico.",
            listOf(References.NHS_IRON, References.CDC_HMB),
        ),
        Article(
            "suelo", "🌺", "Suelo pélvico",
            "Los músculos del suelo pélvico sostienen la vejiga, el útero y el intestino. Después del parto y en la menopausia es común que se debiliten y haya escapes de orina. " +
                "Los ejercicios de suelo pélvico ayudan, y un fisioterapeuta de suelo pélvico te puede enseñar a hacerlos bien.",
            listOf(References.NHS_PELVIC_FLOOR),
        ),
        Article(
            "emergencia", "⏰", "Anticoncepción de emergencia",
            "Si un método falló o no usaste ninguno, hay opciones que funcionan mejor cuanto antes se usen: pastillas de emergencia (algunas hasta 3 días y otras hasta 5) o el DIU de cobre (hasta 5 días). " +
                "Pregunta en una farmacia o a tu médico cuál te conviene.",
            listOf(References.NHS_EC),
        ),
        Article(
            "fertilidad", "🍼", "Buscando embarazo",
            "Tus días más fértiles son los 5 antes de la ovulación y el día de la ovulación. El flujo transparente y elástico y una prueba de ovulación positiva son buenas pistas. " +
                "Antes de buscar, el ácido fólico es una recomendación general: pregúntale a tu médico. Consulta si llevas un año intentando (6 meses si tienes 35 o más).",
            listOf(References.NHS_TRYING, References.ACOG_INFERTILITY, References.NICE_FERTILITY),
        ),
        Article(
            "embarazo", "🤰", "Embarazo y posparto",
            "Lleva tus controles prenatales aunque te sientas bien. Después del parto, la tristeza de los primeros días es común, pero si dura más de dos semanas o es muy fuerte, puede ser depresión posparto y tiene tratamiento: díselo a tu médico.",
            listOf(References.WHO_ANC, References.NHS_POSTNATAL),
        ),
        Article(
            "hinchazon", "🎈", "Hinchazón y retención de líquidos",
            "Sentirte hinchada o con retención de líquidos los días antes de la regla es muy común y suele irse cuando te baja. " +
                "Moverte, dormir bien y no pasarte con la sal ayudan a algunas mujeres. " +
                "Consulta si la hinchazón no se va, si solo se hincha una pierna (sobre todo si duele, está caliente o roja) o si te falta el aire. " +
                "En el embarazo, la hinchazón repentina de cara, manos o pies con dolor de cabeza o cambios en la vista se atiende el mismo día.",
            listOf(References.NHS_PMS, References.NHS_OEDEMA, References.NHS_PREG_URGENT),
        ),
        Article(
            "estres", "👑", "Estrés del trabajo y de emprender",
            "Liderar un equipo o sacar adelante tu propio negocio puede cargar mucho. " +
                "Lo que más recomiendan las guías es sencillo: pausas cortas, moverte un poquito, respirar lento unos minutos, " +
                "comer y tomar agua a sus horas, dormir y hablar con alguien de confianza. " +
                "Delegar, decir que no a lo que no cabe y separar un ratito del día solo para ti también cuentan. " +
                "Si el estrés no te deja dormir, te quita las ganas de todo por varias semanas o te sientes desbordada, " +
                "habla con un profesional de salud.",
            listOf(References.NHS_STRESS, References.WHO_STRESS, References.WHO_WORK),
        ),
        Article(
            "autoinmune", "🦋", "Síntomas autoinmunes: qué anotar y cuándo consultar",
            "En una enfermedad autoinmune las defensas del cuerpo atacan por error al propio cuerpo. Son más comunes en mujeres. " +
                "Lo más típico es cansancio que no mejora al descansar, mareo y fiebre baja, y los síntomas suelen ir y venir. " +
                "Según cuál sea, también puede haber dolor, hinchazón o rigidez de articulaciones (sobre todo al despertar, por más de 30 minutos, " +
                "en manos y pies de los dos lados), dolor o debilidad muscular, ronchas en mejillas y nariz o con el sol, caída de cabello, " +
                "ojos o boca secos, llagas en la boca, ganglios inflamados, dedos que se ponen blancos o morados con el frío, " +
                "hormigueo, problemas de digestión, bajar de peso sin querer, mente nublada y ánimo bajo. " +
                "A los días en que todo empeora de pronto se les llama brotes; el estrés y el sol pueden detonarlos. " +
                "Márcalos en el Diario junto a tus síntomas de la regla, aunque parezcan no tener relación: tus gráficas en Mi salud y el informe ayudan mucho a tu médico. " +
                "Consulta si de pronto te sientes cansada o rígida sin explicación, si los síntomas se repiten o si sientes que viene un brote. " +
                "Si no te toman en serio, está bien pedir otra opinión. Dolor fuerte en el pecho o falta de aire: ve a emergencias.",
            listOf(References.OWH_AUTOIMMUNE, References.NHS_LUPUS, References.NHS_RA, References.JHM_AUTOIMMUNE),
        ),
        Article(
            "presion", "🩺", "Tu presión arterial",
            "La presión se anota con dos números: la alta (sistólica) y la baja (diastólica). Los rangos son los mismos para mujeres y hombres. " +
                "Normal: menos de 120/80. Un poco elevada: la alta entre 120 y 129. Alta: desde 130/80, y desde 140/90 es etapa 2. " +
                "El NHS considera alta 140/90 en consultorio o 135/85 en casa. Baja: menos de 90/60. " +
                "La presión alta casi nunca da síntomas, por eso la única forma de saberlo es medirla. " +
                "Las mujeres empiezan con la presión más baja que los hombres, pero les sube más rápido desde los 20 o 30 años, " +
                "y es más común que no sepan que la tienen alta. A unas pocas mujeres la pastilla anticonceptiva les sube la presión, " +
                "y después de la menopausia suele subir. En el embarazo, la preeclampsia suele aparecer después de la semana 20: " +
                "dolor de cabeza fuerte, vista borrosa o luces, dolor debajo de las costillas, vómito o hinchazón repentina piden atención inmediata. " +
                "La presión baja puede dar mareo, náuseas, vista borrosa, debilidad o desmayos; si se repite, consúltalo. " +
                "Más de 180/120 con dolor en el pecho, falta de aire, dolor de espalda, adormecimiento, debilidad, cambios en la vista o dificultad para hablar: ve a emergencias.",
            listOf(
                References.CDC_BP, References.NHS_BP_TEST, References.NHS_LOW_BP, References.HSF_WOMEN_BP,
                References.NHS_PILL, References.MAYO_MENOPAUSE_BP, References.NHS_PREECLAMPSIA,
            ),
        ),
        Article(
            "consulta", "🩺", "Cómo aprovechar tu cita",
            "Lleva el informe de Pétalo, anota tus preguntas antes (hay un espacio en Ajustes), y cuenta lo que más te molesta primero. " +
                "Si sientes que no te escuchan, está bien pedir otra opinión.",
            emptyList(),
        ),
    )
}
