package su.afk.yummy.tv.feature.player.common.service

import su.afk.yummy.tv.core.common.player.AllohaEdgeHash
import su.afk.yummy.tv.core.network.di.StreamingOkHttp
import su.afk.yummy.tv.desktop.player.VlcStreamHeaders
import su.afk.yummy.tv.desktop.player.VlcStreamProxy
import su.afk.yummy.tv.feature.player.common.OkCdnFailoverInterceptor
import okhttp3.OkHttpClient
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Windows-версия: заголовки потока уходят в локальный прокси VLC ([VlcStreamProxy]), который
 * ходит в сеть через OkHttpClient приложения — с теми же перехватчиками, что у плеера на Android
 * (PlayerDataSourceFactory): переключение CDN и живые токены Alloha. Офлайн-кэш загрузок на
 * Windows не используется.
 */
interface PlayerPlaybackConfig {
    fun updateStream(
        headers: Map<String, String>,
        offlineCacheKey: String?,
        offlineManifestUri: String?,
        offlineCacheKeyScheme: Int,
        useRotatingHlsCacheKeys: Boolean,
        audioTrackPolicy: PlayerAudioTrackPolicy,
        isOfflinePlayback: Boolean,
        isLocalFile: Boolean,
        silentReconnectEnabled: Boolean,
    )

    fun trackSelectionConfig(): PlayerTrackSelectionConfig
    fun silentReconnectEnabled(): Boolean

    /** Текущий сдвиг тайминга субтитров в миллисекундах. */
    fun subtitleSyncOffsetMs(): Long = 0L

    /** Обновляет сдвиг тайминга субтитров без переподготовки потока. */
    fun setSubtitleSyncOffsetMs(offsetMs: Long) {}
}

data class PlayerTrackSelectionConfig(
    val audioTrackPolicy: PlayerAudioTrackPolicy = PlayerAudioTrackPolicy.Default,
    val isOfflinePlayback: Boolean = false,
)

@Singleton
class DefaultPlayerPlaybackConfig @Inject constructor(
    @StreamingOkHttp okHttpClient: OkHttpClient,
) : PlayerPlaybackConfig {

    init {
        VlcStreamProxy.client = okHttpClient.newBuilder()
            .addInterceptor(OkCdnFailoverInterceptor())
            .addInterceptor { chain ->
                // Как в PlayerDataSourceFactory: токены Alloha меняются во время просмотра и у
                // плейлистов (playlist_hash / pnc) свои, у сегментов (edge_hash) свои; трогаем только
                // запросы, помеченные как Alloha.
                val request = chain.request()
                val hasMarker = request.header(AllohaEdgeHash.REQUEST_MARKER) != null
                val alloha = hasMarker || request.header(AllohaEdgeHash.HEADER) != null
                val outgoing = if (alloha) {
                    val token = AllohaEdgeHash.tokenForRequest(request.url.toString())
                    request.newBuilder().apply {
                        if (hasMarker) removeHeader(AllohaEdgeHash.REQUEST_MARKER)
                        if (token != null) header(AllohaEdgeHash.HEADER, token)
                    }.build()
                } else {
                    request
                }
                val response = chain.proceed(outgoing)
                if (alloha && response.isSuccessful) {
                    response.body.contentLength().takeIf { it > 0 }?.let(AllohaEdgeHash.bytesLoaded::addAndGet)
                }
                response
            }
            .build()
    }

    @Volatile
    private var trackSelection = PlayerTrackSelectionConfig()

    @Volatile
    private var silentReconnect = false

    override fun updateStream(
        headers: Map<String, String>,
        offlineCacheKey: String?,
        offlineManifestUri: String?,
        offlineCacheKeyScheme: Int,
        useRotatingHlsCacheKeys: Boolean,
        audioTrackPolicy: PlayerAudioTrackPolicy,
        isOfflinePlayback: Boolean,
        isLocalFile: Boolean,
        silentReconnectEnabled: Boolean,
    ) {
        VlcStreamHeaders.current = headers.toMap()
        silentReconnect = silentReconnectEnabled
        trackSelection = PlayerTrackSelectionConfig(audioTrackPolicy, isOfflinePlayback)
    }

    override fun trackSelectionConfig(): PlayerTrackSelectionConfig = trackSelection
    override fun silentReconnectEnabled(): Boolean = silentReconnect

    @Volatile
    private var subtitleSyncOffset = 0L

    override fun subtitleSyncOffsetMs(): Long = subtitleSyncOffset

    override fun setSubtitleSyncOffsetMs(offsetMs: Long) {
        subtitleSyncOffset = offsetMs
    }
}