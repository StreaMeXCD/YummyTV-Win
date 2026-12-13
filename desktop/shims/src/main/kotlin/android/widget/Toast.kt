package android.widget

import android.content.Context
import su.afk.yummy.tv.desktop.shim.DesktopToasts

/** Windows-версия Toast: сообщение показывает корень приложения (см. DesktopToasts). */
class Toast private constructor(private val text: CharSequence, private val duration: Int) {

    fun show() = DesktopToasts.show(text.toString(), long = duration == LENGTH_LONG)

    fun cancel() = Unit

    companion object {
        const val LENGTH_SHORT = 0
        const val LENGTH_LONG = 1

        @JvmStatic
        fun makeText(context: Context?, text: CharSequence, duration: Int): Toast = Toast(text, duration)

        @JvmStatic
        fun makeText(context: Context?, resId: Int, duration: Int): Toast =
            Toast(context?.getString(resId).orEmpty(), duration)
    }
}
