plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Firma estable (opcional): si existe el secreto PETALO_KEYSTORE en GitHub, todas las
// compilaciones usan la misma llave y se puede actualizar sin desinstalar.
val petaloKeystore: String? = System.getenv("PETALO_KEYSTORE_FILE")

// App para Galaxy Watch 4 en adelante (Wear OS 3+).
// Usa el mismo applicationId que la app del teléfono: así Wear OS las empareja.
android {
    namespace = "com.petalo.ciclo.wear"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.petalo.ciclo"
        minSdk = 30
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        if (petaloKeystore != null) {
            create("petalo") {
                storeFile = file(petaloKeystore!!)
                storePassword = System.getenv("PETALO_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("PETALO_KEY_ALIAS")
                keyPassword = System.getenv("PETALO_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            if (petaloKeystore != null) signingConfig = signingConfigs.getByName("petalo")
        }
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName(if (petaloKeystore != null) "petalo" else "debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":core"))

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    // Compose para Wear OS
    implementation("androidx.wear.compose:compose-material:1.4.0")
    implementation("androidx.wear.compose:compose-foundation:1.4.0")
    implementation("androidx.compose.ui:ui-tooling-preview:1.7.6")

    // Mosaico (Tile) y dato en la esfera (complicación)
    implementation("androidx.wear.tiles:tiles:1.4.1")
    implementation("androidx.wear.protolayout:protolayout:1.2.1")
    implementation("androidx.wear.protolayout:protolayout-material:1.2.1")
    implementation("androidx.wear.protolayout:protolayout-expression:1.2.1")
    implementation("androidx.wear.watchface:watchface-complications-data-source-ktx:1.2.1")
    implementation("androidx.concurrent:concurrent-futures-ktx:1.2.0")

    // Comunicación con el teléfono
    implementation("com.google.android.gms:play-services-wearable:18.2.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")
}
