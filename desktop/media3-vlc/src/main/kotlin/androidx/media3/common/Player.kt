package androidx.media3.common

import androidx.media3.common.text.CueGroup

/**
 * Windows-версия интерфейса Media3 Player — та часть API, которой пользуется интерфейс плеера.
 * Реализация — su.afk.yummy.tv.desktop.player.VlcPlayer (VLC через vlcj).
 */
interface Player {

    interface Listener {
        fun onEvents(player: Player, events: Events) {}
        fun onPlaybackStateChanged(playbackState: Int) {}
        fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {}
        fun onIsPlayingChanged(isPlaying: Boolean) {}
        fun onIsLoadingChanged(isLoading: Boolean) {}
        fun onPlayerError(error: PlaybackException) {}
        fun onPlayerErrorChanged(error: PlaybackException?) {}
        fun onTracksChanged(tracks: Tracks) {}
        fun onCues(cueGroup: CueGroup) {}
        fun onVideoSizeChanged(videoSize: VideoSize) {}
        fun onRenderedFirstFrame() {}
        fun onPositionDiscontinuity(oldPosition: PositionInfo, newPosition: PositionInfo, reason: Int) {}
        fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {}
        fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {}
        fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {}
        fun onVolumeChanged(volume: Float) {}
        fun onTrackSelectionParametersChanged(parameters: TrackSelectionParameters) {}
    }

    class Events(private val events: Set<Int>) {
        fun contains(event: Int): Boolean = event in events
        fun containsAny(vararg events: Int): Boolean = events.any { it in this.events }
        fun size(): Int = events.size
        fun get(index: Int): Int = events.elementAt(index)
    }

    data class PositionInfo(
        @JvmField val windowUid: Any? = null,
        @JvmField val mediaItemIndex: Int = 0,
        @JvmField val mediaItem: MediaItem? = null,
        @JvmField val periodUid: Any? = null,
        @JvmField val periodIndex: Int = 0,
        @JvmField val positionMs: Long = 0,
        @JvmField val contentPositionMs: Long = 0,
        @JvmField val adGroupIndex: Int = C.INDEX_UNSET,
        @JvmField val adIndexInAdGroup: Int = C.INDEX_UNSET,
    )

    class Commands private constructor(private val all: Boolean) {
        fun contains(command: Int): Boolean = all

        companion object {
            @JvmField val EMPTY = Commands(false)
            @JvmField val ALL = Commands(true)
        }
    }

    fun addListener(listener: Listener)
    fun removeListener(listener: Listener)

    fun setMediaItem(mediaItem: MediaItem)
    fun setMediaItem(mediaItem: MediaItem, startPositionMs: Long)
    fun setMediaItem(mediaItem: MediaItem, resetPosition: Boolean)
    fun replaceMediaItem(index: Int, mediaItem: MediaItem)
    fun clearMediaItems()
    val mediaItemCount: Int
    val currentMediaItemIndex: Int
    val currentMediaItem: MediaItem?
    fun getMediaItemAt(index: Int): MediaItem

    fun prepare()
    fun play()
    fun pause()
    fun stop()
    fun release()

    var playWhenReady: Boolean
    val playbackState: Int
    val isPlaying: Boolean
    val isLoading: Boolean
    val playerError: PlaybackException?

    fun seekTo(positionMs: Long)
    fun seekTo(mediaItemIndex: Int, positionMs: Long)
    fun seekToDefaultPosition()
    fun seekBack()
    fun seekForward()

    val currentPosition: Long
    val contentPosition: Long
    val duration: Long
    val contentDuration: Long
    val bufferedPosition: Long
    val bufferedPercentage: Int
    val totalBufferedDuration: Long
    val isCurrentMediaItemLive: Boolean
    val isCurrentMediaItemSeekable: Boolean

    fun setPlaybackSpeed(speed: Float)
    var playbackParameters: PlaybackParameters
    var volume: Float
    var repeatMode: Int

    val currentTracks: Tracks
    var trackSelectionParameters: TrackSelectionParameters
    val currentCues: CueGroup
    val videoSize: VideoSize
    val mediaMetadata: MediaMetadata
    val availableCommands: Commands
    fun isCommandAvailable(command: Int): Boolean

    companion object {
        const val STATE_IDLE = 1
        const val STATE_BUFFERING = 2
        const val STATE_READY = 3
        const val STATE_ENDED = 4

        const val REPEAT_MODE_OFF = 0
        const val REPEAT_MODE_ONE = 1
        const val REPEAT_MODE_ALL = 2

        const val PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST = 1
        const val PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS = 2
        const val PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY = 3
        const val PLAY_WHEN_READY_CHANGE_REASON_REMOTE = 4
        const val PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM = 5
        const val PLAY_WHEN_READY_CHANGE_REASON_SUPPRESSED_TOO_LONG = 6

        const val DISCONTINUITY_REASON_AUTO_TRANSITION = 0
        const val DISCONTINUITY_REASON_SEEK = 1
        const val DISCONTINUITY_REASON_SEEK_ADJUSTMENT = 2
        const val DISCONTINUITY_REASON_SKIP = 3
        const val DISCONTINUITY_REASON_REMOVE = 4
        const val DISCONTINUITY_REASON_INTERNAL = 5
        const val DISCONTINUITY_REASON_SILENCE_SKIP = 6

        const val MEDIA_ITEM_TRANSITION_REASON_REPEAT = 0
        const val MEDIA_ITEM_TRANSITION_REASON_AUTO = 1
        const val MEDIA_ITEM_TRANSITION_REASON_SEEK = 2
        const val MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED = 3

        const val EVENT_TIMELINE_CHANGED = 0
        const val EVENT_MEDIA_ITEM_TRANSITION = 1
        const val EVENT_TRACKS_CHANGED = 2
        const val EVENT_IS_LOADING_CHANGED = 3
        const val EVENT_PLAYBACK_STATE_CHANGED = 4
        const val EVENT_PLAY_WHEN_READY_CHANGED = 5
        const val EVENT_PLAYBACK_SUPPRESSION_REASON_CHANGED = 6
        const val EVENT_IS_PLAYING_CHANGED = 7
        const val EVENT_REPEAT_MODE_CHANGED = 8
        const val EVENT_SHUFFLE_MODE_ENABLED_CHANGED = 9
        const val EVENT_PLAYER_ERROR = 10
        const val EVENT_POSITION_DISCONTINUITY = 11
        const val EVENT_PLAYBACK_PARAMETERS_CHANGED = 12
        const val EVENT_AVAILABLE_COMMANDS_CHANGED = 13
        const val EVENT_MEDIA_METADATA_CHANGED = 14
        const val EVENT_PLAYLIST_METADATA_CHANGED = 15
        const val EVENT_SEEK_BACK_INCREMENT_CHANGED = 16
        const val EVENT_SEEK_FORWARD_INCREMENT_CHANGED = 17
        const val EVENT_MAX_SEEK_TO_PREVIOUS_POSITION_CHANGED = 18
        const val EVENT_TRACK_SELECTION_PARAMETERS_CHANGED = 19
        const val EVENT_AUDIO_ATTRIBUTES_CHANGED = 20
        const val EVENT_AUDIO_SESSION_ID = 21
        const val EVENT_VOLUME_CHANGED = 22
        const val EVENT_SKIP_SILENCE_ENABLED_CHANGED = 23
        const val EVENT_SURFACE_SIZE_CHANGED = 24
        const val EVENT_VIDEO_SIZE_CHANGED = 25
        const val EVENT_RENDERED_FIRST_FRAME = 26
        const val EVENT_CUES = 27
        const val EVENT_METADATA = 28
        const val EVENT_DEVICE_INFO_CHANGED = 29
        const val EVENT_DEVICE_VOLUME_CHANGED = 30

        const val COMMAND_PLAY_PAUSE = 1
        const val COMMAND_PREPARE = 2
        const val COMMAND_STOP = 3
        const val COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM = 5
        const val COMMAND_SET_SPEED_AND_PITCH = 13
        const val COMMAND_GET_CURRENT_MEDIA_ITEM = 16
        const val COMMAND_GET_TRACKS = 30
        const val COMMAND_SET_TRACK_SELECTION_PARAMETERS = 29
        const val COMMAND_GET_TEXT = 28
        const val COMMAND_SET_VOLUME = 24
        const val COMMAND_GET_VOLUME = 22
        const val COMMAND_SET_VIDEO_SURFACE = 27
    }
}
