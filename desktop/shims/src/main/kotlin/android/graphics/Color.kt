package android.graphics

/** Windows-версия android.graphics.Color: целочисленные ARGB-цвета и HSV. */
object Color {
    const val BLACK = -0x1000000
    const val WHITE = -0x1
    const val TRANSPARENT = 0
    const val RED = -0x10000
    const val GREEN = -0xff0100
    const val BLUE = -0xffff01
    const val GRAY = -0x777778
    const val DKGRAY = -0xbbbbbc
    const val LTGRAY = -0x333334
    const val YELLOW = -0x100

    @JvmStatic fun alpha(color: Int): Int = color ushr 24
    @JvmStatic fun red(color: Int): Int = color shr 16 and 0xFF
    @JvmStatic fun green(color: Int): Int = color shr 8 and 0xFF
    @JvmStatic fun blue(color: Int): Int = color and 0xFF
    @JvmStatic fun rgb(red: Int, green: Int, blue: Int): Int = argb(0xFF, red, green, blue)
    @JvmStatic fun argb(alpha: Int, red: Int, green: Int, blue: Int): Int =
        (alpha shl 24) or (red shl 16) or (green shl 8) or blue

    @JvmStatic
    fun parseColor(colorString: String): Int {
        val hex = colorString.removePrefix("#")
        val value = hex.toLong(16)
        return when (hex.length) {
            6 -> (value or 0xFF000000).toInt()
            8 -> value.toInt()
            else -> throw IllegalArgumentException("Unknown color: $colorString")
        }
    }

    @JvmStatic
    fun colorToHSV(color: Int, hsv: FloatArray) {
        val hsb = java.awt.Color.RGBtoHSB(red(color), green(color), blue(color), null)
        hsv[0] = hsb[0] * 360f
        hsv[1] = hsb[1]
        hsv[2] = hsb[2]
    }

    @JvmStatic
    fun HSVToColor(hsv: FloatArray): Int = HSVToColor(0xFF, hsv)

    @JvmStatic
    fun HSVToColor(alpha: Int, hsv: FloatArray): Int {
        val rgb = java.awt.Color.HSBtoRGB(hsv[0] / 360f, hsv[1], hsv[2])
        return (alpha shl 24) or (rgb and 0x00FFFFFF)
    }
}
