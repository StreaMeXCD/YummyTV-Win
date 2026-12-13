package androidx.activity.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import su.afk.yummy.tv.desktop.shim.DesktopBackDispatcher

/**
 * Windows-версия Android BackHandler. «Назад» на ПК — Esc, кнопка «назад» мыши и Alt+←;
 * их обрабатывает корень приложения через [DesktopBackDispatcher]. Последний
 * зарегистрированный активный обработчик срабатывает первым — как на Android.
 */
@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    val callback = remember { DesktopBackDispatcher.Callback(enabled, onBack) }
    SideEffect {
        callback.enabled = enabled
        callback.onBack = onBack
    }
    DisposableEffect(callback) {
        DesktopBackDispatcher.register(callback)
        onDispose { DesktopBackDispatcher.unregister(callback) }
    }
}
