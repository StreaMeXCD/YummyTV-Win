package android.content

import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.net.URI
import java.util.Locale

/** Действия Windows, которыми заменяются Android-интенты. */
object DesktopPlatform {

    fun openUrl(url: String) {
        runCatching {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI(url))
            } else {
                ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start()
            }
        }.onFailure { throw ActivityNotFoundException(it.message) }
    }

    fun copyToClipboard(text: String) {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
    }

    fun copiedMessage(): String = when (Locale.getDefault().language) {
        "ru" -> "Ссылка скопирована в буфер обмена"
        "uk" -> "Посилання скопійовано в буфер обміну"
        else -> "Copied to clipboard"
    }
}
