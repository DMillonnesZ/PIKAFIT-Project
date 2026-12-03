// Reglas del negocio: modelos, contratos y validaciones. Kotlin puro: no usa nada de Android
plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.pikafit.movil.core.dominio"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    api(libs.kotlinx.corrutinas.core)
    testImplementation(libs.junit)
}
