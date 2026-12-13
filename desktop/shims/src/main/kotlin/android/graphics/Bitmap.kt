package android.graphics

import java.awt.image.BufferedImage

/** Минимальный Bitmap для Windows-сборки: обёртка над BufferedImage. */
class Bitmap(val image: BufferedImage) {
    val width: Int get() = image.width
    val height: Int get() = image.height
    fun recycle() = Unit
}