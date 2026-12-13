package androidx.compose.ui.res

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import su.afk.yummy.tv.desktop.shim.DesktopResourceFiles
import su.afk.yummy.tv.desktop.shim.DesktopStrings
import org.jetbrains.skia.Image
import org.xml.sax.InputSource

// Windows-версии функций Android Compose для ресурсов по целочисленному id (R.string.x и т.д.).

@Composable
@ReadOnlyComposable
fun stringResource(id: Int): String = DesktopStrings.get(id)

@Composable
@ReadOnlyComposable
fun stringResource(id: Int, vararg formatArgs: Any): String = DesktopStrings.format(id, *formatArgs)

@Composable
@ReadOnlyComposable
fun pluralStringResource(id: Int, count: Int): String = DesktopStrings.plural(id, count)

@Composable
@ReadOnlyComposable
fun pluralStringResource(id: Int, count: Int, vararg formatArgs: Any): String =
    DesktopStrings.plural(id, count, *formatArgs)

@Composable
fun painterResource(id: Int): Painter {
    val density = LocalDensity.current
    val file = DesktopResourceFiles.path(id)
    if (file == null) return remember { ColorPainter(Color.Transparent) }
    return if (file.endsWith(".xml")) {
        val vector = remember(id, density) {
            DesktopResourceFiles.open(file)!!.use { loadXmlImageVector(InputSource(it), density) }
        }
        rememberVectorPainter(vector)
    } else {
        remember(id) {
            val bytes = DesktopResourceFiles.open(file)!!.use { it.readBytes() }
            BitmapPainter(Image.makeFromEncoded(bytes).toComposeImageBitmap())
        }
    }
}
