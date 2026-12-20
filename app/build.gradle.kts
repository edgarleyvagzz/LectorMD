plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// =====================================================================
// === VERSIÓN DE LA APP ===============================================
// Cambia solo VERSION_BASE cuando quieras subir de versión (por ejemplo "0.1").
// El número de compilación lo pone GitHub automáticamente y siempre crece,
// lo que permite instalar cada APK nuevo encima del anterior.
// =====================================================================
val VERSION_BASE = "0.1"
val numeroCompilacion = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

android {
    namespace = "com.edgarleyvagzz.lectormd"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.edgarleyvagzz.lectormd"
        minSdk = 26
        targetSdk = 35
        versionCode = numeroCompilacion
        versionName = "$VERSION_BASE.$numeroCompilacion"
    }

    // === FIRMA ========================================================
    // La llave NO está en el repositorio. GitHub Actions la reconstruye
    // desde los secretos y la entrega mediante variables de entorno.
    signingConfigs {
        val archivoLlave = System.getenv("KEYSTORE_FILE")
        if (archivoLlave != null) {
            create("lectormd") {
                storeFile = file(archivoLlave)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("lectormd")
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

    lint {
        // Mantiene las compilaciones rápidas y evita que avisos de estilo las detengan.
        checkReleaseBuilds = false
        abortOnError = false
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("org.commonmark:commonmark:0.24.0")
    implementation("org.commonmark:commonmark-ext-gfm-tables:0.24.0")

    testImplementation("junit:junit:4.13.2")
}
