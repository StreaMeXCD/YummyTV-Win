package su.afk.yummy.tv.desktop.shim

import androidx.lifecycle.ViewModel
import javax.inject.Provider

/**
 * Реестр ViewModel-ов для hiltViewModel() на Windows. Заполняется из Dagger-компонента
 * приложения: обычные ViewModel-и — через [providers], @AssistedInject — через [assistedFactories].
 */
object DesktopViewModels {

    @Volatile
    var providers: Map<Class<*>, Provider<ViewModel>> = emptyMap()

    @Volatile
    var assistedFactories: Map<Class<*>, Provider<Any>> = emptyMap()

    fun <VM : ViewModel> create(type: Class<VM>): VM {
        val provider = providers[type] ?: error("ViewModel ${type.name} не зарегистрирован в Windows-компоненте")
        return type.cast(provider.get())
    }

    fun <F> assistedFactory(type: Class<F>): F {
        val provider = assistedFactories[type] ?: error("Фабрика ${type.name} не зарегистрирована в Windows-компоненте")
        return type.cast(provider.get())
    }
}
