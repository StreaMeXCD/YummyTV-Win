package su.afk.yummy.tv.feature.player.mobile.cast

import android.content.Context
import androidx.compose.runtime.Composable
import su.afk.yummy.tv.feature.player.mobile.model.MobileCastConnectionState

/** Windows-версия: Chromecast не поддерживается. */
@Composable
internal fun rememberMobileCastConnectionState(): MobileCastConnectionState = MobileCastConnectionState(null)

internal fun stopCasting(context: Context) = Unit