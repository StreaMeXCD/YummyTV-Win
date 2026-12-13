package su.afk.yummy.tv.feature.account.mobile.localauth.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/** Windows-версия: сканера QR из Google Play Services нет, скан сразу сообщает о неудаче. */
@Stable
internal class LocalAuthQrScannerState(private val onFailed: State<() -> Unit>) {
    val isPreparing: Boolean get() = false
    fun scan() = onFailed.value()
}

@Composable
internal fun rememberLocalAuthQrScanner(
    onScanned: (String) -> Unit,
    onFailed: () -> Unit,
): LocalAuthQrScannerState {
    val currentOnFailed = rememberUpdatedState(onFailed)
    return remember { LocalAuthQrScannerState(currentOnFailed) }
}