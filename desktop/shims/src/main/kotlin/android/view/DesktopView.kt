package android.view

import android.content.Context
import android.content.DesktopApplicationContext

/** Windows-заглушка View: используется только ради keepScreenOn и контекста. */
open class View(val context: Context = DesktopApplicationContext) {
    var keepScreenOn: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            DesktopViewHooks.onKeepScreenOn(value)
        }

    companion object {
        const val SYSTEM_UI_FLAG_FULLSCREEN = 4
    }
}

/** Связь заглушек с окном приложения (заполняет :app). */
object DesktopViewHooks {
    @Volatile var onKeepScreenOn: (Boolean) -> Unit = {}
    @Volatile var onFullscreen: (Boolean) -> Unit = {}
}

class Window {
    var attributes: WindowManager.LayoutParams = WindowManager.LayoutParams()
    val decorView: View = View()
    fun addFlags(flags: Int) {
        if (flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0) decorView.keepScreenOn = true
    }
    fun clearFlags(flags: Int) {
        if (flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0) decorView.keepScreenOn = false
    }
}

interface WindowManager {
    class LayoutParams {
        @JvmField var screenBrightness: Float = BRIGHTNESS_OVERRIDE_NONE
        @JvmField var flags: Int = 0

        companion object {
            const val BRIGHTNESS_OVERRIDE_NONE = -1f
            const val BRIGHTNESS_OVERRIDE_OFF = 0f
            const val BRIGHTNESS_OVERRIDE_FULL = 1f
            const val FLAG_KEEP_SCREEN_ON = 0x80
            const val FLAG_FULLSCREEN = 0x400
        }
    }
}