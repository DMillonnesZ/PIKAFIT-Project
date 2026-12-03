import java.util.Properties

// Valores locales que no se suben al repo (local.properties): url del back y el ID de cliente web de Google
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val debugApiUrl: String = localProps.getProperty("api.base.url") ?: "http://10.0.2.2:8080/"
val googleClienteWeb: String = localProps.getProperty("google.web.client.id") ?: ""

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.pikafit.movil"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.pikafit.movil"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Vacío: el botón "Continuar con Google" no aparece
        buildConfigField("String", "GOOGLE_CLIENTE_WEB", "\"$googleClienteWeb\"")
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_BASE_URL", "\"$debugApiUrl\"")
        }

        release {
            buildConfigField("String", "API_BASE_URL", "\"https://api.pikafit.invalid/\"")
            // Código reducido y ofuscado: más liviano y más difícil de leer si alguien descompila la app
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.hilt.android)
    ksp(libs.hilt.compilador)
    implementation(libs.androidx.hilt.viewmodel.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compilador)
    // Módulos: app solo los une (Hilt arma las dependencias; aquí viven el Scaffold y el NavHost)
    implementation(project(":core:dominio"))
    implementation(project(":core:red"))
    implementation(project(":core:almacenamiento"))
    implementation(project(":core:datos"))
    implementation(project(":core:plataforma"))
    implementation(project(":core:ui"))
    implementation(project(":core:navegacion"))
    implementation(project(":feature:acceso"))
    implementation(project(":feature:clinicas"))
    implementation(project(":feature:rutina"))
    implementation(project(":feature:resultados"))
    implementation(project(":feature:pase"))
    implementation(project(":feature:coach"))
    implementation(project(":feature:comunicados"))
    implementation(project(":feature:perfil"))
    // GIF y la primera imagen de los videos en las fotos que carga Coil
    implementation(libs.coil.gif)
    implementation(libs.coil.video)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.corrutinas.android)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
