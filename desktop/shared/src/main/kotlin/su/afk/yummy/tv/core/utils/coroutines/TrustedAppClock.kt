package su.afk.yummy.tv.core.utils.coroutines

import su.afk.yummy.tv.core.common.coroutines.AppClock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Windows-версия: Google TrustedTime нет, а часы Windows синхронизируются с NTP сами,
 * поэтому достаточно системного времени.
 */
@Singleton
class TrustedAppClock @Inject constructor() : AppClock {

    fun start() = Unit

    override fun nowMillis(): Long = System.currentTimeMillis()
}
