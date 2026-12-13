package androidx.compose.material3

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg

/**
 * Windows-версия Material You: «системная палитра» строится от цвета акцента Windows
 * (Параметры → Персонализация → Цвета). Если прочитать его не удалось — базовая палитра M3.
 */
fun dynamicDarkColorScheme(context: Context): ColorScheme {
    val accent = WindowsAccent.color() ?: return darkColorScheme()
    return darkColorScheme(
        primary = accent.lighten(0.35f),
        onPrimary = Color(0xFF1B1B1F),
        primaryContainer = accent.darken(0.45f),
        onPrimaryContainer = accent.lighten(0.7f),
        secondary = accent.lighten(0.5f),
        tertiary = accent.lighten(0.2f),
    )
}

fun dynamicLightColorScheme(context: Context): ColorScheme {
    val accent = WindowsAccent.color() ?: return lightColorScheme()
    return lightColorScheme(
        primary = accent.darken(0.15f),
        onPrimary = Color.White,
        primaryContainer = accent.lighten(0.75f),
        onPrimaryContainer = accent.darken(0.6f),
        secondary = accent.darken(0.3f),
        tertiary = accent,
    )
}

private object WindowsAccent {
    private val cached: Color? by lazy {
        runCatching {
            // DWM хранит акцент как 0xAABBGGRR.
            val abgr = Advapi32Util.registryGetIntValue(
                WinReg.HKEY_CURRENT_USER,
                "Software\\Microsoft\\Windows\\DWM",
                "AccentColor",
            )
            val r = abgr and 0xFF
            val g = abgr shr 8 and 0xFF
            val b = abgr shr 16 and 0xFF
            Color(r, g, b)
        }.getOrNull()
    }

    fun color(): Color? = cached
}

private fun Color.lighten(fraction: Float) = Color(
    red + (1f - red) * fraction,
    green + (1f - green) * fraction,
    blue + (1f - blue) * fraction,
)

private fun Color.darken(fraction: Float) = Color(red * (1f - fraction), green * (1f - fraction), blue * (1f - fraction))
