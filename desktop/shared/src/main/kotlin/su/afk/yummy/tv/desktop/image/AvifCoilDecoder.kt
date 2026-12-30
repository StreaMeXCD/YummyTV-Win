package su.afk.yummy.tv.desktop.image

import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DecodeResult
import coil3.decode.DecodeUtils
import coil3.decode.Decoder
import coil3.decode.ImageSource
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import coil3.size.pxOrElse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import okio.ByteString.Companion.encodeUtf8
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.MipmapMode
import su.afk.yummy.tv.desktop.player.VlcAvifDecoder

/** AVIF для Coil (обложки новостей). Остальные форматы открывает Skia. */
internal class AvifCoilDecoder(private val source: ImageSource, private val options: Options) : Decoder {

    override suspend fun decode(): DecodeResult {
        val full = runInterruptible(Dispatchers.IO) {
            VlcAvifDecoder.decode(source.source().readByteArray())
        }
        // Обложки приходят до 1920 px, а карточка в несколько раз меньше: полный размер в памяти не держим.
        val scale = DecodeUtils.computeSizeMultiplier(
            srcWidth = full.width,
            srcHeight = full.height,
            dstWidth = options.size.width.pxOrElse { full.width },
            dstHeight = options.size.height.pxOrElse { full.height },
            scale = options.scale,
        )
        val bitmap = if (scale < 1.0) full.scaled(scale) else full
        bitmap.setImmutable()
        return DecodeResult(image = bitmap.asImage(), isSampled = scale < 1.0)
    }

    private fun Bitmap.scaled(scale: Double): Bitmap {
        val target = Bitmap()
        val width = (this.width * scale).toInt().coerceAtLeast(1)
        val height = (this.height * scale).toInt().coerceAtLeast(1)
        check(target.allocPixels(imageInfo.withWidthHeight(width, height)))
        Image.makeFromBitmap(this).use { image ->
            val pixels = checkNotNull(target.peekPixels())
            check(image.scalePixels(pixels, FilterMipmap(FilterMode.LINEAR, MipmapMode.LINEAR), false))
        }
        return target
    }

    class Factory : Decoder.Factory {
        override fun create(result: SourceFetchResult, options: Options, imageLoader: ImageLoader): Decoder? {
            val source = result.source.source()
            val isAvif = BRANDS.any { source.rangeEquals(BRAND_OFFSET, it) }
            return if (isAvif) AvifCoilDecoder(result.source, options) else null
        }
    }

    private companion object {
        const val BRAND_OFFSET = 4L
        val BRANDS = listOf("ftypavif".encodeUtf8(), "ftypavis".encodeUtf8())
    }
}
