package su.afk.yummy.tv.feature.player.common.service

import androidx.compose.runtime.Composable
import androidx.media3.session.MediaController
import su.afk.yummy.tv.desktop.player.VlcPlayer

/** Windows-версия: «контроллер» — сам плеер VLC (сервиса MediaSession нет). Без VLC — null. */
@Composable
fun rememberPlayerMediaController(): MediaController? =
    if (VlcPlayer.isAvailable) VlcPlayer.instance else null