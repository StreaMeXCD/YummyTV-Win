// Заглушки Android/Hilt API для Windows-сборки: позволяют компилировать исходники основного
// репозитория без изменений. Пакеты совпадают с оригинальными (dagger.hilt.*, android.*, androidx.*).
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    api(desk.dagger)
    api(libs.javax.inject)
    api(libs.kotlinx.coroutines.core)
    api(desk.kotlinx.coroutines.swing)
    api(desk.compose.runtime)
    api(desk.compose.ui)
    api(desk.compose.foundation)
    api(desk.lifecycle.viewmodel.compose)
    api(desk.lifecycle.runtime.compose)
}
