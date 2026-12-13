// Windows-сборка YummyTV. Based on YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, см. ../NOTICE).
//
// Отдельная Gradle-сборка без Android SDK: исходники модулей core/feature/source берутся
// прямо из основного репозитория (см. buildSrc/RepoModules.kt), Android- и Hilt-API
// подменяются заглушками из :shims, а платформенные файлы — версиями из src/ этой папки.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        create("libs") { from(files("../gradle/libs.versions.toml")) }
        create("desk") { from(files("gradle/desktop.versions.toml")) }
    }
}

rootProject.name = "YummyTV-Desktop"

include(":shims")
include(":media3-vlc")
include(":shared")
include(":app")
