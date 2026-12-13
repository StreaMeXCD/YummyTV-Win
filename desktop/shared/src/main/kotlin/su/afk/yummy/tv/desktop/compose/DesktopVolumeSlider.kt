package su.afk.yummy.tv.desktop.compose

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import su.afk.yummy.tv.desktop.player.VlcPlayer
import kotlin.math.roundToInt

/**
 * Громкость в панели плеера Windows-версии: значок (клик — без звука / вернуть) и ползунок
 * 0–100 %. Колесо мыши над ползунком меняет громкость шагами по 5 %. Это громкость самого
 * плеера (VLC), системная громкость Windows не трогается.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DesktopVolumeSlider(modifier: Modifier = Modifier) {
    val player = VlcPlayer.instance
    var volume by remember { mutableFloatStateOf(player.volume.coerceIn(0f, 1f)) }
    var beforeMute by remember { mutableFloatStateOf(0.5f) }
    DisposableEffect(player) {
        // Жест громкости и другие места меняют её тоже — ползунок следует за плеером.
        val sync = object : Player.Listener {
            override fun onVolumeChanged(value: Float) {
                volume = value.coerceIn(0f, 1f)
            }
        }
        player.addListener(sync)
        onDispose { player.removeListener(sync) }
    }

    fun set(value: Float) {
        val v = ((value.coerceIn(0f, 1f) * 100).roundToInt()) / 100f
        volume = v
        player.volume = v
    }

    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = {
                if (volume > 0f) {
                    beforeMute = volume
                    set(0f)
                } else {
                    set(beforeMute.takeIf { it > 0f } ?: 0.5f)
                }
            },
        ) {
            Icon(
                imageVector = when {
                    volume <= 0f -> Icons.AutoMirrored.Filled.VolumeOff
                    volume < 0.5f -> Icons.AutoMirrored.Filled.VolumeDown
                    else -> Icons.AutoMirrored.Filled.VolumeUp
                },
                contentDescription = if (volume > 0f) "Выключить звук" else "Включить звук",
                tint = Color.White,
            )
        }
        Slider(
            value = volume,
            onValueChange = ::set,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.3f),
            ),
            modifier = Modifier
                .width(120.dp)
                .onPointerEvent(PointerEventType.Scroll) { event ->
                    val dy = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                    if (dy != 0f) set(volume - dy * 0.05f)
                },
        )
    }
}
