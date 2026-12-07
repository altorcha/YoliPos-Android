import java.util.Properties

val propsLocales = Properties().apply {
    val archivo = rootProject.file("local.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

// Lee el secreto de local.properties o de una variable de entorno
fun secreto(nombre: String): String? =
    propsLocales.getProperty(nombre) ?: System.getenv(nombre)
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.example.yolipos"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.yolipos"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            val ruta = secreto("KEYSTORE_FILE")
            if (ruta != null) {
                storeFile = file(ruta)
                storePassword = secreto("KEYSTORE_PASSWORD")
                keyAlias = secreto("KEY_ALIAS")
                keyPassword = secreto("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    // Componentes base de AndroidX y Jetpack Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    // Base de datos local (Room)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Sistema de navegación declarativa
    implementation(libs.navigation.compose)

    // Carga de imágenes para el catálogo
    implementation(libs.coil.compose)

    // Iconografía extendida de Material Design 3
    implementation(libs.material.icons.extended)

    // Pruebas unitarias y de interfaz
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}