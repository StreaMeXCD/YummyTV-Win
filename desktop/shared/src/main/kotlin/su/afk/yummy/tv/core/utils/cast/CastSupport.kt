package su.afk.yummy.tv.core.utils.cast

import android.content.Context

/** Windows-версия: Chromecast (Google Play Services) недоступен. */
object CastSupport {
    enum class Status { SUPPORTED, TELEVISION, PLAY_SERVICES_TOO_OLD, CHECK_FAILED }

    data class Decision(
        val status: Status,
        val gmsApkVersion: Int? = null,
        val availabilityCode: Int? = null,
        val error: Throwable? = null,
    ) {
        val isSupported: Boolean get() = status == Status.SUPPORTED
    }

    val isSupported: Boolean get() = false
    fun isSupported(context: Context): Boolean = false
    fun decision(context: Context): Decision = Decision(Status.PLAY_SERVICES_TOO_OLD)
}