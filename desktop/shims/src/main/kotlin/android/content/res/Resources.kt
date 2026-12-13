package android.content.res

import su.afk.yummy.tv.desktop.shim.DesktopStrings

/** Windows-заглушка android.content.res.Resources: строки и множественные числа по id. */
object Resources {
    fun getString(id: Int): String = DesktopStrings.get(id)
    fun getString(id: Int, vararg args: Any?): String = DesktopStrings.format(id, *args)
    fun getQuantityString(id: Int, quantity: Int): String = DesktopStrings.plural(id, quantity)
    fun getQuantityString(id: Int, quantity: Int, vararg args: Any?): String =
        DesktopStrings.plural(id, quantity, *args)
    fun getText(id: Int): CharSequence = getString(id)
    val configuration: Configuration get() = Configuration()
    val displayMetrics: DisplayMetrics get() = DisplayMetrics()
}
