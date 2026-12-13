package android.webkit

import android.content.Context

/** На Windows системного WebView нет: вызывающий код откатывается на свой запасной User-Agent. */
object WebSettings {
    @JvmStatic
    fun getDefaultUserAgent(context: Context): String = throw UnsupportedOperationException("No system WebView on Windows")
}