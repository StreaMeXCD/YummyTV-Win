package su.afk.yummy.tv.desktop.player

import androidx.compose.runtime.mutableLongStateOf
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import uk.co.caprica.vlcj.player.base.MediaPlayer
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.BufferFormat
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.BufferFormatCallback
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.RenderCallback
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.format.RV32BufferFormat
import java.nio.ByteBuffer
import javax.swing.SwingUtilities

/**
 * Кадры VLC для Compose: VLC декодирует в буфер BGRA (RV32), кадр копируется в массив,
 * а UI-поток на отрисовке переносит последний кадр в Skia-битмап.
 */
class VlcVideoFrames {
    private val lock = Any()
    private var pixels: ByteArray = ByteArray(0)
    private var width = 0
    private var height = 0
    private var dirty = false
    private var bitmap: Bitmap? = null

    /** Видимая часть кадра: буфер VLC бывает выше картинки (выравнивание строк декодера). */
    @Volatile var visibleWidth = 0
        private set
    @Volatile var visibleHeight = 0
        private set

    /** Счётчик кадров: Compose перерисовывает видео, когда он меняется. */
    val frameTick = mutableLongStateOf(0L)

    internal var onFrame: (width: Int, height: Int) -> Unit = { _, _ -> }

    internal val formatCallback = object : BufferFormatCallback {
        override fun getBufferFormat(sourceWidth: Int, sourceHeight: Int): BufferFormat {
            synchronized(lock) {
                width = sourceWidth
                height = sourceHeight
                pixels = ByteArray(sourceWidth * sourceHeight * 4)
                dirty = false
            }
            return RV32BufferFormat(sourceWidth, sourceHeight)
        }

        override fun newFormatSize(bufferWidth: Int, bufferHeight: Int, displayWidth: Int, displayHeight: Int) = Unit
        override fun allocatedBuffers(buffers: Array<out ByteBuffer>) = Unit
    }

    internal val renderCallback = object : RenderCallback {
        override fun lock(mediaPlayer: MediaPlayer) = Unit
        override fun unlock(mediaPlayer: MediaPlayer) = Unit

        override fun display(
            mediaPlayer: MediaPlayer,
            nativeBuffers: Array<out ByteBuffer>,
            bufferFormat: BufferFormat,
            displayWidth: Int,
            displayHeight: Int,
        ) {
            val w: Int
            val h: Int
            synchronized(lock) {
                val buffer = nativeBuffers[0]
                buffer.rewind()
                val size = minOf(pixels.size, buffer.remaining())
                buffer.get(pixels, 0, size)
                dirty = true
                w = width
                h = height
                visibleWidth = displayWidth.takeIf { it in 1..width } ?: width
                visibleHeight = displayHeight.takeIf { it in 1..height } ?: height
            }
            onFrame(visibleWidth.takeIf { it > 0 } ?: w, visibleHeight.takeIf { it > 0 } ?: h)
            SwingUtilities.invokeLater { frameTick.longValue++ }
        }
    }

    /** Текущий кадр для отрисовки (вызывать из UI-потока). */
    fun currentFrame(): Bitmap? = synchronized(lock) {
        if (width <= 0 || height <= 0 || pixels.isEmpty()) return@synchronized null
        var target = bitmap
        if (target == null || target.width != width || target.height != height) {
            // Старый битмап не закрываем вручную: он ещё может рисоваться в текущем кадре Compose
            // (смена качества посреди отрисовки). Его освободит сборщик мусора Skia.
            target = Bitmap()
            val allocated = target.allocPixels(ImageInfo(width, height, ColorType.BGRA_8888, ColorAlphaType.OPAQUE))
            if (!allocated) return@synchronized null
            bitmap = target
            dirty = true
        }
        if (dirty) {
            if (pixels.size < width * height * 4 || !target.installPixels(target.imageInfo, pixels, width * 4)) {
                return@synchronized null
            }
            target.notifyPixelsChanged()
            dirty = false
        }
        target.takeIf { it.isReadyToDraw }
    }

    internal fun clear() {
        synchronized(lock) {
            width = 0
            height = 0
            visibleWidth = 0
            visibleHeight = 0
            pixels = ByteArray(0)
            dirty = false
        }
        SwingUtilities.invokeLater { frameTick.longValue++ }
    }
}