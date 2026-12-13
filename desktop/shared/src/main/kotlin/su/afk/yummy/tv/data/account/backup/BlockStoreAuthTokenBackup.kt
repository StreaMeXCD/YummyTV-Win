package su.afk.yummy.tv.data.account.backup

import android.content.Context
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker

/**
 * Windows-версия: Google Block Store (резервная копия токена в аккаунте Google при переустановке)
 * на ПК недоступен. Токен и так хранится в профиле пользователя Windows, копия не нужна.
 */
class BlockStoreAuthTokenBackup(
    @Suppress("UNUSED_PARAMETER") context: Context,
    @Suppress("UNUSED_PARAMETER") analyticsTracker: AnalyticsTracker,
) : AuthTokenBackup {
    override suspend fun save(token: String) = Unit

    override suspend fun restore(): String? = null

    override suspend fun clear() = Unit
}
