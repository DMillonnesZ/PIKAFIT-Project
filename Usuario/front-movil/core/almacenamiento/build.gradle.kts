// Lo que se guarda en el celular (tokens cifrados con el Keystore). Cambiarlo no toca nada más
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.pikafit.movil.core.almacenamiento"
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
    implementation(project(":core:red"))
    implementation(project(":core:datos"))
    implementation(libs.androidx.core.ktx)
}
