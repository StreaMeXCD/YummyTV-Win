package androidx.hilt.lifecycle.viewmodel.compose

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import su.afk.yummy.tv.desktop.shim.DesktopViewModels

/**
 * Windows-версия hiltViewModel(): ViewModel создаёт Dagger-компонент приложения
 * (карты ViewModel-ов и assisted-фабрик заполняет :app при запуске).
 */
@Composable
inline fun <reified VM : ViewModel> hiltViewModel(
    viewModelStoreOwner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current) {
        "No ViewModelStoreOwner was provided via LocalViewModelStoreOwner"
    },
    key: String? = null,
): VM = viewModel(viewModelStoreOwner = viewModelStoreOwner, key = key) {
    DesktopViewModels.create(VM::class.java)
}

@Composable
inline fun <reified VM : ViewModel, reified VMF : Any> hiltViewModel(
    viewModelStoreOwner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current) {
        "No ViewModelStoreOwner was provided via LocalViewModelStoreOwner"
    },
    key: String? = null,
    noinline creationCallback: (VMF) -> VM,
): VM = viewModel(viewModelStoreOwner = viewModelStoreOwner, key = key) {
    creationCallback(DesktopViewModels.assistedFactory(VMF::class.java))
}
