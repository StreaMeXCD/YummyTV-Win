package su.afk.yummy.tv.desktop.shim

/** Стек обработчиков «Назад» для Windows-версии (см. androidx.activity.compose.BackHandler). */
object DesktopBackDispatcher {

    class Callback(
        @Volatile var enabled: Boolean,
        @Volatile var onBack: () -> Unit,
    )

    private val callbacks = ArrayList<Callback>()

    /** Обработчик последнего уровня (навигация приложения), срабатывает, если других нет. */
    @Volatile
    var fallback: (() -> Boolean)? = null

    fun register(callback: Callback) = synchronized(callbacks) { callbacks += callback }

    fun unregister(callback: Callback) = synchronized(callbacks) { callbacks -= callback }

    /** @return true, если «Назад» кто-то обработал. */
    fun dispatch(): Boolean {
        val top = synchronized(callbacks) { callbacks.lastOrNull { it.enabled } }
        if (top != null) {
            top.onBack()
            return true
        }
        return fallback?.invoke() ?: false
    }
}
