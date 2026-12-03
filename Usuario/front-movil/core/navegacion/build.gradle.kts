// Rutas de la app: las secciones navegan entre sí sin conocerse
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serializacion)
}

android {
    namespace = "com.pikafit.movil.core.navegacion"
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
    implementation(libs.kotlinx.serializacion.json)
}
