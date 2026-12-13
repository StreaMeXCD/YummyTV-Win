package su.afk.yummy.tv.desktop.platform

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.platform.win32.WinUser
import java.awt.Window

/**
 * Полный экран «окном без рамки на весь монитор», как у браузеров и плееров.
 *
 * WindowPlacement.Fullscreen в Compose на Windows — монопольный режим AWT
 * (GraphicsDevice.setFullScreenWindow): AWT сворачивает такое окно, как только оно теряет фокус,
 * и работать на соседнем мониторе с видео на весь экран нельзя. Здесь окно остаётся обычным:
 * у него только убираются заголовок и рамка, а размер — во весь монитор, на котором оно стоит.
 */
object BorderlessFullscreen {
    private const val GWL_STYLE = -16
    private const val WS_CAPTION = 0x00C00000
    private const val WS_THICKFRAME = 0x00040000
    private const val SW_RESTORE = 9
    private const val MONITOR_DEFAULTTONEAREST = 2
    private const val SWP_NOZORDER = 0x0004
    private const val SWP_NOACTIVATE = 0x0010
    private const val SWP_FRAMECHANGED = 0x0020

    var isActive by mutableStateOf(false)
        private set

    private var savedStyle = 0
    private var savedPlacement: WinUser.WINDOWPLACEMENT? = null

    /** Положение окна до полного экрана (что вернётся при выходе из него); null — не в полном экране. */
    fun placementBeforeFullscreen(): WinUser.WINDOWPLACEMENT? = if (isActive) savedPlacement else null

    fun toggle(window: Window) = set(window, !isActive)

    fun set(window: Window, fullscreen: Boolean) {
        if (fullscreen == isActive) return
        runCatching {
            val user32 = User32.INSTANCE
            val hwnd = WinDef.HWND(Pointer(Native.getWindowID(window)))
            if (fullscreen) {
                val placement = WinUser.WINDOWPLACEMENT()
                user32.GetWindowPlacement(hwnd, placement)
                savedPlacement = placement
                savedStyle = user32.GetWindowLong(hwnd, GWL_STYLE)
                // Развёрнутое окно сначала восстанавливаем: иначе Windows держит его в рабочей
                // области монитора, без места под панель задач.
                if (placement.showCmd == WinUser.SW_SHOWMAXIMIZED) user32.ShowWindow(hwnd, SW_RESTORE)
                val monitor = WinUser.MONITORINFO()
                user32.GetMonitorInfo(user32.MonitorFromWindow(hwnd, MONITOR_DEFAULTTONEAREST), monitor)
                val r = monitor.rcMonitor
                user32.SetWindowLong(hwnd, GWL_STYLE, savedStyle and (WS_CAPTION or WS_THICKFRAME).inv())
                user32.SetWindowPos(
                    hwnd, null, r.left, r.top, r.right - r.left, r.bottom - r.top,
                    SWP_NOZORDER or SWP_NOACTIVATE or SWP_FRAMECHANGED,
                )
            } else {
                user32.SetWindowLong(hwnd, GWL_STYLE, savedStyle)
                // Прежние размер, положение и «развёрнуто» — одной структурой Windows.
                savedPlacement?.let { user32.SetWindowPlacement(hwnd, it) }
                user32.SetWindowPos(
                    hwnd, null, 0, 0, 0, 0,
                    SWP_NOZORDER or SWP_NOACTIVATE or SWP_FRAMECHANGED or 0x0001 /* NOSIZE */ or 0x0002, /* NOMOVE */
                )
                savedPlacement = null
            }
            isActive = fullscreen
        }
    }
}
