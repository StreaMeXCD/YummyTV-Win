package su.afk.yummy.tv.feature.player.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import su.afk.yummy.tv.desktop.player.VlcPlayer

/**
 * Windows-версия «системной громкости»: громкость самого плеера (VLC) — как микшер Windows
 * для этого приложения. Жест громкости и колесо мыши меняют её в пределах 0–100 %.
 */
@Stable
class PlayerSystemVolumeController internal constructor() {
    private val player get() = VlcPlayer.instance

    fun currentFraction(): Float = player.volume.coerceIn(0f, 1f)

    fun setFraction(fraction: Float): Float {
        val value = fraction.coerceIn(0f, 1f)
        player.volume = value
        return value
    }

    fun stepBy(delta: Float): Float = setFraction(currentFraction() + delta)
}

@Composable
fun rememberPlayerSystemVolumeController(): PlayerSystemVolumeController = remember { PlayerSystemVolumeController() }