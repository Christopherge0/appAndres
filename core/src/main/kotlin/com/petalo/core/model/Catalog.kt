package com.petalo.core.model

/** Una opción que se puede registrar (síntoma, ánimo...). */
data class Option(
    val id: String,
    val label: String,
    val emoji: String,
    /** Si es de una parte opcional, solo aparece cuando ella la enciende. */
    val module: String? = null,
    /** Subgrupo dentro de la misma tarjeta (por ejemplo, los síntomas autoinmunes). */
    val group: String? = null,
)

/** Catálogo fijo de opciones para el diario. */
object Catalog {
    const val AUTOIMMUNE = "autoinmune"

    val symptoms: List<Option> = listOf(
        Option("colicos", "Cólicos", "🌀"),
        Option("cabeza", "Dolor de cabeza", "🤕"),
        Option("espalda", "Dolor de espalda", "🔙"),
        Option("senos", "Senos sensibles", "💗"),
        Option("hinchazon", "Hinchazón", "🎈"),
        Option("retencion", "Retención de líquidos", "🫧"),
        Option("acne", "Acné", "✨"),
        Option("nauseas", "Náuseas", "🤢"),
        Option("cansancio", "Cansancio", "😴"),
        Option("antojos", "Antojos", "🍫"),
        Option("insomnio", "Insomnio", "🌙"),
        Option("digestion", "Malestar digestivo", "🫖"),
        Option("flujo", "Flujo vaginal", "💧"),
        Option("mareo", "Mareo", "💫"),
        Option("libido", "Más deseo", "🔥"),
        Option("ardor_orinar", "Ardor al orinar", "🚽", HealthModules.INTIMATE),
        Option("picazon", "Picazón íntima", "🌶️", HealthModules.INTIMATE),
        Option("resequedad", "Resequedad vaginal", "🏜️", HealthModules.INTIMATE),
        Option("acne_fuerte", "Acné en mentón o espalda", "🌋", HealthModules.SKIN),
        Option("vello", "Vello nuevo en cara o cuerpo", "🪒", HealthModules.SKIN),
        Option("piel_oscura", "Manchas oscuras en la piel", "🟤", HealthModules.SKIN),
        Option("sofocos", "Sofocos", "🥵", HealthModules.PERI),
        Option("sudores", "Sudores de noche", "💦", HealthModules.PERI),
        Option("palpitaciones", "Palpitaciones", "💓", HealthModules.PERI),
        Option("escapes", "Escapes de orina", "💧", HealthModules.PERI),
        Option("nauseas_emb", "Náuseas del embarazo", "🤢", HealthModules.PREGNANCY),
        Option("hinchazon_pies", "Pies o manos hinchados", "🦶", HealthModules.PREGNANCY),
        Option("contracciones", "Contracciones", "🌊", HealthModules.PREGNANCY),
        Option("lactancia", "Molestia al dar pecho", "🍼", HealthModules.PREGNANCY),
        // Síntomas comunes de enfermedades autoinmunes según OWH, NHS y Johns Hopkins.
        Option("fatiga_ai", "Cansancio que no mejora al descansar", "😩", group = AUTOIMMUNE),
        Option("articulaciones", "Dolor de articulaciones", "🦴", group = AUTOIMMUNE),
        Option("articulaciones_hinchadas", "Articulaciones hinchadas o calientes", "🖐️", group = AUTOIMMUNE),
        Option("rigidez_manana", "Rigidez al despertar (más de 30 min)", "🧊", group = AUTOIMMUNE),
        Option("dolor_muscular", "Dolor o debilidad muscular", "💪", group = AUTOIMMUNE),
        Option("erupcion_sol", "Ronchas en mejillas o con el sol", "🦋", group = AUTOIMMUNE),
        Option("fiebre_baja", "Fiebre baja", "🌡️", group = AUTOIMMUNE),
        Option("caida_cabello", "Caída de cabello", "💇‍♀️", group = AUTOIMMUNE),
        Option("ojos_secos", "Ojos secos", "👁️", group = AUTOIMMUNE),
        Option("boca_seca", "Boca seca", "👄", group = AUTOIMMUNE),
        Option("llagas_boca", "Llagas en la boca", "🩹", group = AUTOIMMUNE),
        Option("raynaud", "Dedos blancos o morados con el frío", "🥶", group = AUTOIMMUNE),
        Option("ganglios", "Ganglios inflamados", "🔘", group = AUTOIMMUNE),
        Option("hormigueo", "Hormigueo o adormecimiento", "✋", group = AUTOIMMUNE),
        Option("niebla", "Mente nublada", "🌫️", group = AUTOIMMUNE),
        Option("bajo_peso", "Bajé de peso sin querer", "⚖️", group = AUTOIMMUNE),
        Option("dolor_pecho", "Dolor en el pecho", "💔", group = AUTOIMMUNE),
    )

    /** Síntomas comunes en enfermedades autoinmunes, en la misma tarjeta que los de la regla. */
    val autoimmuneSymptoms: List<Option> get() = symptoms.filter { it.group == AUTOIMMUNE }

    val headacheLevels = listOf("Nada", "Leve", "Moderado", "Fuerte")

    /** Detonantes que menciona el NHS para la migraña, más otros comunes. */
    val headacheTriggers: List<Option> = listOf(
        Option("regla", "Mi regla", "🌸"),
        Option("sueno", "Dormí mal", "🌙"),
        Option("estres", "Estrés", "😣"),
        Option("comida", "Me salté comidas", "🍽️"),
        Option("cafeina", "Mucha cafeína", "☕"),
        Option("agua", "Poca agua", "🚰"),
        Option("pantalla", "Pantallas o luz fuerte", "📱"),
        Option("alcohol", "Alcohol", "🍷"),
        Option("olores", "Olores fuertes", "👃"),
    )

    val painPlaces: List<Option> = listOf(
        Option("vientre", "Vientre bajo", "🌀"),
        Option("espalda_baja", "Espalda baja", "🔙"),
        Option("piernas", "Piernas", "🦵"),
        Option("ovario", "De un lado (ovario)", "🥚"),
        Option("relaciones", "En la intimidad", "💞"),
        Option("orinar", "Al orinar", "🚽"),
        Option("bano", "Al ir al baño", "🧻"),
    )

    /** Señales del sangrado. Las que se repiten vale la pena contárselas al médico. */
    val bleedingSigns: List<Option> = listOf(
        Option("coagulos", "Coágulos grandes", "🔴"),
        Option("cada_hora", "Empapé toalla o tampón en una hora", "⏱️"),
        Option("doble", "Usé doble protección", "🩲"),
        Option("noche", "Me cambié de noche", "🌙"),
        Option("entre_reglas", "Manchado entre reglas", "🩸"),
        Option("tras_relaciones", "Sangré después de la intimidad", "💔"),
    )

    val discharge: List<Option> = listOf(
        Option("seco", "Casi nada", "🌵"),
        Option("cremoso", "Blanco cremoso", "🥛"),
        Option("elastico", "Transparente y elástico", "🥚"),
        Option("acuoso", "Acuoso", "💧"),
        Option("cafe", "Café o rosado", "🟫"),
        Option("amarillo_verde", "Amarillo o verdoso", "🟢"),
        Option("gris_olor", "Gris o con mal olor", "🌫️"),
        Option("grumoso", "Grumoso con picazón", "🧀"),
    )

    /** Flujos que el NHS sugiere revisar con un médico si aparecen. */
    val dischargeToCheck = setOf("amarillo_verde", "gris_olor", "grumoso")

    val contraceptives: List<Option> = listOf(
        Option("ninguno", "Ninguno", "🤍"),
        Option("condon", "Condón", "🎈"),
        Option("pastilla_combinada", "Pastilla combinada", "💊"),
        Option("minipildora", "Minipíldora (solo progestina)", "💊"),
        Option("parche", "Parche", "🩹"),
        Option("anillo", "Anillo", "💍"),
        Option("inyeccion", "Inyección", "💉"),
        Option("implante", "Implante", "📍"),
        Option("diu_hormonal", "DIU hormonal", "🌱"),
        Option("diu_cobre", "DIU de cobre", "🟠"),
        Option("otro", "Otro", "✨"),
    )

    /** Métodos con estrógeno: con migraña con aura, la OMS pide revisarlos con el médico. */
    val withEstrogen = setOf("pastilla_combinada", "parche", "anillo")

    /** Métodos que a veces hacen que la regla se vuelva escasa o desaparezca. */
    val canStopPeriods = setOf("inyeccion", "implante", "diu_hormonal", "minipildora")

    /** Métodos que se cambian en una fecha: se puede poner un recordatorio. */
    val withChangeDate = setOf("parche", "anillo", "inyeccion", "implante", "diu_hormonal", "diu_cobre")

    /** Chequeos sugeridos para empezar; ella pone cada cuánto según su médico. */
    val checkupPresets: List<Checkup> = listOf(
        Checkup("citologia", "Citología o prueba de VPH", everyMonths = 36),
        Checkup("gineco", "Control con ginecología", everyMonths = 12),
        Checkup("mamografia", "Mamografía o ultrasonido de mama", everyMonths = 24),
        Checkup("sangre", "Exámenes de sangre", everyMonths = 12),
        Checkup("dentista", "Dentista", everyMonths = 6),
    )

    val moods: List<Option> = listOf(
        Option("feliz", "Feliz", "😊"),
        Option("tranquila", "Tranquila", "😌"),
        Option("energia", "Con energía", "⚡"),
        Option("sensible", "Sensible", "🥺"),
        Option("irritable", "Irritable", "😤"),
        Option("triste", "Triste", "😢"),
        Option("ansiosa", "Ansiosa", "😰"),
    )

    val flowLevels = listOf("Nada", "Manchado", "Ligero", "Medio", "Abundante")
    val painLevels = listOf("Nada", "Leve", "Moderado", "Fuerte")
    val energyLevels = listOf("Sin dato", "Baja", "Media", "Alta")

    fun symptom(id: String): Option? = symptoms.firstOrNull { it.id == id }
    fun symptomsFor(modules: List<String>): List<Option> = symptoms.filter { it.module == null || it.module in modules }
    fun find(list: List<Option>, id: String?): Option? = list.firstOrNull { it.id == id }
    fun labels(list: List<Option>, ids: List<String>): List<String> = ids.mapNotNull { id -> find(list, id)?.label }
    fun mood(id: String?): Option? = moods.firstOrNull { it.id == id }
}
