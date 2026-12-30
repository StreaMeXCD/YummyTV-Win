package su.afk.yummy.tv.desktop.player

import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import uk.co.caprica.vlcj.factory.MediaPlayerFactory
import uk.co.caprica.vlcj.player.base.MediaPlayer
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.BufferFormat
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.BufferFormatCallback
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.RenderCallback
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/**
 * Картинки AVIF через встроенный VLC: Skia на Windows этот формат не открывает, а декодер AV1
 * (dav1d) в VLC уже есть. Прозрачность не поддерживается: картинка всегда непрозрачная.
 */
object VlcAvifDecoder {
    private const val TIMEOUT_SECONDS = 5L
    private const val ATTEMPTS = 2

    private val factory by lazy {
        MediaPlayerFactory(
            VlcDiscovery.create(),
            "--quiet", "--no-audio", "--no-spu", "--no-osd", "--no-video-title-show",
            // --file-caching не уменьшать: без буфера VLC под нагрузкой доходит до конца файла раньше,
            // чем показывает кадр, и картинка теряется.
            "--avcodec-hw=none",
        )
    }

    /** Декодирует картинку целиком. Блокирует поток; одновременно работает один декодер. */
    @Synchronized
    fun decode(bytes: ByteArray): Bitmap {
        val image = AvifImage.parse(bytes) ?: throw IOException("Unsupported AVIF")
        val file = File.createTempFile("yummytv-", ".ivf")
        try {
            file.writeBytes(image.toIvf())
            repeat(ATTEMPTS - 1) {
                runCatching { firstFrame(file) }.onSuccess { return it.toBitmap(image) }
            }
            return firstFrame(file).toBitmap(image)
        } finally {
            file.delete()
        }
    }

    /** Кадр I420: плоскости Y, U, V без отступов между строками. */
    private class Yuv(val width: Int, val height: Int, val y: ByteArray, val u: ByteArray, val v: ByteArray)

    private fun firstFrame(file: File): Yuv {
        val result = CompletableFuture<Yuv>()
        val player = factory.mediaPlayers().newEmbeddedMediaPlayer()
        try {
            val format = object : BufferFormatCallback {
                override fun getBufferFormat(sourceWidth: Int, sourceHeight: Int): BufferFormat {
                    // Чётные размеры: плоскости цвета вдвое меньше.
                    val w = (sourceWidth + 1) / 2 * 2
                    val h = (sourceHeight + 1) / 2 * 2
                    return BufferFormat("I420", w, h, intArrayOf(w, w / 2, w / 2), intArrayOf(h, h / 2, h / 2))
                }

                override fun newFormatSize(bufferWidth: Int, bufferHeight: Int, displayWidth: Int, displayHeight: Int) = Unit
                override fun allocatedBuffers(buffers: Array<out ByteBuffer>) = Unit
            }
            val render = object : RenderCallback {
                override fun lock(mediaPlayer: MediaPlayer) = Unit
                override fun unlock(mediaPlayer: MediaPlayer) = Unit
                override fun display(
                    mediaPlayer: MediaPlayer,
                    nativeBuffers: Array<out ByteBuffer>,
                    bufferFormat: BufferFormat,
                    displayWidth: Int,
                    displayHeight: Int,
                ) {
                    if (result.isDone) return
                    runCatching {
                        val w = bufferFormat.width
                        val h = bufferFormat.height
                        fun plane(index: Int, size: Int) = ByteArray(size).also { nativeBuffers[index].duplicate().rewind().get(it) }
                        Yuv(w, h, plane(0, w * h), plane(1, w * h / 4), plane(2, w * h / 4))
                    }.onSuccess(result::complete).onFailure(result::completeExceptionally)
                }
            }
            player.videoSurface().set(factory.videoSurfaces().newVideoSurface(format, render, true))
            player.events().addMediaPlayerEventListener(object : MediaPlayerEventAdapter() {
                override fun error(mediaPlayer: MediaPlayer) {
                    result.completeExceptionally(IOException("VLC failed to decode AVIF"))
                }

                override fun finished(mediaPlayer: MediaPlayer) {
                    result.completeExceptionally(IOException("VLC returned no AVIF frame"))
                }
            })
            player.media().play(file.absolutePath)
            return result.get(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        } catch (e: java.util.concurrent.ExecutionException) {
            throw e.cause ?: e
        } catch (e: java.util.concurrent.TimeoutException) {
            throw IOException("AVIF decoding timed out", e)
        } finally {
            player.controls().stop()
            player.release()
        }
    }

    /**
     * YUV → BGRA своими силами: VLC не учитывает полный диапазон яркости и делает картинку контрастнее.
     * Буфер VLC шире картинки (выравнивание), лишнее справа и снизу отбрасывается.
     */
    private fun Yuv.toBitmap(image: AvifImage): Bitmap {
        val w = minOf(image.width, width)
        val h = minOf(image.height, height)
        val kr = if (image.bt709) 0.2126f else 0.299f
        val kb = if (image.bt709) 0.0722f else 0.114f
        val kg = 1 - kr - kb
        val lumaScale = if (image.fullRange) 1f else 255f / 219f
        val lumaOffset = if (image.fullRange) 0 else 16
        val chromaScale = if (image.fullRange) 1f else 255f / 224f
        val rv = 2 * (1 - kr) * chromaScale
        val bu = 2 * (1 - kb) * chromaScale
        val gv = rv * kr / kg
        val gu = bu * kb / kg
        val out = ByteArray(w * h * 4)
        var o = 0
        for (row in 0 until h) {
            val line = row * width
            val chromaLine = row / 2 * (width / 2)
            for (x in 0 until w) {
                val l = ((y[line + x].toInt() and 0xff) - lumaOffset) * lumaScale + 0.5f
                val cb = (u[chromaLine + x / 2].toInt() and 0xff) - 128
                val cr = (v[chromaLine + x / 2].toInt() and 0xff) - 128
                out[o++] = (l + bu * cb).toInt().coerceIn(0, 255).toByte()
                out[o++] = (l - gu * cb - gv * cr).toInt().coerceIn(0, 255).toByte()
                out[o++] = (l + rv * cr).toInt().coerceIn(0, 255).toByte()
                out[o++] = -1
            }
        }
        val bitmap = Bitmap()
        check(bitmap.installPixels(ImageInfo(w, h, ColorType.BGRA_8888, ColorAlphaType.OPAQUE), out, w * 4))
        return bitmap
    }
}
