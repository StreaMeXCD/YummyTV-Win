package su.afk.yummy.tv.desktop.player

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.session.MediaController
import uk.co.caprica.vlcj.factory.MediaPlayerFactory
import uk.co.caprica.vlcj.media.MediaSlaveType
import uk.co.caprica.vlcj.media.TrackType
import uk.co.caprica.vlcj.player.base.MediaPlayer
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter
import uk.co.caprica.vlcj.player.embedded.EmbeddedMediaPlayer
import java.util.concurrent.CopyOnWriteArrayList
import javax.swing.SwingUtilities
import javax.swing.Timer

/**
 * Плеер Windows-версии: реализация Media3 [Player] поверх VLC (vlcj).
 *
 * Все методы вызываются из UI-потока (EDT), события VLC приходят из его потоков и
 * переправляются в EDT — как у ExoPlayer, где колбэки приходят в главный поток.
 * Видео не рисуется в отдельное окно: кадры VLC копируются в [VlcVideoFrames] и выводятся Compose.
 */
class VlcPlayer private constructor() : MediaController() {

    private val factory = MediaPlayerFactory(
        VlcDiscovery.create(),
        "--no-video-title-show",
        if (DEBUG) "-vv" else "--quiet",
        "--network-caching=2500",
        // Кадры всё равно копируются в память для Compose: аппаратный декодер (D3D11/DXVA) здесь только
        // мешает — VLC перебирает выводы под него, пересоздаёт видео и ловит «buffer deadlock».
        "--avcodec-hw=none",
        "--http-reconnect",
        "--no-snapshot-preview",
        "--no-osd",
    )
    private val vlc: EmbeddedMediaPlayer = factory.mediaPlayers().newEmbeddedMediaPlayer()
    val frames = VlcVideoFrames()

    private val listeners = CopyOnWriteArrayList<Player.Listener>()

    private var item: MediaItem? = null
    private var sessionId: String? = null
    private var pendingStartMs: Long = 0
    private var prepared = false

    private var state = Player.STATE_IDLE
    private var wantsPlay = false
    private var playing = false
    private var loading = false
    private var error: PlaybackException? = null
    private var lengthMs: Long = C.TIME_UNSET
    private var lastTimeMs: Long = 0
    private var tracks: Tracks = Tracks.EMPTY
    private var params: TrackSelectionParameters = TrackSelectionParameters.DEFAULT
    private var playbackParams = PlaybackParameters.DEFAULT
    private var vol = 1f
    private var size = VideoSize.UNKNOWN
    private var firstFrameReported = false

    /** Позиция, с которой продолжить: для HLS VLC игнорирует :start-time, догоняем после старта. */
    private var resumeAtMs: Long = 0

    /** Опрос дорожек: VLC узнаёт о них постепенно, пока разбирает поток. */
    private val tracksTimer = Timer(700) { refreshTracks() }.apply { isRepeats = false }

    init {
        vlc.videoSurface().set(factory.videoSurfaces().newVideoSurface(frames.formatCallback, frames.renderCallback, true))
        frames.onFrame = { width, height ->
            SwingUtilities.invokeLater {
                if (size.width != width || size.height != height) {
                    size = VideoSize(width, height)
                    emit(setOf(Player.EVENT_VIDEO_SIZE_CHANGED)) { it.onVideoSizeChanged(size) }
                }
                if (!firstFrameReported) {
                    firstFrameReported = true
                    emit(setOf(Player.EVENT_RENDERED_FIRST_FRAME)) { it.onRenderedFirstFrame() }
                }
            }
        }
        vlc.events().addMediaPlayerEventListener(object : MediaPlayerEventAdapter() {
            override fun opening(mediaPlayer: MediaPlayer) = ui { setLoading(true); setState(Player.STATE_BUFFERING) }

            override fun buffering(mediaPlayer: MediaPlayer, newCache: Float) = ui {
                if (state == Player.STATE_ENDED || state == Player.STATE_IDLE) return@ui
                if (newCache < 100f) {
                    setLoading(true)
                    if (!playing || newCache < 50f) setState(Player.STATE_BUFFERING)
                } else {
                    setLoading(false)
                    setState(Player.STATE_READY)
                }
            }

            override fun playing(mediaPlayer: MediaPlayer) = ui {
                setState(Player.STATE_READY)
                setPlaying(true)
                // VLC начал играть, а UI просил паузу (например, обучение поверх плеера).
                if (!wantsPlay) vlc.controls().setPause(true)
                tracksTimer.restart()
            }

            override fun paused(mediaPlayer: MediaPlayer) = ui {
                setPlaying(false)
                if (state == Player.STATE_BUFFERING) setState(Player.STATE_READY)
            }

            override fun finished(mediaPlayer: MediaPlayer) = ui {
                setPlaying(false)
                setLoading(false)
                lastTimeMs = lengthMs.takeIf { it > 0 } ?: lastTimeMs
                setState(Player.STATE_ENDED)
            }

            override fun error(mediaPlayer: MediaPlayer) = ui {
                val upstream = VlcStreamProxy.lastUpstreamError
                val code = when {
                    upstream == 0 -> PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
                    upstream != null -> PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS
                    else -> PlaybackException.ERROR_CODE_IO_UNSPECIFIED
                }
                val message = if (upstream != null && upstream > 0) "Response code: $upstream" else "VLC playback error"
                val exception = PlaybackException(message, null, code)
                error = exception
                prepared = false
                setPlaying(false)
                setLoading(false)
                emit(setOf(Player.EVENT_PLAYER_ERROR)) {
                    it.onPlayerErrorChanged(exception)
                    it.onPlayerError(exception)
                }
                setState(Player.STATE_IDLE)
            }

            override fun lengthChanged(mediaPlayer: MediaPlayer, newLength: Long) = ui {
                lengthMs = if (newLength > 0) newLength else C.TIME_UNSET
                emit(setOf(Player.EVENT_TIMELINE_CHANGED)) {}
            }

            override fun timeChanged(mediaPlayer: MediaPlayer, newTime: Long) = ui {
                val target = resumeAtMs
                if (target > 0 && vlc.status().isSeekable) {
                    resumeAtMs = 0
                    if (newTime < target - 1_500) {
                        vlc.controls().setTime(target)
                        lastTimeMs = target
                        return@ui
                    }
                }
                lastTimeMs = newTime
            }

            override fun elementaryStreamAdded(mediaPlayer: MediaPlayer, type: TrackType, id: Int) = ui { tracksTimer.restart() }
            override fun elementaryStreamDeleted(mediaPlayer: MediaPlayer, type: TrackType, id: Int) = ui { tracksTimer.restart() }
            override fun elementaryStreamSelected(mediaPlayer: MediaPlayer, type: TrackType, id: Int) = ui { tracksTimer.restart() }
        })
    }

    // region Listeners

    override fun addListener(listener: Player.Listener) {
        listeners += listener
    }

    override fun removeListener(listener: Player.Listener) {
        listeners -= listener
    }

    private fun emit(events: Set<Int>, block: (Player.Listener) -> Unit) {
        val snapshot = listeners.toList()
        snapshot.forEach(block)
        if (events.isNotEmpty()) {
            val wrapped = Player.Events(events)
            snapshot.forEach { it.onEvents(this, wrapped) }
        }
    }

    private fun setState(newState: Int) {
        if (state == newState) return
        state = newState
        emit(setOf(Player.EVENT_PLAYBACK_STATE_CHANGED)) { it.onPlaybackStateChanged(newState) }
    }

    private fun setPlaying(value: Boolean) {
        if (playing == value) return
        playing = value
        emit(setOf(Player.EVENT_IS_PLAYING_CHANGED)) { it.onIsPlayingChanged(value) }
    }

    private fun setLoading(value: Boolean) {
        if (loading == value) return
        loading = value
        emit(setOf(Player.EVENT_IS_LOADING_CHANGED)) { it.onIsLoadingChanged(value) }
    }

    // endregion

    // region Media items

    override fun setMediaItem(mediaItem: MediaItem) = setMediaItem(mediaItem, 0L)

    override fun setMediaItem(mediaItem: MediaItem, resetPosition: Boolean) =
        setMediaItem(mediaItem, if (resetPosition) 0L else currentPosition)

    override fun setMediaItem(mediaItem: MediaItem, startPositionMs: Long) {
        stopVlc()
        item = mediaItem
        pendingStartMs = startPositionMs.coerceAtLeast(0)
        lastTimeMs = pendingStartMs
        lengthMs = mediaItem.mediaMetadata.durationMs ?: C.TIME_UNSET
        clearError()
        tracks = Tracks.EMPTY
        emit(setOf(Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_TRACKS_CHANGED, Player.EVENT_MEDIA_METADATA_CHANGED)) {
            it.onMediaItemTransition(mediaItem, Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
            it.onTracksChanged(tracks)
            it.onMediaMetadataChanged(mediaItem.mediaMetadata)
        }
        setState(Player.STATE_IDLE)
    }

    override fun replaceMediaItem(index: Int, mediaItem: MediaItem) {
        // Тот же поток с другими метаданными — перезапускать VLC незачем.
        val current = item
        if (current?.localConfiguration?.uri == mediaItem.localConfiguration?.uri) {
            item = mediaItem
            emit(setOf(Player.EVENT_MEDIA_METADATA_CHANGED)) { it.onMediaMetadataChanged(mediaItem.mediaMetadata) }
        } else {
            setMediaItem(mediaItem, currentPosition)
            prepare()
        }
    }

    override fun clearMediaItems() {
        stopVlc()
        item = null
        setState(Player.STATE_IDLE)
        emit(setOf(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
            it.onMediaItemTransition(null, Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
        }
    }

    override val mediaItemCount: Int get() = if (item == null) 0 else 1
    override val currentMediaItemIndex: Int get() = if (item == null) C.INDEX_UNSET else 0
    override val currentMediaItem: MediaItem? get() = item
    override fun getMediaItemAt(index: Int): MediaItem = item ?: throw IndexOutOfBoundsException("$index")
    override val mediaMetadata: MediaMetadata get() = item?.mediaMetadata ?: MediaMetadata.EMPTY

    // endregion

    // region Transport

    override fun prepare() {
        val current = item ?: return
        if (prepared && error == null) return
        clearError()
        startVlc(current, pendingStartMs)
    }

    private fun startVlc(mediaItem: MediaItem, startMs: Long) {
        val config = mediaItem.localConfiguration ?: return
        val url = config.uri.toString()
        val session = VlcStreamProxy.newSession(
            headers = VlcStreamHeaders.current,
            maxHeight = params.maxVideoHeight.takeIf { it in 1 until Int.MAX_VALUE },
            pinnedHeight = params.minVideoHeight > 0 && params.minVideoHeight == params.maxVideoHeight,
        )
        sessionId = session
        val mrl = VlcStreamProxy.mrlFor(url, session)
        if (DEBUG) println("[VlcPlayer] play $mrl  (source $url)")
        val options = buildList {
            if (startMs > 0) add(":start-time=${startMs / 1000.0}")
            if (playbackParams.speed != 1f) add(":rate=${playbackParams.speed}")
        }.toTypedArray()
        firstFrameReported = false
        resumeAtMs = startMs
        prepared = true
        setLoading(true)
        setState(Player.STATE_BUFFERING)
        // play() асинхронный (start/startPaused ждут начала воспроизведения и блокировали бы UI-поток).
        // Если UI просил паузу, она ставится по событию playing.
        vlc.media().play(mrl, *options)
        config.subtitleConfigurations.firstOrNull()?.let { subtitle ->
            val subtitleMrl = VlcStreamProxy.mrlFor(subtitle.uri.toString(), session)
            vlc.media().addSlave(MediaSlaveType.SUBTITLE, subtitleMrl, subtitle.selectionFlags and C.SELECTION_FLAG_DEFAULT != 0)
        }
        vlc.audio().setVolume((vol * 100).toInt())
    }

    private fun stopVlc() {
        tracksTimer.stop()
        if (prepared) vlc.controls().stop()
        prepared = false
        setPlaying(false)
        setLoading(false)
        frames.clear()
    }

    private fun clearError() {
        if (error == null) return
        error = null
        emit(setOf(Player.EVENT_PLAYER_ERROR)) { it.onPlayerErrorChanged(null) }
    }

    override fun play() {
        playWhenReady = true
    }

    override fun pause() {
        playWhenReady = false
    }

    override var playWhenReady: Boolean
        get() = wantsPlay
        set(value) {
            if (wantsPlay == value) return
            if (DEBUG) Throwable("[VlcPlayer] playWhenReady=$value state=$state playing=$playing").printStackTrace()
            wantsPlay = value
            if (prepared && state != Player.STATE_ENDED) {
                if (value) {
                    // Без проверки isPlaying: libvlc считает «играет» и буферизацию, а пауза,
                    // поставленная в это время, иначе так и осталась бы (play снимает её всегда).
                    vlc.controls().play()
                } else {
                    vlc.controls().setPause(true)
                }
            }
            emit(setOf(Player.EVENT_PLAY_WHEN_READY_CHANGED)) {
                it.onPlayWhenReadyChanged(value, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            }
        }

    override fun stop() {
        stopVlc()
        setState(Player.STATE_IDLE)
    }

    /** Плеер один на всё приложение (как сервис на Android): release лишь останавливает его. */
    override fun release() = stop()

    override val playbackState: Int get() = state
    override val isPlaying: Boolean get() = playing
    override val isLoading: Boolean get() = loading
    override val playerError: PlaybackException? get() = error

    // endregion

    // region Seeking & position

    override fun seekTo(positionMs: Long) {
        val target = positionMs.coerceAtLeast(0)
        val old = positionInfo()
        val current = item
        when {
            current == null -> return
            !prepared || state == Player.STATE_ENDED || state == Player.STATE_IDLE -> {
                pendingStartMs = target
                lastTimeMs = target
                if (state == Player.STATE_ENDED) {
                    stopVlc()
                    startVlc(current, target)
                }
            }
            else -> {
                vlc.controls().setTime(target)
                lastTimeMs = target
            }
        }
        val new = positionInfo()
        emit(setOf(Player.EVENT_POSITION_DISCONTINUITY)) {
            it.onPositionDiscontinuity(old, new, Player.DISCONTINUITY_REASON_SEEK)
        }
    }

    override fun seekTo(mediaItemIndex: Int, positionMs: Long) = seekTo(positionMs)
    override fun seekToDefaultPosition() = seekTo(0)
    override fun seekBack() = seekTo((currentPosition - 10_000).coerceAtLeast(0))
    override fun seekForward() = seekTo(currentPosition + 10_000)

    private fun positionInfo() = Player.PositionInfo(
        mediaItemIndex = currentMediaItemIndex.coerceAtLeast(0),
        mediaItem = item,
        positionMs = currentPosition,
        contentPositionMs = currentPosition,
    )

    override val currentPosition: Long
        get() = when {
            !prepared || resumeAtMs > 0 -> lastTimeMs
            state == Player.STATE_ENDED -> lastTimeMs
            else -> vlc.status().time().takeIf { it >= 0 }?.also { lastTimeMs = it } ?: lastTimeMs
        }
    override val contentPosition: Long get() = currentPosition
    override val duration: Long get() = lengthMs
    override val contentDuration: Long get() = lengthMs

    /** VLC не сообщает, сколько скачано вперёд; оцениваем по сетевому кэшу. */
    override val bufferedPosition: Long
        get() {
            val position = currentPosition
            val ahead = if (state == Player.STATE_READY) 5_000L else 0L
            return if (lengthMs > 0) (position + ahead).coerceAtMost(lengthMs) else position + ahead
        }
    override val bufferedPercentage: Int
        get() = if (lengthMs > 0) ((bufferedPosition * 100) / lengthMs).toInt() else 0
    override val totalBufferedDuration: Long get() = bufferedPosition - currentPosition
    override val isCurrentMediaItemLive: Boolean get() = false
    override val isCurrentMediaItemSeekable: Boolean get() = !prepared || vlc.status().isSeekable

    // endregion

    // region Speed / volume

    override fun setPlaybackSpeed(speed: Float) {
        playbackParameters = playbackParams.withSpeed(speed)
    }

    override var playbackParameters: PlaybackParameters
        get() = playbackParams
        set(value) {
            if (value == playbackParams) return
            playbackParams = value
            if (prepared) vlc.controls().setRate(value.speed)
            emit(setOf(Player.EVENT_PLAYBACK_PARAMETERS_CHANGED)) { it.onPlaybackParametersChanged(value) }
        }

    /** 0..1 — обычная громкость; до 2 — усиление (VLC позволяет до 200 %). */
    override var volume: Float
        get() = vol
        set(value) {
            val clamped = value.coerceIn(0f, 2f)
            if (clamped == vol) return
            vol = clamped
            vlc.audio().setVolume((clamped * 100).toInt())
            emit(setOf(Player.EVENT_VOLUME_CHANGED)) { it.onVolumeChanged(clamped) }
        }

    override var repeatMode: Int = Player.REPEAT_MODE_OFF

    // endregion

    // region Tracks

    override val currentTracks: Tracks get() = tracks

    override var trackSelectionParameters: TrackSelectionParameters
        get() = params
        set(value) {
            params = value
            applyTrackSelection(value)
            emit(setOf(Player.EVENT_TRACK_SELECTION_PARAMETERS_CHANGED)) { it.onTrackSelectionParametersChanged(value) }
        }

    private fun applyTrackSelection(value: TrackSelectionParameters) {
        sessionId?.let {
            VlcStreamProxy.updateHeightCap(
                it,
                value.maxVideoHeight.takeIf { h -> h in 1 until Int.MAX_VALUE },
                value.minVideoHeight > 0 && value.minVideoHeight == value.maxVideoHeight,
            )
        }
        if (!prepared) return
        value.overrides.values.forEach { override ->
            val vlcId = override.mediaTrackGroup.id.substringAfter(':').toIntOrNull() ?: return@forEach
            when (override.type) {
                C.TRACK_TYPE_AUDIO -> vlc.audio().setTrack(vlcId)
                C.TRACK_TYPE_TEXT -> if (C.TRACK_TYPE_TEXT !in value.disabledTrackTypes) vlc.subpictures().setTrack(vlcId)
            }
        }
        if (C.TRACK_TYPE_TEXT in value.disabledTrackTypes) vlc.subpictures().setTrack(-1)
        tracksTimer.restart()
    }

    private fun refreshTracks() {
        if (!prepared) return
        val info = vlc.media().info()
        val audioInfo = info.audioTracks().associateBy { it.id() }
        val textInfo = info.textTracks().associateBy { it.id() }
        val selectedAudio = vlc.audio().track()
        val selectedText = vlc.subpictures().track()
        // Видео: одна группа — текущий кадр (варианты качества HLS переключает сам VLC).
        val frame = size
        val currentVideo = info.videoTracks().filter { it.width() > 0 }.maxByOrNull { if (it.width() == frame.width) Int.MAX_VALUE else it.width() }
        val groups = buildList {
            if (currentVideo != null || frame.width > 0) {
                val format = Format.Builder().setId("video")
                    .setSampleMimeType(codecMime(currentVideo?.codecName(), MimeTypes.BASE_TYPE_VIDEO))
                    .setWidth(if (frame.width > 0) frame.width else currentVideo?.width() ?: Format.NO_VALUE)
                    .setHeight(if (frame.height > 0) frame.height else currentVideo?.height() ?: Format.NO_VALUE)
                    .setFrameRate(
                        currentVideo?.takeIf { it.frameRateBase() > 0 }?.let { it.frameRate().toFloat() / it.frameRateBase() }
                            ?: Format.NO_VALUE.toFloat(),
                    )
                    .build()
                add(group("v:${vlc.video().track()}", format, true))
            }
            // Аудио и субтитры — только те дорожки, которые VLC реально предлагает выбрать («Отключить» = id -1 пропускаем).
            vlc.audio().trackDescriptions().filter { it.id() >= 0 }.forEach { d ->
                val t = audioInfo[d.id()]
                val format = Format.Builder().setId(d.id())
                    .setSampleMimeType(codecMime(t?.codecName(), MimeTypes.BASE_TYPE_AUDIO))
                    .setChannelCount(t?.channels()?.takeIf { it > 0 } ?: Format.NO_VALUE)
                    .setSampleRate(t?.rate()?.takeIf { it > 0 } ?: Format.NO_VALUE)
                    .setLanguage(t?.language()?.takeIf { it.isNotBlank() })
                    .setLabel(t?.description()?.takeIf { it.isNotBlank() } ?: cleanDescription(d.description()))
                    .build()
                add(group("a:${d.id()}", format, d.id() == selectedAudio))
            }
            vlc.subpictures().trackDescriptions().filter { it.id() >= 0 }.forEach { d ->
                val t = textInfo[d.id()]
                val format = Format.Builder().setId(d.id()).setSampleMimeType(MimeTypes.TEXT_VTT)
                    .setLanguage(t?.language()?.takeIf { it.isNotBlank() })
                    .setLabel(t?.description()?.takeIf { it.isNotBlank() } ?: cleanDescription(d.description()))
                    .build()
                add(group("t:${d.id()}", format, d.id() == selectedText))
            }
        }
        val newTracks = Tracks(groups)
        if (!sameTracks(newTracks, tracks)) {
            tracks = newTracks
            emit(setOf(Player.EVENT_TRACKS_CHANGED)) { it.onTracksChanged(newTracks) }
        }
    }

    /** VLC называет дорожки «Track 1 - [Русский]»: оставляем содержательную часть. */
    private fun cleanDescription(raw: String?): String? {
        val text = raw?.trim().orEmpty()
        val bracket = Regex("""\[(.+)]""").find(text)?.groupValues?.get(1)
        return (bracket ?: text.removePrefix("Track").trim().trimStart('0', '1', '2', '3', '4', '5', '6', '7', '8', '9', ' ', '-'))
            .takeIf { it.isNotBlank() }
    }
    private fun group(id: String, format: Format, selected: Boolean) = Tracks.Group(
        TrackGroup(id, format),
        false,
        intArrayOf(C.FORMAT_HANDLED),
        booleanArrayOf(selected),
    )

    private fun sameTracks(a: Tracks, b: Tracks): Boolean =
        a.groups.size == b.groups.size && a.groups.zip(b.groups).all { (x, y) ->
            x.mediaTrackGroup.id == y.mediaTrackGroup.id && x.isSelected == y.isSelected
        }

    private fun codecMime(codec: String?, base: String): String {
        val c = codec?.trim()?.lowercase().orEmpty()
        return when {
            c.startsWith("h264") || c == "avc1" -> MimeTypes.VIDEO_H264
            c.startsWith("hevc") || c.startsWith("h265") || c == "hvc1" -> MimeTypes.VIDEO_H265
            c.startsWith("av01") -> MimeTypes.VIDEO_AV1
            c.startsWith("vp9") || c == "vp90" -> MimeTypes.VIDEO_VP9
            c.startsWith("mp4a") -> MimeTypes.AUDIO_AAC
            c.startsWith("a52") || c.startsWith("ac-3") || c == "ac3" -> MimeTypes.AUDIO_AC3
            c.startsWith("eac3") || c.startsWith("ec-3") -> MimeTypes.AUDIO_E_AC3
            c.startsWith("dts") -> MimeTypes.AUDIO_DTS
            c.startsWith("opus") -> MimeTypes.AUDIO_OPUS
            c.startsWith("mpga") || c.startsWith("mp3") -> MimeTypes.AUDIO_MPEG
            c.startsWith("flac") -> MimeTypes.AUDIO_FLAC
            else -> "$base/${c.ifEmpty { "unknown" }}"
        }
    }

    override val currentCues: CueGroup get() = CueGroup.EMPTY_TIME_ZERO
    override val videoSize: VideoSize get() = size

    // endregion

    override val availableCommands: Player.Commands get() = Player.Commands.ALL
    override fun isCommandAvailable(command: Int): Boolean = true

    private inline fun ui(crossinline block: () -> Unit) {
        SwingUtilities.invokeLater { block() }
    }

    companion object {
        /** -Dyummytv.playerDebug=true: подробный лог VLC и прокси. */
        val DEBUG: Boolean = System.getProperty("yummytv.playerDebug") == "true" || System.getenv("YUMMYTV_PLAYER_DEBUG") == "1"

        /** Один плеер на приложение; создаётся при первом открытии плеера (загружает libvlc). */
        val instance: VlcPlayer by lazy { VlcPlayer() }

        /** VLC найден: встроенный в установку или установленный в системе (Program Files, реестр). */
        val isAvailable: Boolean by lazy {
            runCatching { VlcDiscovery.create().discover() }.getOrDefault(false)
        }
    }
}

/** Заголовки текущего потока: их выставляет PlayerPlaybackConfig перед setMediaItem (как на Android). */
object VlcStreamHeaders {
    @Volatile
    var current: Map<String, String> = emptyMap()
}
