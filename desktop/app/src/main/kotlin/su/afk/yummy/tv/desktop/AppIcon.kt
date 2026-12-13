package su.afk.yummy.tv.desktop

import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image

/** Иконка окна — иконка приложения из Android-ресурсов основного репозитория. */
object AppIcon {
    private val painter: Painter? by lazy {
        AppIcon::class.java.getResourceAsStream("/yummytv-icon.png")?.use { stream ->
            BitmapPainter(Image.makeFromEncoded(stream.readBytes()).toComposeImageBitmap())
        }
    }

    fun painter(): Painter? = painter
}