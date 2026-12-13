package su.afk.yummy.tv.desktop.di

import android.content.DesktopAppInfo
import androidx.lifecycle.SavedStateHandle
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import su.afk.yummy.tv.android.outbox.PendingMutationFlushRunner
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.model.settings.ImageFormatSupport
import su.afk.yummy.tv.core.storage.outbox.PendingMutationSyncScheduler
import su.afk.yummy.tv.core.tv.api.ITvIntegration
import su.afk.yummy.tv.core.utils.coroutines.di.IoApplicationScope
import su.afk.yummy.tv.core.utils.system.ImageCacheCleaner
import su.afk.yummy.tv.domain.player.model.PlayerCachePurgeResult
import su.afk.yummy.tv.domain.player.repository.PlayerPlaybackCacheRepository
import su.afk.yummy.tv.domain.update.model.AppRelease
import su.afk.yummy.tv.domain.update.model.AppReleaseNotes
import su.afk.yummy.tv.domain.update.model.UpdateDownloadState
import su.afk.yummy.tv.domain.update.repository.ApkInstallRepository
import su.afk.yummy.tv.domain.update.repository.UpdateDownloadRepository
import su.afk.yummy.tv.domain.update.repository.UpdateRepository
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRequest
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRestartStream
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.VideoExportDestination
import su.afk.yummy.tv.domain.videodownload.model.VideoExportSource
import su.afk.yummy.tv.domain.videodownload.model.VideoExportStatus
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadExportRepository
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadRepository
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.player.IMobilePlayerEntry
import su.afk.yummy.tv.feature.videodownload.IMobileVideoDownloadEntry
import java.io.File
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/**
 * Привязки, которые на Android даёт модуль :app или модули, не перенесённые на Windows
 * (загрузки видео, обновление APK, TV-каналы). Телефонные и TV-функции здесь — пустые заглушки.
 */
@Module
@InstallIn(SingletonComponent::class)
internal interface DesktopPlatformModule {

    @Binds @Singleton
    fun pendingMutationFlusher(impl: PendingMutationFlushRunner): PendingMutationFlusher

    @Binds @Singleton
    fun pendingMutationSyncScheduler(impl: DesktopPendingMutationSyncScheduler): PendingMutationSyncScheduler

    @Binds
    fun imageFormatSupport(impl: DesktopImageFormatSupport): ImageFormatSupport

    @Binds
    fun imageCacheCleaner(impl: DesktopImageCacheCleaner): ImageCacheCleaner

    @Binds @Singleton
    fun tvIntegration(impl: NoTvIntegration): ITvIntegration

    @Binds @Singleton
    fun videoDownloadRepository(impl: NoVideoDownloadRepository): VideoDownloadRepository

    @Binds @Singleton
    fun videoDownloadExportRepository(impl: NoVideoDownloadExportRepository): VideoDownloadExportRepository

    @Binds
    fun playerPlaybackCacheRepository(impl: NoPlayerPlaybackCacheRepository): PlayerPlaybackCacheRepository

    @Binds
    fun updateRepository(impl: NoUpdateRepository): UpdateRepository

    @Binds
    fun updateDownloadRepository(impl: NoUpdateDownloadRepository): UpdateDownloadRepository

    @Binds
    fun apkInstallRepository(impl: NoApkInstallRepository): ApkInstallRepository

    companion object {
        @Provides
        @Named("appVersionName")
        fun appVersionName(): String = android.content.pm.DesktopAppVersion.name

        /** На Android SavedStateHandle даёт ViewModelComponent; на Windows состояние не переживает процесс. */
        @Provides
        fun savedStateHandle(): SavedStateHandle = SavedStateHandle()

        /** Экраны загрузок нет: на Windows видео смотрят онлайн. */
        @Provides
        fun videoDownloadEntry(): IMobileVideoDownloadEntry = object : IMobileVideoDownloadEntry {
            override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) = Unit
        }
    }
}

/** Отправляет очередь отложенных мутаций через пару секунд после постановки (на Android — WorkManager). */
@Singleton
internal class DesktopPendingMutationSyncScheduler @Inject constructor(
    private val flusher: dagger.Lazy<PendingMutationFlusher>,
    @IoApplicationScope private val scope: CoroutineScope,
) : PendingMutationSyncScheduler {
    private var job: Job? = null

    @Synchronized
    override fun scheduleFlush() {
        job?.cancel()
        job = scope.launch {
            var delayMs = 2_000L
            while (!flusher.get().flush()) {
                delay(delayMs)
                delayMs = (delayMs * 2).coerceAtMost(15 * 60_000L)
            }
        }
    }
}

/** Skia на Windows декодирует AVIF не всегда — запрашиваем привычные форматы. */
internal class DesktopImageFormatSupport @Inject constructor() : ImageFormatSupport {
    override suspend fun isAvifSupported(): Boolean = false
}

internal class DesktopImageCacheCleaner @Inject constructor() : ImageCacheCleaner {
    override suspend fun clear() {
        File(DesktopAppInfo.cacheDir, "image_cache").deleteRecursively()
    }
}

internal class NoTvIntegration @Inject constructor() : ITvIntegration {
    override val isSupported: Boolean = false
    override val browsableChannelRequest: SharedFlow<Long> = MutableSharedFlow()
    override val previewChannelBrowsable: StateFlow<Boolean> = MutableStateFlow(false)
    override fun start() = Unit
    override fun requestPreviewChannelBrowsable() = Unit
    override fun refreshPreviewChannelStatus() = Unit
    override fun bindBrowsableChannelRequests(
        activityResultCaller: androidx.activity.result.ActivityResultCaller,
        scope: CoroutineScope,
    ) = Unit
}

internal class NoVideoDownloadRepository @Inject constructor() : VideoDownloadRepository {
    override fun observeDownloads(): Flow<List<VideoDownloadItem>> = flowOf(emptyList())
    override fun observeStatuses(animeId: Int): Flow<Map<String, VideoDownloadItem>> = flowOf(emptyMap())
    override suspend fun getDownload(id: Long): VideoDownloadItem? = null
    override suspend fun enqueue(request: VideoDownloadRequest): VideoDownloadItem =
        throw UnsupportedOperationException("Загрузка видео в Windows-версии не поддерживается")
    override suspend fun pause(id: Long) = Unit
    override suspend fun pauseAll() = Unit
    override suspend fun resumeAll() = Unit
    override suspend fun setWifiOnly(enabled: Boolean) = Unit
    override suspend fun cancelOrDelete(id: Long) = Unit
    override suspend fun restart(id: Long, stream: VideoDownloadRestartStream?) = Unit
    override suspend fun updatePreparedStream(id: Long, stream: VideoDownloadRestartStream) = Unit
    override suspend fun updateStatus(
        id: Long,
        status: VideoDownloadStatus,
        progress: Float?,
        bytesDownloaded: Long?,
        totalBytes: Long?,
        errorMessage: String?,
    ) = Unit
}

internal class NoVideoDownloadExportRepository @Inject constructor() : VideoDownloadExportRepository {
    override fun observeDestination(): Flow<VideoExportDestination?> = flowOf(null)
    override suspend fun selectDestination(uri: String) = VideoExportDestination(uri, uri)
    override suspend fun isDestinationWritable(uri: String) = false
    override suspend fun exportedFileExists(uri: String) = false
    override suspend fun enqueue(downloadIds: List<Long>, destination: VideoExportDestination, source: VideoExportSource) = Unit
    override suspend fun enqueueAutoExportIfEnabled(downloadId: Long) = Unit
    override suspend fun cancel(downloadId: Long) = Unit
    override suspend fun updateState(
        downloadId: Long,
        status: VideoExportStatus,
        progress: Float?,
        destinationUri: String?,
        exportedFileUri: String?,
        errorMessage: String?,
    ) = Unit
}

internal class NoPlayerPlaybackCacheRepository @Inject constructor() : PlayerPlaybackCacheRepository {
    override suspend fun purge() = PlayerCachePurgeResult(entries = 0, bytes = 0)
}

/** Обновления APK с GitHub к Windows-версии не относятся. */
internal class NoUpdateRepository @Inject constructor() : UpdateRepository {
    override suspend fun latestRelease(currentVersion: String, includePrerelease: Boolean): AppRelease? = null
    override suspend fun releaseHistory(currentVersion: String, includePrerelease: Boolean): List<AppReleaseNotes> = emptyList()
}

internal class NoUpdateDownloadRepository @Inject constructor() : UpdateDownloadRepository {
    override fun start(url: String) = Unit
    override fun observe(url: String): Flow<UpdateDownloadState> = emptyFlow()
}

internal class NoApkInstallRepository @Inject constructor() : ApkInstallRepository {
    override suspend fun install(apkFile: File) = Unit
}
