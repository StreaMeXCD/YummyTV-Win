package androidx.media3.ui.compose

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.media3.common.Player
import su.afk.yummy.tv.desktop.player.VlcPlayer

const val SURFACE_TYPE_SURFACE_VIEW = 1
const val SURFACE_TYPE_TEXTURE_VIEW = 2

/** Windows-версия ContentFrame из media3-ui-compose: рисует кадры VLC с нужным масштабированием. */
@Composable
fun ContentFrame(
    player: Player?,
    modifier: Modifier = Modifier,
    surfaceType: Int = SURFACE_TYPE_SURFACE_VIEW,
    contentScale: ContentScale = ContentScale.Fit,
    keepContentOnReset: Boolean = false,
    shutter: @Composable () -> Unit = {},
) {
    val frames = (player as? VlcPlayer)?.frames
    if (frames == null) {
        Box(modifier) { shutter() }
        return
    }
    val tick = frames.frameTick.longValue
    val bitmap = frames.currentFrame()
    Box(modifier) {
        if (bitmap == null) {
            shutter()
        } else {
            Canvas(Modifier.fillMaxSize()) {
                @Suppress("UNUSED_EXPRESSION") tick
                val frame = frames.currentFrame() ?: return@Canvas
                // Только видимая часть буфера: снизу у декодера бывают строки выравнивания.
                val srcW = frames.visibleWidth.takeIf { it in 1..frame.width } ?: frame.width
                val srcH = frames.visibleHeight.takeIf { it in 1..frame.height } ?: frame.height
                val src = Size(srcW.toFloat(), srcH.toFloat())
                val scale = contentScale.computeScaleFactor(src, size)
                val dstW = src.width * scale.scaleX
                val dstH = src.height * scale.scaleY
                val offset = Offset((size.width - dstW) / 2f, (size.height - dstH) / 2f)
                // Кадр, который Skia не смогла принять (смена формата между кадрами), просто пропускается.
                runCatching {
                    drawImage(
                        image = frame.asComposeImageBitmap(),
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(srcW, srcH),
                        dstOffset = IntOffset(offset.x.toInt(), offset.y.toInt()),
                        dstSize = IntSize(dstW.toInt(), dstH.toInt()),
                        filterQuality = FilterQuality.Medium,
                    )
                }
            }
        }
    }
}