package su.afk.yummy.tv.feature.player.common.service

import su.afk.yummy.tv.desktop.player.VlcStreamHeaders
import su.afk.yummy.tv.desktop.player.VlcStreamProxy
import okhttp3.OkHttpClient
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Windows-версия: заголовки потока уходят в локальный прокси VLC ([VlcStreamProxy]), который
 * ходит в сеть через OkHttpClient приложения. Офлайн-кэш загрузок на Windows не используется.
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
}

data class PlayerTrackSelectionConfig(
    val audioTrackPolicy: PlayerAudioTrackPolicy = PlayerAudioTrackPolicy.Default,
    val isOfflinePlayback: Boolean = false,
)

@Singleton
class DefaultPlayerPlaybackConfig @Inject constructor(
    okHttpClient: OkHttpClient,
) : PlayerPlaybackConfig {

    init {
        VlcStreamProxy.client = okHttpClient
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
}