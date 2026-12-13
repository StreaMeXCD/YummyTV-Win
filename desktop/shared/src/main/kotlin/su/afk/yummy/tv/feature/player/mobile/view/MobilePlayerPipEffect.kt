package su.afk.yummy.tv.feature.player.mobile.view

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.media3.common.Player
import su.afk.yummy.tv.feature.player.common.PlayerSeekController
import su.afk.yummy.tv.feature.player.mobile.pip.MobilePlayerPipSession

/** Windows-версия: PiP нет. */
@Composable
internal fun MobilePlayerPipEffect(
    player: Player,
    activity: Activity?,
    pipSession: MobilePlayerPipSession,
    seekController: PlayerSeekController,
) = Unit