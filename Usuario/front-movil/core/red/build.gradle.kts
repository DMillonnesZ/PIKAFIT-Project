// Cliente HTTP: Retrofit, token, renovación ante un 401 y errores del back convertidos a ErrorDominio
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serializacion)
}

android {
    namespace = "com.pikafit.movil.core.red"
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
    implementation(project(":core:dominio"))
    api(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serializacion)
    api(libs.okhttp)
    implementation(libs.okhttp.registro)
    api(libs.kotlinx.serializacion.json)
}
