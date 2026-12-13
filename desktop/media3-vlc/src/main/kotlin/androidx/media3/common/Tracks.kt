package androidx.media3.common

/** Описание дорожки (как Media3 Format) — заполняется из сведений VLC о дорожках. */
class Format private constructor(builder: Builder) {
    @JvmField val id: String? = builder.id
    @JvmField val label: String? = builder.label
    @JvmField val language: String? = builder.language
    @JvmField val selectionFlags: Int = builder.selectionFlags
    @JvmField val roleFlags: Int = builder.roleFlags
    @JvmField val averageBitrate: Int = builder.averageBitrate
    @JvmField val peakBitrate: Int = builder.peakBitrate
    @JvmField val bitrate: Int = if (builder.peakBitrate != NO_VALUE) builder.peakBitrate else builder.averageBitrate
    @JvmField val codecs: String? = builder.codecs
    @JvmField val containerMimeType: String? = builder.containerMimeType
    @JvmField val sampleMimeType: String? = builder.sampleMimeType
    @JvmField val width: Int = builder.width
    @JvmField val height: Int = builder.height
    @JvmField val frameRate: Float = builder.frameRate
    @JvmField val channelCount: Int = builder.channelCount
    @JvmField val sampleRate: Int = builder.sampleRate

    fun buildUpon(): Builder = Builder().setId(id).setLabel(label).setLanguage(language)
        .setSelectionFlags(selectionFlags).setRoleFlags(roleFlags).setAverageBitrate(averageBitrate)
        .setPeakBitrate(peakBitrate).setCodecs(codecs).setContainerMimeType(containerMimeType)
        .setSampleMimeType(sampleMimeType).setWidth(width).setHeight(height).setFrameRate(frameRate)
        .setChannelCount(channelCount).setSampleRate(sampleRate)

    override fun toString(): String =
        "Format($id, $label, $language, $sampleMimeType, ${width}x$height, ch=$channelCount)"

    class Builder {
        internal var id: String? = null
        internal var label: String? = null
        internal var language: String? = null
        internal var selectionFlags = 0
        internal var roleFlags = 0
        internal var averageBitrate = NO_VALUE
        internal var peakBitrate = NO_VALUE
        internal var codecs: String? = null
        internal var containerMimeType: String? = null
        internal var sampleMimeType: String? = null
        internal var width = NO_VALUE
        internal var height = NO_VALUE
        internal var frameRate = NO_VALUE.toFloat()
        internal var channelCount = NO_VALUE
        internal var sampleRate = NO_VALUE

        fun setId(value: String?) = apply { id = value }
        fun setId(value: Int) = apply { id = value.toString() }
        fun setLabel(value: String?) = apply { label = value }
        fun setLanguage(value: String?) = apply { language = value }
        fun setSelectionFlags(value: Int) = apply { selectionFlags = value }
        fun setRoleFlags(value: Int) = apply { roleFlags = value }
        fun setAverageBitrate(value: Int) = apply { averageBitrate = value }
        fun setPeakBitrate(value: Int) = apply { peakBitrate = value }
        fun setCodecs(value: String?) = apply { codecs = value }
        fun setContainerMimeType(value: String?) = apply { containerMimeType = value }
        fun setSampleMimeType(value: String?) = apply { sampleMimeType = value }
        fun setWidth(value: Int) = apply { width = value }
        fun setHeight(value: Int) = apply { height = value }
        fun setFrameRate(value: Float) = apply { frameRate = value }
        fun setChannelCount(value: Int) = apply { channelCount = value }
        fun setSampleRate(value: Int) = apply { sampleRate = value }
        fun build() = Format(this)
    }

    companion object {
        const val NO_VALUE = -1
    }
}

class TrackGroup(@JvmField val id: String, vararg formats: Format) {
    private val formats: Array<out Format> = formats
    @JvmField val length: Int = formats.size
    @JvmField val type: Int = formats.firstOrNull()?.let {
        MimeTypes.getTrackType(it.sampleMimeType).takeIf { t -> t != C.TRACK_TYPE_UNKNOWN }
            ?: MimeTypes.getTrackType(it.containerMimeType)
    } ?: C.TRACK_TYPE_UNKNOWN

    fun getFormat(index: Int): Format = formats[index]
    fun indexOf(format: Format): Int = formats.indexOf(format)

    override fun equals(other: Any?): Boolean = other is TrackGroup && other.id == id && other.type == type
    override fun hashCode(): Int = id.hashCode() * 31 + type
}

class Tracks(groups: List<Group>) {
    val groups: List<Group> = groups.toList()

    fun isEmpty(): Boolean = groups.isEmpty()
    fun containsType(trackType: Int): Boolean = groups.any { it.type == trackType }
    fun isTypeSupported(trackType: Int): Boolean = groups.any { it.type == trackType && it.isSupported }
    fun isTypeSupported(trackType: Int, allowExceedsCapabilities: Boolean): Boolean = isTypeSupported(trackType)
    fun isTypeSelected(trackType: Int): Boolean = groups.any { it.type == trackType && it.isSelected }

    class Group(
        @JvmField val mediaTrackGroup: TrackGroup,
        adaptiveSupported: Boolean,
        private val trackSupport: IntArray,
        private val trackSelected: BooleanArray,
    ) {
        @JvmField val length: Int = mediaTrackGroup.length
        val type: Int get() = mediaTrackGroup.type
        val isAdaptiveSupported: Boolean = adaptiveSupported
        val isSelected: Boolean get() = trackSelected.any { it }
        val isSupported: Boolean get() = trackSupport.any { it == C.FORMAT_HANDLED }

        fun isTrackSupported(trackIndex: Int): Boolean = trackSupport[trackIndex] == C.FORMAT_HANDLED
        fun isTrackSupported(trackIndex: Int, allowExceedsCapabilities: Boolean): Boolean = isTrackSupported(trackIndex)
        fun isTrackSelected(trackIndex: Int): Boolean = trackSelected[trackIndex]
        fun getTrackSupport(trackIndex: Int): Int = trackSupport[trackIndex]
        fun getTrackFormat(trackIndex: Int): Format = mediaTrackGroup.getFormat(trackIndex)
    }

    companion object {
        @JvmField val EMPTY = Tracks(emptyList())
    }
}

class TrackSelectionOverride(
    @JvmField val mediaTrackGroup: TrackGroup,
    @JvmField val trackIndices: List<Int>,
) {
    constructor(mediaTrackGroup: TrackGroup, trackIndex: Int) : this(mediaTrackGroup, listOf(trackIndex))

    val type: Int get() = mediaTrackGroup.type
}

/** Параметры выбора дорожек. VLC учитывает: ограничение высоты, выбор/отключение аудио и субтитров. */
open class TrackSelectionParameters protected constructor(builder: Builder) {
    @JvmField val maxVideoWidth: Int = builder.maxVideoWidth
    @JvmField val maxVideoHeight: Int = builder.maxVideoHeight
    @JvmField val minVideoWidth: Int = builder.minVideoWidth
    @JvmField val minVideoHeight: Int = builder.minVideoHeight
    @JvmField val maxVideoBitrate: Int = builder.maxVideoBitrate
    @JvmField val forceHighestSupportedBitrate: Boolean = builder.forceHighestSupportedBitrate
    @JvmField val forceLowestBitrate: Boolean = builder.forceLowestBitrate
    @JvmField val preferredAudioLanguages: List<String> = builder.preferredAudioLanguages
    @JvmField val preferredTextLanguages: List<String> = builder.preferredTextLanguages
    @JvmField val selectUndeterminedTextLanguage: Boolean = builder.selectUndeterminedTextLanguage
    @JvmField val overrides: Map<TrackGroup, TrackSelectionOverride> = builder.overrides.toMap()
    @JvmField val disabledTrackTypes: Set<Int> = builder.disabledTrackTypes.toSet()

    open fun buildUpon(): Builder = Builder(this)

    open class Builder {
        internal var maxVideoWidth = Int.MAX_VALUE
        internal var maxVideoHeight = Int.MAX_VALUE
        internal var minVideoWidth = 0
        internal var minVideoHeight = 0
        internal var maxVideoBitrate = Int.MAX_VALUE
        internal var forceHighestSupportedBitrate = false
        internal var forceLowestBitrate = false
        internal var preferredAudioLanguages: List<String> = emptyList()
        internal var preferredTextLanguages: List<String> = emptyList()
        internal var selectUndeterminedTextLanguage = false
        internal val overrides = LinkedHashMap<TrackGroup, TrackSelectionOverride>()
        internal val disabledTrackTypes = LinkedHashSet<Int>()

        constructor()

        constructor(params: TrackSelectionParameters) {
            maxVideoWidth = params.maxVideoWidth
            maxVideoHeight = params.maxVideoHeight
            minVideoWidth = params.minVideoWidth
            minVideoHeight = params.minVideoHeight
            maxVideoBitrate = params.maxVideoBitrate
            forceHighestSupportedBitrate = params.forceHighestSupportedBitrate
            forceLowestBitrate = params.forceLowestBitrate
            preferredAudioLanguages = params.preferredAudioLanguages
            preferredTextLanguages = params.preferredTextLanguages
            selectUndeterminedTextLanguage = params.selectUndeterminedTextLanguage
            overrides.putAll(params.overrides)
            disabledTrackTypes.addAll(params.disabledTrackTypes)
        }

        fun setMaxVideoSize(maxWidth: Int, maxHeight: Int) = apply { maxVideoWidth = maxWidth; maxVideoHeight = maxHeight }
        fun setMinVideoSize(minWidth: Int, minHeight: Int) = apply { minVideoWidth = minWidth; minVideoHeight = minHeight }
        fun setMaxVideoSizeSd() = setMaxVideoSize(1279, 719)
        fun clearVideoSizeConstraints() = setMaxVideoSize(Int.MAX_VALUE, Int.MAX_VALUE)
        fun setMaxVideoBitrate(value: Int) = apply { maxVideoBitrate = value }
        fun setForceHighestSupportedBitrate(value: Boolean) = apply { forceHighestSupportedBitrate = value }
        fun setForceLowestBitrate(value: Boolean) = apply { forceLowestBitrate = value }
        fun setPreferredAudioLanguage(value: String?) = apply { preferredAudioLanguages = listOfNotNull(value) }
        fun setPreferredAudioLanguages(vararg value: String) = apply { preferredAudioLanguages = value.toList() }
        fun setPreferredTextLanguage(value: String?) = apply { preferredTextLanguages = listOfNotNull(value) }
        fun setPreferredTextLanguages(vararg value: String) = apply { preferredTextLanguages = value.toList() }
        fun setSelectUndeterminedTextLanguage(value: Boolean) = apply { selectUndeterminedTextLanguage = value }
        fun setIgnoredTextSelectionFlags(value: Int) = this
        fun addOverride(value: TrackSelectionOverride) = apply { overrides[value.mediaTrackGroup] = value }
        fun setOverrideForType(value: TrackSelectionOverride) = apply {
            clearOverridesOfType(value.type)
            overrides[value.mediaTrackGroup] = value
        }
        fun clearOverride(group: TrackGroup) = apply { overrides.remove(group) }
        fun clearOverridesOfType(trackType: Int) = apply { overrides.keys.removeAll { it.type == trackType } }
        fun clearOverrides() = apply { overrides.clear() }
        fun setTrackTypeDisabled(trackType: Int, disabled: Boolean) = apply {
            if (disabled) disabledTrackTypes += trackType else disabledTrackTypes -= trackType
        }
        open fun build(): TrackSelectionParameters = TrackSelectionParameters(this)
    }

    companion object {
        @JvmField val DEFAULT: TrackSelectionParameters = Builder().build()
    }
}
