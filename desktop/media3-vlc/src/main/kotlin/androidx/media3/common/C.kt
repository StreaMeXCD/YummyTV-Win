package androidx.media3.common

object C {
    const val TIME_UNSET = Long.MIN_VALUE + 1
    const val TIME_END_OF_SOURCE = Long.MIN_VALUE
    const val INDEX_UNSET = -1
    const val LENGTH_UNSET = -1
    const val POSITION_UNSET = -1
    const val RATE_UNSET = -Float.MAX_VALUE
    const val RATE_UNSET_INT = Int.MIN_VALUE + 1

    const val TRACK_TYPE_NONE = -2
    const val TRACK_TYPE_UNKNOWN = -1
    const val TRACK_TYPE_DEFAULT = 0
    const val TRACK_TYPE_AUDIO = 1
    const val TRACK_TYPE_VIDEO = 2
    const val TRACK_TYPE_TEXT = 3
    const val TRACK_TYPE_IMAGE = 4
    const val TRACK_TYPE_METADATA = 5

    const val SELECTION_FLAG_DEFAULT = 1
    const val SELECTION_FLAG_FORCED = 2
    const val SELECTION_FLAG_AUTOSELECT = 4

    const val ROLE_FLAG_MAIN = 1

    const val FORMAT_HANDLED = 4
    const val FORMAT_EXCEEDS_CAPABILITIES = 3
    const val FORMAT_UNSUPPORTED_DRM = 2
    const val FORMAT_UNSUPPORTED_SUBTYPE = 1
    const val FORMAT_UNSUPPORTED_TYPE = 0

    const val CONTENT_TYPE_DASH = 0
    const val CONTENT_TYPE_SS = 1
    const val CONTENT_TYPE_HLS = 2
    const val CONTENT_TYPE_RTSP = 3
    const val CONTENT_TYPE_OTHER = 4

    const val USAGE_MEDIA = 1
    const val AUDIO_CONTENT_TYPE_MOVIE = 3
    const val WAKE_MODE_NETWORK = 2
    const val VIDEO_SCALING_MODE_SCALE_TO_FIT = 1
    const val ENCODING_PCM_16BIT = 2
    const val AUDIO_SESSION_ID_UNSET = 0
    const val LANGUAGE_UNDETERMINED = "und"
}