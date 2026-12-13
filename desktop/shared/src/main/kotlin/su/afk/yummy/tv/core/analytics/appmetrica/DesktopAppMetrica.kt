package su.afk.yummy.tv.core.analytics.appmetrica

import android.content.Context
import su.afk.yummy.tv.core.analytics.api.AnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.initialize.AnalyticsInitializer
import su.afk.yummy.tv.core.analytics.logcat.LogcatAnalyticsTracker
import javax.inject.Inject
import javax.inject.Singleton

// Windows-версия: AppMetrica (Яндекс) есть только для Android. Аналитика не отправляется,
// события пишутся в лог так же, как в debug-сборке Android-приложения.

@Singleton
internal class AppMetricaAnalyticsTracker @Inject constructor(
    logcat: LogcatAnalyticsTracker,
) : AnalyticsTracker by logcat

internal class AppMetricaAnalyticsInitializer @Inject constructor() : AnalyticsInitializer {
    override fun initialize(context: Context, apiKey: String) = Unit
}

internal class AppMetricaDeviceIdProvider @Inject constructor() : AnalyticsDeviceIdProvider {
    override suspend fun deviceId(): String? = null
}
