package su.afk.yummy.tv.desktop.di

import su.afk.yummy.tv.core.network.yummy.SiteApiConfig
import su.afk.yummy.tv.feature.main.mobile.MobileMainGraph

/** То, что окну Windows-приложения нужно из графа (на Android это @Inject-поля MobileActivity). */
interface DesktopAppEntryPoint {
    fun mainGraph(): MobileMainGraph
    fun siteApiConfig(): SiteApiConfig
    fun imageLoaderInstaller(): su.afk.yummy.tv.desktop.image.DesktopImageLoaderInstaller
    fun appLogCollector(): su.afk.yummy.tv.core.utils.logging.AppLogCollector
    fun watchedEpisodeRuleSync(): su.afk.yummy.tv.android.startup.WatchedEpisodeRuleSync
}