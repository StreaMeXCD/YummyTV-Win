package su.afk.yummy.tv.desktop

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.ui.compose.ContentFrame
import kotlinx.coroutines.delay
import su.afk.yummy.tv.desktop.player.VlcPlayer
import su.afk.yummy.tv.desktop.player.VlcStreamHeaders

/**
 * Самопроверка плеера: `YummyTV --player-selftest <url> [header=value ...]`.
 * Проигрывает поток через VLC и локальный прокси, печатает состояние и закрывается.
 */
fun runPlayerSelfTest(args: List<String>) {
    val url = args.first()
    VlcStreamHeaders.current = args.drop(1).mapNotNull { arg ->
        arg.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] }
    }.toMap()
    println("SELFTEST vlcAvailable=${VlcPlayer.isAvailable}")
    application {
        Window(onCloseRequest = ::exitApplication, title = "YummyTV player self-test", state = rememberWindowState(size = DpSize(800.dp, 480.dp))) {
            val player = VlcPlayer.instance
            LaunchedEffect(Unit) {
                var frames = 0
                player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) = println("SELFTEST state=$playbackState")
                    override fun onIsPlayingChanged(isPlaying: Boolean) = println("SELFTEST playing=$isPlaying")
                    override fun onRenderedFirstFrame() = println("SELFTEST firstFrame")
                    override fun onPlayerError(error: PlaybackException) = println("SELFTEST error=${error.errorCodeName} ${error.message}")
                    override fun onTracksChanged(tracks: androidx.media3.common.Tracks) =
                        println("SELFTEST tracks=" + tracks.groups.joinToString { "${it.mediaTrackGroup.id}:${it.getTrackFormat(0)}" })
                })
                player.setMediaItem(MediaItem.fromUri(url), 5_000)
                player.prepare()
                player.play()
                repeat(16) {
                    delay(1_000)
                    frames = player.frames.frameTick.longValue.toInt()
                    println("SELFTEST t=${it + 1}s pos=${player.currentPosition} dur=${player.duration} frames=$frames size=${player.videoSize}")
                }
                player.seekTo(30_000)
                delay(3_000)
                println("SELFTEST afterSeek pos=${player.currentPosition}")
                player.stop()
                exitApplication()
            }
            ContentFrame(player = player, modifier = Modifier.fillMaxSize())
        }
    }
}
