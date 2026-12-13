package androidx.media3.common

import android.net.Uri

class MediaMetadata private constructor(
    @JvmField val title: CharSequence?,
    @JvmField val artist: CharSequence?,
    @JvmField val subtitle: CharSequence?,
    @JvmField val description: CharSequence?,
    @JvmField val artworkUri: Uri?,
    @JvmField val durationMs: Long?,
    @JvmField val displayTitle: CharSequence?,
) {
    fun buildUpon(): Builder = Builder().setTitle(title).setArtist(artist).setSubtitle(subtitle)
        .setDescription(description).setArtworkUri(artworkUri).setDurationMs(durationMs).setDisplayTitle(displayTitle)

    class Builder {
        private var title: CharSequence? = null
        private var artist: CharSequence? = null
        private var subtitle: CharSequence? = null
        private var description: CharSequence? = null
        private var artworkUri: Uri? = null
        private var durationMs: Long? = null
        private var displayTitle: CharSequence? = null

        fun setTitle(value: CharSequence?) = apply { title = value }
        fun setArtist(value: CharSequence?) = apply { artist = value }
        fun setSubtitle(value: CharSequence?) = apply { subtitle = value }
        fun setDescription(value: CharSequence?) = apply { description = value }
        fun setArtworkUri(value: Uri?) = apply { artworkUri = value }
        fun setDurationMs(value: Long?) = apply { durationMs = value }
        fun setDisplayTitle(value: CharSequence?) = apply { displayTitle = value }
        fun build() = MediaMetadata(title, artist, subtitle, description, artworkUri, durationMs, displayTitle)
    }

    companion object {
        @JvmField val EMPTY = Builder().build()
    }
}