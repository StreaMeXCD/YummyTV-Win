package su.afk.yummy.tv.feature.player.mobile.pip

import android.app.Activity
import su.afk.yummy.tv.feature.player.mobile.pip.model.MobilePlayerPipCallbacks

/** Windows-версия: PiP не поддерживается, сессия ничего не делает. */
internal class MobilePlayerPipSession {
    fun activate() = Unit
    fun release() = Unit
    fun setPlaying(isPlaying: Boolean, activity: Activity? = null) = Unit
    fun setEnabled(isEnabled: Boolean) = Unit
    fun setCallbacks(callbacks: MobilePlayerPipCallbacks?) = Unit
    fun setAspectRatio(width: Int, height: Int) = Unit
    fun onPictureInPictureModeChanged() = Unit
    fun shouldKeepPlayingOnPause(): Boolean = false
    fun enterIfPlaying(activity: Activity): Boolean = false
    fun enter(activity: Activity): Boolean = false
    fun handleAction(action: String?) = Unit
}