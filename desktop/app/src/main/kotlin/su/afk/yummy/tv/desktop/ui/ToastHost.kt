package su.afk.yummy.tv.desktop.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import su.afk.yummy.tv.desktop.shim.DesktopToasts

/** Показ android.widget.Toast в окне: плашка внизу по центру. */
@Composable
fun ToastHost() {
    var current by remember { mutableStateOf<DesktopToasts.Message?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        DesktopToasts.messages.collect { message ->
            current = message
            visible = true
            delay(if (message.long) 3_500 else 2_000)
            visible = false
            delay(250)
        }
    }
    Box(Modifier.fillMaxSize().padding(bottom = 96.dp), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
            Surface(color = Color(0xE6303030), shape = MaterialTheme.shapes.large) {
                Text(
                    current?.text.orEmpty(),
                    color = Color.White,
                    modifier = Modifier.widthIn(max = 480.dp).padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }
        }
    }
}