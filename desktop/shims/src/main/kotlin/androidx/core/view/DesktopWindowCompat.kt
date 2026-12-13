package androidx.core.view

import android.view.DesktopViewHooks
import android.view.View
import android.view.Window

/**
 * Windows-версия управления системными панелями: «скрыть системные панели» в плеере
 * переводит окно в полноэкранный режим, «показать» — возвращает обычный.
 */
object WindowCompat {
    @JvmStatic
    fun getInsetsController(window: Window, view: View): WindowInsetsControllerCompat = WindowInsetsControllerCompat(window, view)

    @JvmStatic
    fun setDecorFitsSystemWindows(window: Window, decorFitsSystemWindows: Boolean) = Unit
}

class WindowInsetsControllerCompat(window: Window, view: View) {
    var systemBarsBehavior: Int = BEHAVIOR_DEFAULT
    var isAppearanceLightStatusBars: Boolean = false
    var isAppearanceLightNavigationBars: Boolean = false

    fun hide(types: Int) {
        if (types and WindowInsetsCompat.Type.systemBars() != 0) DesktopViewHooks.onFullscreen(true)
    }

    fun show(types: Int) {
        if (types and WindowInsetsCompat.Type.systemBars() != 0) DesktopViewHooks.onFullscreen(false)
    }

    companion object {
        const val BEHAVIOR_DEFAULT = 1
        const val BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE = 2
        const val BEHAVIOR_SHOW_BARS_BY_TOUCH = 0
        const val BEHAVIOR_SHOW_BARS_BY_SWIPE = 1
    }
}

class WindowInsetsCompat {
    object Type {
        @JvmStatic fun statusBars(): Int = 1
        @JvmStatic fun navigationBars(): Int = 2
        @JvmStatic fun systemBars(): Int = 3
        @JvmStatic fun displayCutout(): Int = 128
        @JvmStatic fun ime(): Int = 8
    }
}