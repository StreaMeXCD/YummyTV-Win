package su.afk.yummy.tv.core.designsystem.video

import android.content.DesktopPlatform
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import java.util.Locale

/**
 * Windows-версия встроенного плеера трейлера. Системного WebView на Windows нет, поэтому трейлер
 * открывается в браузере по умолчанию.
 */
@Composable
fun TrailerWebPlayer(
    videoId: String?,
    embedUrl: String,
    controller: TrailerWebPlayerController,
    onError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val url = videoId?.let { "https://www.youtube.com/watch?v=$it" } ?: embedUrl
    val label = when (Locale.getDefault().language) {
        "ru", "be", "kk" -> "Открыть трейлер в браузере"
        "uk" -> "Відкрити трейлер у браузері"
        else -> "Open trailer in browser"
    }
    Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        Button(onClick = { DesktopPlatform.openUrl(url) }) { Text(label) }
    }
}