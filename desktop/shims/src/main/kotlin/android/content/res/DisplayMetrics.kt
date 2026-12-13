package android.content.res

/** Windows-версия DisplayMetrics для основного монитора. */
class DisplayMetrics {
    @JvmField var widthPixels: Int = screen().width
    @JvmField var heightPixels: Int = screen().height
    @JvmField var density: Float = scale()
    @JvmField var densityDpi: Int = (160 * scale()).toInt()
    @JvmField var scaledDensity: Float = scale()
    @JvmField var xdpi: Float = densityDpi.toFloat()
    @JvmField var ydpi: Float = densityDpi.toFloat()

    private companion object {
        fun screen() = runCatching { java.awt.Toolkit.getDefaultToolkit().screenSize }
            .getOrDefault(java.awt.Dimension(1920, 1080))

        fun scale(): Float = runCatching {
            java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice
                .defaultConfiguration.defaultTransform.scaleX.toFloat()
        }.getOrDefault(1f)
    }
}
