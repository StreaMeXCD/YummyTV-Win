package su.afk.yummy.tv.desktop.image

import android.content.DesktopAppInfo
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import su.afk.yummy.tv.android.image.StaticAssetCacheStrategy
import su.afk.yummy.tv.android.image.YaniStaticHostMapper
import su.afk.yummy.tv.core.model.anime.utils.PosterMirrorFallbackInitializer
import su.afk.yummy.tv.core.network.okHttpKtorClient
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAuthConfig
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailFetcher
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailKeyer
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailResolver
import su.afk.yummy.tv.core.utils.kodik.KodikThumbnailCacheIO
import javax.inject.Inject
import javax.inject.Singleton

/** Windows-версия CoilImageLoaderInstaller из :app: тот же набор компонентов, AVIF — через VLC, без анимированного WebP. */
@Singleton
class DesktopImageLoaderInstaller @Inject internal constructor(
    private val okHttpClient: OkHttpClient,
    private val episodeThumbnailResolver: EpisodeThumbnailResolver,
    private val kodikThumbnailCacheIO: KodikThumbnailCacheIO,
    private val posterMirrorFallbackInitializers: Set<@JvmSuppressWildcards PosterMirrorFallbackInitializer>,
) {
    @OptIn(ExperimentalCoilApi::class)
    fun install() {
        // Запасные источники постеров (на Android — AppStartupRunner).
        posterMirrorFallbackInitializers.forEach { it.register() }
        SingletonImageLoader.setSafe { context ->
            val imageHttpClient = okHttpKtorClient(okHttpClient)
            ImageLoader.Builder(context)
                .crossfade(true)
                .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.2).build() }
                .diskCache {
                    DiskCache.Builder()
                        .directory(DesktopAppInfo.cacheDir.resolve("image_cache").toOkioPath())
                        .maxSizeBytes(300L * 1024 * 1024)
                        .build()
                }
                .components {
                    add(YaniStaticHostMapper())
                    add(AvifCoilDecoder.Factory())
                    add(EpisodeThumbnailKeyer())
                    add(EpisodeThumbnailFetcher.Factory(episodeThumbnailResolver, kodikThumbnailCacheIO))
                    add(
                        KtorNetworkFetcherFactory(
                            httpClient = { imageHttpClient },
                            cacheStrategy = {
                                StaticAssetCacheStrategy(
                                    staticPrefixes = { StaticMirrorAuthConfig.baseUrls.map { base -> "${base.trimEnd('/')}/static/" } },
                                )
                            },
                        ),
                    )
                }
                .build()
        }
    }
}