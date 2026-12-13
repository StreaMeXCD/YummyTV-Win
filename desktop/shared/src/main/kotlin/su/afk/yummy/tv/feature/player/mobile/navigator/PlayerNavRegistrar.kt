package su.afk.yummy.tv.feature.player.mobile.navigator

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.desktop.player.VlcPlayer
import su.afk.yummy.tv.feature.player.IMobilePlayerEntry
import su.afk.yummy.tv.feature.player.PlayerViewModel
import su.afk.yummy.tv.feature.player.mobile.PlayerMobileScreen
import su.afk.yummy.tv.feature.player.navigator.PLAYER_CONTENT_KEY
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import java.util.Locale
import javax.inject.Inject

/**
 * Windows-версия: на Android плеер — отдельная Activity (ради PiP). На Windows это обычный
 * экран в стеке навигации на всё окно; PlayerHostNavigation без хоста работает через стек.
 */
class PlayerNavRegistrar @Inject constructor() : IMobilePlayerEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<PlayerDestination>(clazzContentKey = { PLAYER_CONTENT_KEY }) { dest ->
                if (!VlcPlayer.isAvailable) {
                    Box(Modifier.fillMaxSize().background(Color.Black).padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(vlcMissingText(), color = Color.White)
                    }
                    return@entry
                }
                val viewModel = hiltViewModel<PlayerViewModel, PlayerViewModel.Factory>(
                    key = "$PLAYER_CONTENT_KEY:${dest.hashCode()}",
                    creationCallback = { factory -> factory.create(dest) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    PlayerMobileScreen(dest = dest, state = state, effect = effect, onEvent = onEvent)
                }
            }
        }

    private fun vlcMissingText(): String = when (Locale.getDefault().language) {
        "ru", "be", "kk" -> "Для воспроизведения нужен VLC media player (64-бит). Установите его с videolan.org и перезапустите YummyTV."
        "uk" -> "Для відтворення потрібен VLC media player (64-біт). Встановіть його з videolan.org і перезапустіть YummyTV."
        else -> "VLC media player (64-bit) is required for playback. Install it from videolan.org and restart YummyTV."
    }
}