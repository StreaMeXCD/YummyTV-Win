package androidx.media3.common

object MimeTypes {
    const val BASE_TYPE_VIDEO = "video"
    const val BASE_TYPE_AUDIO = "audio"
    const val BASE_TYPE_TEXT = "text"
    const val BASE_TYPE_APPLICATION = "application"

    const val VIDEO_MP4 = "video/mp4"
    const val VIDEO_MATROSKA = "video/x-matroska"
    const val VIDEO_WEBM = "video/webm"
    const val VIDEO_H264 = "video/avc"
    const val VIDEO_H265 = "video/hevc"
    const val VIDEO_AV1 = "video/av01"
    const val VIDEO_VP9 = "video/x-vnd.on2.vp9"
    const val VIDEO_MP2T = "video/mp2t"

    const val AUDIO_AAC = "audio/mp4a-latm"
    const val AUDIO_AC3 = "audio/ac3"
    const val AUDIO_E_AC3 = "audio/eac3"
    const val AUDIO_E_AC3_JOC = "audio/eac3-joc"
    const val AUDIO_AC4 = "audio/ac4"
    const val AUDIO_DTS = "audio/vnd.dts"
    const val AUDIO_DTS_HD = "audio/vnd.dts.hd"
    const val AUDIO_DTS_EXPRESS = "audio/vnd.dts.hd;profile=lbr"
    const val AUDIO_TRUEHD = "audio/true-hd"
    const val AUDIO_MPEG = "audio/mpeg"
    const val AUDIO_OPUS = "audio/opus"
    const val AUDIO_VORBIS = "audio/vorbis"
    const val AUDIO_FLAC = "audio/flac"
    const val AUDIO_RAW = "audio/raw"

    const val APPLICATION_M3U8 = "application/x-mpegURL"
    const val APPLICATION_MPD = "application/dash+xml"
    const val APPLICATION_SS = "application/vnd.ms-sstr+xml"
    const val APPLICATION_SUBRIP = "application/x-subrip"
    const val APPLICATION_TTML = "application/ttml+xml"
    const val APPLICATION_MEDIA3_CUES = "application/x-media3-cues"
    const val TEXT_VTT = "text/vtt"
    const val TEXT_SSA = "text/x-ssa"
    const val TEXT_UNKNOWN = "text/x-unknown"

    @JvmStatic fun isVideo(mimeType: String?): Boolean = mimeType?.startsWith("video/") == true
    @JvmStatic fun isAudio(mimeType: String?): Boolean = mimeType?.startsWith("audio/") == true
    @JvmStatic fun isText(mimeType: String?): Boolean =
        mimeType != null && (mimeType.startsWith("text/") || mimeType == APPLICATION_SUBRIP || mimeType == APPLICATION_TTML)

    @JvmStatic fun getTrackType(mimeType: String?): Int = when {
        isVideo(mimeType) -> C.TRACK_TYPE_VIDEO
        isAudio(mimeType) -> C.TRACK_TYPE_AUDIO
        isText(mimeType) -> C.TRACK_TYPE_TEXT
        else -> C.TRACK_TYPE_UNKNOWN
    }
}