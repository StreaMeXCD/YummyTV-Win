// Windows-замена Media3 (ExoPlayer): та часть API androidx.media3, которой пользуется интерфейс плеера,
// реализованная поверх VLC (vlcj). Based on YummyTV — https://github.com/Helandy/YummyTV
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    api(project(":shims"))
    api(desk.vlcj)
    api(libs.okhttp)
    implementation(desk.compose.foundation)
    implementation(desk.compose.ui)
}