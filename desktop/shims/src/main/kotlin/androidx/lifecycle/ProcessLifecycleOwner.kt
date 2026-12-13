package androidx.lifecycle

/**
 * Windows-версия ProcessLifecycleOwner: жизненный цикл всего приложения. Окно приложения
 * переводит его в RESUMED при показе/активации и в CREATED при сворачивании (см. :app Main.kt).
 */
class ProcessLifecycleOwner private constructor() : LifecycleOwner {

    private val registry = LifecycleRegistry.createUnsafe(this)

    override val lifecycle: Lifecycle get() = registry

    fun moveTo(state: Lifecycle.State) {
        registry.currentState = state
    }

    companion object {
        private val instance = ProcessLifecycleOwner()

        @JvmStatic
        fun get(): ProcessLifecycleOwner = instance
    }
}
