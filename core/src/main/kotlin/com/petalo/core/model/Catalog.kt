package com.petalo.core.model

/** Una opción que se puede registrar (síntoma, ánimo...). */
data class Option(val id: String, val label: String, val emoji: String)

/** Catálogo fijo de opciones para el diario. */
object Catalog {
    val symptoms: List<Option> = listOf(
        Option("colicos", "Cólicos", "🌀"),
        Option("cabeza", "Dolor de cabeza", "🤕"),
        Option("espalda", "Dolor de espalda", "🔙"),
        Option("senos", "Senos sensibles", "💗"),
        Option("hinchazon", "Hinchazón", "🎈"),
        Option("acne", "Acné", "✨"),
        Option("nauseas", "Náuseas", "🤢"),
        Option("cansancio", "Cansancio", "😴"),
        Option("antojos", "Antojos", "🍫"),
        Option("insomnio", "Insomnio", "🌙"),
        Option("digestion", "Malestar digestivo", "🫖"),
        Option("flujo", "Flujo vaginal", "💧"),
        Option("mareo", "Mareo", "💫"),
        Option("libido", "Más deseo", "🔥"),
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
    fun mood(id: String?): Option? = moods.firstOrNull { it.id == id }
}
