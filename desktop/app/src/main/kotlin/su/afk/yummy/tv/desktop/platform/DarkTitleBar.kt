package su.afk.yummy.tv.desktop.platform

import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import java.awt.Window

/** Тёмный заголовок окна Windows 10/11 (DWMWA_USE_IMMERSIVE_DARK_MODE), под тёмную тему приложения. */
object DarkTitleBar {
    private interface Dwm : StdCallLibrary {
        fun DwmSetWindowAttribute(hwnd: WinDef.HWND, attribute: Int, value: IntByReference, size: Int): Int
    }

    private val dwm: Dwm? by lazy { runCatching { Native.load("dwmapi", Dwm::class.java) }.getOrNull() }

    fun apply(window: Window) {
        runCatching {
            val hwnd = WinDef.HWND(Pointer(Native.getWindowID(window)))
            val dark = IntByReference(1)
            // 20 — Windows 11 и 10 20H1+, 19 — ранние сборки Windows 10.
            if (dwm?.DwmSetWindowAttribute(hwnd, 20, dark, 4) != 0) {
                dwm?.DwmSetWindowAttribute(hwnd, 19, dark, 4)
            }
        }
    }
}
