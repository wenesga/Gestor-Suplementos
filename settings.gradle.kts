pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Suplementos"
include(":app")

// Tema padrão compartilhado por todos os apps (pasta irmã D:/REPOSITORIO/Tema-Padrao).
include(":tema")
project(":tema").projectDir = file("../Tema-Padrao/tema")
