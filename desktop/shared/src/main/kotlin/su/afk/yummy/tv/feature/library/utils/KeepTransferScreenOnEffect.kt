package su.afk.yummy.tv.feature.library.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import su.afk.yummy.tv.desktop.platform.DesktopKeepAwake

/** Windows-версия: на время импорта/экспорта списка не даёт Windows уснуть. */
@Composable
fun KeepTransferScreenOnEffect(keepScreenOn: Boolean) {
    if (!keepScreenOn) return
    DisposableEffect(Unit) {
        val token = DesktopKeepAwake.acquire()
        onDispose { DesktopKeepAwake.release(token) }
    }
}
