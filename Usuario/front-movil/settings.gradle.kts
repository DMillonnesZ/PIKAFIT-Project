pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "PikaFit"

// Monolito modular: app une todo; core es la base compartida; cada feature es una sección de la app
include(":app")
include(":core:dominio")
include(":core:red")
include(":core:almacenamiento")
include(":core:datos")
include(":core:plataforma")
include(":core:ui")
include(":core:navegacion")
include(":feature:acceso")
include(":feature:clinicas")
include(":feature:rutina")
include(":feature:resultados")
include(":feature:pase")
include(":feature:coach")
include(":feature:comunicados")
include(":feature:perfil")
