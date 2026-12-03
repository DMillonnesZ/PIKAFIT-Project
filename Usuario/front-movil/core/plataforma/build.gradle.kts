// Implementaciones de Android: inicio con Google, avisos en segundo plano y más
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.pikafit.movil.core.plataforma"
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
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compilador)
    implementation(project(":core:dominio"))
    implementation(project(":core:ui"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.google.id)
    implementation(libs.play.services.ubicacion)
    implementation(libs.play.services.escaner)
    implementation(libs.kotlinx.corrutinas.android)
}
