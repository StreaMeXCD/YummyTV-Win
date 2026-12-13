package androidx.media3.common

data class PlaybackParameters @JvmOverloads constructor(
    @JvmField val speed: Float,
    @JvmField val pitch: Float = 1f,
) {
    fun withSpeed(speed: Float) = PlaybackParameters(speed, pitch)

    companion object {
        @JvmField val DEFAULT = PlaybackParameters(1f, 1f)
    }
}

data class VideoSize @JvmOverloads constructor(
    @JvmField val width: Int,
    @JvmField val height: Int,
    @JvmField val pixelWidthHeightRatio: Float = 1f,
) {
    companion object {
        @JvmField val UNKNOWN = VideoSize(0, 0)
    }
}

class DeviceInfo private constructor(@JvmField val playbackType: Int) {
    companion object {
        const val PLAYBACK_TYPE_LOCAL = 0
        const val PLAYBACK_TYPE_REMOTE = 1
        @JvmField val UNKNOWN = DeviceInfo(PLAYBACK_TYPE_LOCAL)
    }
}