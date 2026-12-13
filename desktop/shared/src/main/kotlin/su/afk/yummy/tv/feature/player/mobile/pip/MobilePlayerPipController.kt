package su.afk.yummy.tv.feature.player.mobile.pip

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Windows-версия: системного «картинка в картинке» нет, плеер — обычная часть окна. */
object MobilePlayerPipController {
    var isInPictureInPictureMode by mutableStateOf(false)

    internal fun createSession(): MobilePlayerPipSession = MobilePlayerPipSession()
    internal fun registerSession(session: MobilePlayerPipSession) = Unit
    internal fun unregisterSession(session: MobilePlayerPipSession) = Unit
    fun updatePictureInPictureMode(enabled: Boolean) = Unit
    fun shouldKeepPlayingOnPause(): Boolean = false
    fun canEnter(context: Context): Boolean = false
    fun suppressAutoEnterForCastPicker() = Unit
    fun enterIfPlaying(activity: Activity): Boolean = false
    fun enterOnBack(context: Context): Boolean = false
    fun enter(activity: Activity): Boolean = false
    fun handleAction(action: String?) = Unit
    fun findActivity(context: Context): Activity? = null
}