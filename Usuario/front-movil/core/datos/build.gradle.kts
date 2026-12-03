// Implementa los repositorios del dominio: el único módulo que sabe de dónde salen los datos
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.kotlin.serializacion)
}

android {
    namespace = "com.pikafit.movil.core.datos"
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
    implementation(libs.hilt.android)
    ksp(libs.hilt.compilador)
    api(project(":core:dominio"))
    implementation(project(":core:red"))
}
