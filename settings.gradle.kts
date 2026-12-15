pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "Petalo"
include(":core")   // Lógica pura en Kotlin, compartida
include(":app")    // App del teléfono
include(":wear")   // App del Galaxy Watch (Wear OS 3+)
