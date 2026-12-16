plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Firma estable (opcional): si existe el secreto PETALO_KEYSTORE en GitHub, todas las
// compilaciones usan la misma llave y se puede actualizar sin desinstalar.
val petaloKeystore: String? = System.getenv("PETALO_KEYSTORE_FILE")

android {
    namespace = "com.petalo.ciclo"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.petalo.ciclo"
        minSdk = 26
        targetSdk = 35
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionName = "1.0." + (System.getenv("GITHUB_RUN_NUMBER") ?: "0")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Para instalarla en casa sin tienda se firma con la llave de depuración.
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
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(project(":core"))

    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.foundation:foundation")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.glance:glance-appwidget:1.1.1")

    // Galaxy Watch (Wear OS): sincronización por Bluetooth mediante Google Play services.
    implementation("com.google.android.gms:play-services-wearable:18.2.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")

    // Samsung Health y otras apps de salud comparten datos por Health Connect.
    implementation("androidx.health.connect:connect-client:1.1.0-alpha10")

    testImplementation("junit:junit:4.13.2")
}
