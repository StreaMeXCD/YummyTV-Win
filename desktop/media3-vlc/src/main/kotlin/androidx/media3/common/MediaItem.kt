package androidx.media3.common

import android.net.Uri

class MediaItem private constructor(
    @JvmField val mediaId: String,
    @JvmField val localConfiguration: LocalConfiguration?,
    @JvmField val mediaMetadata: MediaMetadata,
) {
    class LocalConfiguration internal constructor(
        @JvmField val uri: Uri,
        @JvmField val mimeType: String?,
        @JvmField val customCacheKey: String?,
        @JvmField val subtitleConfigurations: List<SubtitleConfiguration>,
        @JvmField val tag: Any?,
    )

    class SubtitleConfiguration private constructor(
        @JvmField val uri: Uri,
        @JvmField val mimeType: String?,
        @JvmField val language: String?,
        @JvmField val selectionFlags: Int,
        @JvmField val label: String?,
    ) {
        class Builder(private var uri: Uri) {
            private var mimeType: String? = null
            private var language: String? = null
            private var selectionFlags = 0
            private var label: String? = null
            fun setMimeType(value: String?) = apply { mimeType = value }
            fun setLanguage(value: String?) = apply { language = value }
            fun setSelectionFlags(value: Int) = apply { selectionFlags = value }
            fun setLabel(value: String?) = apply { label = value }
            fun build() = SubtitleConfiguration(uri, mimeType, language, selectionFlags, label)
        }
    }

    fun buildUpon(): Builder = Builder().also { b ->
        b.setMediaId(mediaId)
        b.setMediaMetadata(mediaMetadata)
        localConfiguration?.let {
            b.setUri(it.uri)
            b.setMimeType(it.mimeType)
            b.setCustomCacheKey(it.customCacheKey)
            b.setSubtitleConfigurations(it.subtitleConfigurations)
            b.setTag(it.tag)
        }
    }

    override fun equals(other: Any?): Boolean =
        other is MediaItem && other.mediaId == mediaId && other.localConfiguration?.uri == localConfiguration?.uri

    override fun hashCode(): Int = mediaId.hashCode() * 31 + (localConfiguration?.uri?.hashCode() ?: 0)

    class Builder {
        private var mediaId: String = DEFAULT_MEDIA_ID
        private var uri: Uri? = null
        private var mimeType: String? = null
        private var customCacheKey: String? = null
        private var subtitles: List<SubtitleConfiguration> = emptyList()
        private var metadata: MediaMetadata = MediaMetadata.EMPTY
        private var tag: Any? = null

        fun setMediaId(value: String) = apply { mediaId = value }
        fun setUri(value: String?) = apply { uri = value?.let(Uri::parse) }
        fun setUri(value: Uri?) = apply { uri = value }
        fun setMimeType(value: String?) = apply { mimeType = value }
        fun setCustomCacheKey(value: String?) = apply { customCacheKey = value }
        fun setSubtitleConfigurations(value: List<SubtitleConfiguration>) = apply { subtitles = value.toList() }
        fun setMediaMetadata(value: MediaMetadata) = apply { metadata = value }
        fun setTag(value: Any?) = apply { tag = value }

        fun build(): MediaItem = MediaItem(
            mediaId,
            uri?.let { LocalConfiguration(it, mimeType, customCacheKey, subtitles, tag) },
            metadata,
        )
    }

    companion object {
        const val DEFAULT_MEDIA_ID = ""
        @JvmField val EMPTY: MediaItem = Builder().build()

        @JvmStatic
        fun fromUri(uri: String): MediaItem = Builder().setUri(uri).build()

        @JvmStatic
        fun fromUri(uri: Uri): MediaItem = Builder().setUri(uri).build()
    }
}