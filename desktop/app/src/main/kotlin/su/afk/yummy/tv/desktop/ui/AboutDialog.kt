package su.afk.yummy.tv.desktop.ui

import android.content.DesktopPlatform
import android.content.pm.DesktopAppVersion
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.rememberDialogState

const val UPSTREAM_URL = "https://github.com/Helandy/YummyTV"

/** Собственная версия Windows-сборки (= версия MSI), передаётся из Gradle как -Dyummytv.desktopVersion. */
val DESKTOP_VERSION: String = System.getProperty("yummytv.desktopVersion")
    ?.takeIf(String::isNotBlank)
    ?.let { if (it.count { c -> c == '.' } == 2 && it.endsWith(".0")) it.removeSuffix(".0") else it }
    ?: "dev"

/** «О программе»: обязательная атрибуция исходного проекта (CC BY-NC 4.0) и текст NOTICE. */
@Composable
fun AboutDialog(onClose: () -> Unit) {
    val notice = remember { readLegal("NOTICE") }
    DialogWindow(
        onCloseRequest = onClose,
        title = "О программе YummyTV",
        state = rememberDialogState(size = DpSize(760.dp, 640.dp)),
    ) {
        MaterialTheme(colorScheme = darkColorScheme()) {
            Surface(Modifier.fillMaxSize()) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("YummyTV для Windows", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Версия $DESKTOP_VERSION · на базе YummyTV ${DesktopAppVersion.name} · неофициальный Windows-порт")
                    Text("Windows-форк: StreaMeX и Claude ❤️", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Based on YummyTV — $UPSTREAM_URL",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text("Распространяется на условиях CC BY-NC 4.0 (см. LICENSE и NOTICE). Некоммерческое использование.")
                    Text("Обновления Windows-версии — в Telegram-канале: ${su.afk.yummy.tv.desktop.shim.DesktopAppHooks.UPDATES_URL}")
                    Surface(
                        tonalElevation = 2.dp,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth().weight(1f).heightIn(min = 120.dp),
                    ) {
                        Text(
                            notice,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { DesktopPlatform.openUrl(su.afk.yummy.tv.desktop.shim.DesktopAppHooks.UPDATES_URL) }) {
                            Text("Обновления (Telegram)")
                        }
                        OutlinedButton(onClick = { DesktopPlatform.openUrl(UPSTREAM_URL) }) { Text("Исходный проект") }
                        OutlinedButton(onClick = { DesktopPlatform.openUrl("$UPSTREAM_URL/blob/main/LICENSE") }) { Text("Лицензия") }
                        Button(onClick = onClose) { Text("Закрыть") }
                    }
                }
            }
        }
    }
}

private fun readLegal(name: String): String =
    AboutDialog::class.java.getResourceAsStream("/legal/$name")?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        ?: "Based on YummyTV — $UPSTREAM_URL"

private object AboutDialog