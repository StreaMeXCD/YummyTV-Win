package su.afk.yummy.tv.desktop.platform

import android.content.DesktopAppInfo
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.platform.win32.WinUser
import java.awt.Rectangle
import java.awt.Window
import java.util.Properties

/**
 * Запоминает положение, размер и монитор окна между запусками: `%APPDATA%\YummyTV\window.properties`.
 *
 * Главное — «обычное» положение окна от Windows (GetWindowPlacement): оно в пикселях экрана, верно
 * при любом масштабе мониторов и сохраняется и для развёрнутого окна. Границы AWT хранятся
 * отдельно, чтобы окно сразу открылось на своём месте, без прыжка из положения по умолчанию.
 */
object WindowMemory {
    private val file get() = DesktopAppInfo.dataDir.resolve("window.properties")
    private const val SW_SHOWNORMAL = 1
    private const val SW_SHOWMINIMIZED = 2
    private const val WPF_RESTORETOMAXIMIZED = 2
    private const val MONITOR_DEFAULTTONULL = 0

    private fun load(): Properties? = runCatching {
        if (!file.isFile) null else Properties().apply { file.inputStream().use(::load) }
    }.getOrNull()

    /** Границы AWT обычного окна с прошлого запуска — для начального WindowState. */
    fun initialBounds(): Rectangle? = load()?.let { p ->
        runCatching {
            Rectangle(
                p.getProperty("awt.x").toInt(), p.getProperty("awt.y").toInt(),
                p.getProperty("awt.width").toInt(), p.getProperty("awt.height").toInt(),
            )
        }.getOrNull()
    }

    /** Вызывать при закрытии окна (и перед «картинкой в картинке», пока окно ещё обычное). */
    fun save(window: Window) {
        runCatching {
            val hwnd = WinDef.HWND(Pointer(Native.getWindowID(window)))
            val placement = BorderlessFullscreen.placementBeforeFullscreen()
                ?: WinUser.WINDOWPLACEMENT().also { User32.INSTANCE.GetWindowPlacement(hwnd, it) }
            val maximized = placement.showCmd == WinUser.SW_SHOWMAXIMIZED ||
                (placement.showCmd == SW_SHOWMINIMIZED && placement.flags and WPF_RESTORETOMAXIMIZED != 0)
            val r = placement.rcNormalPosition
            val props = load() ?: Properties()
            props["left"] = r.left.toString()
            props["top"] = r.top.toString()
            props["right"] = r.right.toString()
            props["bottom"] = r.bottom.toString()
            props["maximized"] = maximized.toString()
            props["fullscreen"] = BorderlessFullscreen.isActive.toString()
            // Границы AWT верны только у обычного окна; иначе остаются прежние.
            if (!maximized && !BorderlessFullscreen.isActive && placement.showCmd == SW_SHOWNORMAL) {
                val b = window.bounds
                props["awt.x"] = b.x.toString()
                props["awt.y"] = b.y.toString()
                props["awt.width"] = b.width.toString()
                props["awt.height"] = b.height.toString()
            }
            file.outputStream().use { props.store(it, "YummyTV window") }
        }.onFailure { System.err.println("[WindowMemory] save: $it") }
    }

    /** Вернуть окно туда, где оно было. Монитора больше нет — окно остаётся где открылось. */
    fun restore(window: Window) {
        val p = load() ?: return
        runCatching {
            val rect = WinDef.RECT().apply {
                left = p.getProperty("left").toInt()
                top = p.getProperty("top").toInt()
                right = p.getProperty("right").toInt()
                bottom = p.getProperty("bottom").toInt()
            }
            if (rect.right - rect.left < 100 || rect.bottom - rect.top < 100) return
            val user32 = User32.INSTANCE
            if (user32.MonitorFromRect(rect, MONITOR_DEFAULTTONULL) == null) return
            val hwnd = WinDef.HWND(Pointer(Native.getWindowID(window)))
            val placement = WinUser.WINDOWPLACEMENT()
            user32.GetWindowPlacement(hwnd, placement)
            placement.flags = 0
            placement.showCmd = SW_SHOWNORMAL
            placement.rcNormalPosition = rect
            user32.SetWindowPlacement(hwnd, placement)
            // Развернуть — уже на своём мониторе: развёрнутое окно Windows на другой не переносит.
            if (p.getProperty("maximized") == "true") user32.ShowWindow(hwnd, WinUser.SW_SHOWMAXIMIZED)
            if (p.getProperty("fullscreen") == "true") BorderlessFullscreen.set(window, true)
        }.onFailure { System.err.println("[WindowMemory] restore: $it") }
    }
}
