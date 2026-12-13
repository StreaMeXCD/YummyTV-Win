package su.afk.yummy.tv.feature.account.mobile.profileedit.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.domain.account.model.ProfileImageKind
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam

/** Windows-версия: декодирование, кадрирование и сжатие в JPEG через ImageIO (EXIF-поворот не применяется). */
internal suspend fun prepareProfileImage(
    context: Context,
    uri: Uri,
    kind: ProfileImageKind,
    crop: RectF? = null,
): ByteArray? = withContext(Dispatchers.IO) {
    val source = decode(context, uri) ?: return@withContext null
    val (width, height, maxBytes) = when (kind) {
        ProfileImageKind.AVATAR -> Triple(250, 250, 2 * 1024 * 1024)
        ProfileImageKind.BANNER -> Triple(1370, 170, 4 * 1024 * 1024)
    }
    val region = source.cropToFractions(crop)
    val result = region.centerCrop(width, height)
    var quality = 94
    var output: ByteArray
    do {
        output = result.toJpeg(quality / 100f)
        quality -= 8
    } while (output.size > maxBytes && quality >= 54)
    output.takeIf { it.size <= maxBytes }
}

/** Изображение для экрана кадрирования, уменьшенное так, чтобы длинная сторона была около [maxSide]. */
internal suspend fun loadOrientedPreview(
    context: Context,
    uri: Uri,
    maxSide: Int = 2048,
): Bitmap? = withContext(Dispatchers.IO) {
    val source = decode(context, uri) ?: return@withContext null
    val longest = maxOf(source.width, source.height)
    val image = if (longest > maxSide) {
        val k = maxSide.toDouble() / longest
        source.scaled((source.width * k).toInt().coerceAtLeast(1), (source.height * k).toInt().coerceAtLeast(1))
    } else source
    Bitmap(image)
}

private fun decode(context: Context, uri: Uri): BufferedImage? {
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
    val image = runCatching { ImageIO.read(ByteArrayInputStream(bytes)) }.getOrNull() ?: return null
    if (image.width <= 0 || image.height <= 0) return null
    return image
}

private fun BufferedImage.cropToFractions(crop: RectF?): BufferedImage {
    if (crop == null) return this
    val left = (crop.left * width).toInt().coerceIn(0, width - 1)
    val top = (crop.top * height).toInt().coerceIn(0, height - 1)
    val w = (crop.width() * width).toInt().coerceIn(1, width - left)
    val h = (crop.height() * height).toInt().coerceIn(1, height - top)
    return getSubimage(left, top, w, h)
}

private fun BufferedImage.centerCrop(targetWidth: Int, targetHeight: Int): BufferedImage {
    val scale = maxOf(targetWidth.toDouble() / width, targetHeight.toDouble() / height)
    val scaledW = (width * scale).toInt().coerceAtLeast(targetWidth)
    val scaledH = (height * scale).toInt().coerceAtLeast(targetHeight)
    val scaled = scaled(scaledW, scaledH)
    return scaled.getSubimage((scaledW - targetWidth) / 2, (scaledH - targetHeight) / 2, targetWidth, targetHeight)
}

private fun BufferedImage.scaled(w: Int, h: Int): BufferedImage {
    val out = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
    val g = out.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
    g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
    g.drawImage(this, 0, 0, w, h, null)
    g.dispose()
    return out
}

private fun BufferedImage.toJpeg(quality: Float): ByteArray {
    val rgb = if (type == BufferedImage.TYPE_INT_RGB) this else scaled(width, height)
    val writer = ImageIO.getImageWritersByFormatName("jpg").next()
    val stream = ByteArrayOutputStream()
    ImageIO.createImageOutputStream(stream).use { ios ->
        writer.output = ios
        val param = writer.defaultWriteParam.apply {
            compressionMode = ImageWriteParam.MODE_EXPLICIT
            compressionQuality = quality.coerceIn(0.05f, 1f)
        }
        writer.write(null, IIOImage(rgb, null, null), param)
    }
    writer.dispose()
    return stream.toByteArray()
}