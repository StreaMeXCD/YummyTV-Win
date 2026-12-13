package su.afk.yummy.tv.feature.player.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.media3.common.Player
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleStyleSettings

/** Windows-версия: субтитры рисует сам VLC прямо в кадре, отдельный слой не нужен. */
@Composable
fun PlayerSubtitleOverlay(
    player: Player?,
    style: PlayerSubtitleStyleSettings,
    modifier: Modifier = Modifier,
) = Unit