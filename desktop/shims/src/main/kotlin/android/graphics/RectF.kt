package android.graphics

class RectF(
    @JvmField var left: Float = 0f,
    @JvmField var top: Float = 0f,
    @JvmField var right: Float = 0f,
    @JvmField var bottom: Float = 0f,
) {
    fun width(): Float = right - left
    fun height(): Float = bottom - top
    override fun toString() = "RectF($left, $top, $right, $bottom)"
}