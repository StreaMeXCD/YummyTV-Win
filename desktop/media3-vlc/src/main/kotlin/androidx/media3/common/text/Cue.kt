package androidx.media3.common.text

/** Субтитр (строка текста) — на Windows только текст, без растровых субтитров. */
class Cue private constructor(@JvmField val text: CharSequence?) {
    fun buildUpon() = Builder().setText(text)

    class Builder {
        private var text: CharSequence? = null
        fun setText(value: CharSequence?) = apply { text = value }
        fun build() = Cue(text)
    }

    companion object {
        @JvmField val EMPTY = Builder().setText("").build()
    }
}

class CueGroup(@JvmField val cues: List<Cue>, @JvmField val presentationTimeUs: Long) {
    companion object {
        @JvmField val EMPTY_TIME_ZERO = CueGroup(emptyList(), 0)
    }
}