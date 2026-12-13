// YummyTV для Windows. Based on YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, см. NOTICE)
package su.afk.yummy.tv.desktop

import android.content.DesktopApplicationContext
import android.content.pm.DesktopAppVersion
import android.content.res.Configuration
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.CreationExtras
import kotlin.reflect.KClass
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import dagger.hilt.android.DesktopEntryPoints
import su.afk.yummy.tv.core.designsystem.locals.LocalStaticBaseUrl
import su.afk.yummy.tv.core.model.anime.utils.PosterMirrorConfig
import su.afk.yummy.tv.desktop.di.DaggerDesktopComponent
import su.afk.yummy.tv.desktop.shim.DesktopBackDispatcher
import su.afk.yummy.tv.desktop.shim.DesktopViewModels
import su.afk.yummy.tv.desktop.platform.BorderlessFullscreen
import su.afk.yummy.tv.desktop.platform.WindowMemory
import su.afk.yummy.tv.desktop.ui.AboutDialog
import su.afk.yummy.tv.desktop.ui.PictureInPictureControls
import su.afk.yummy.tv.desktop.ui.PictureInPictureWindowEffect
import su.afk.yummy.tv.desktop.ui.exitPictureInPicture
import su.afk.yummy.tv.feature.player.mobile.pip.MobilePlayerPipController
import su.afk.yummy.tv.desktop.ui.ToastHost
import su.afk.yummy.tv.feature.account.mobile.chooser.MobileAccountChooserHost
import java.awt.Dimension
import su.afk.yummy.tv.core.network.BuildConfig as NetworkBuildConfig

@OptIn(ExperimentalComposeUiApi::class)
fun main(args: Array<String>) {
    if (args.firstOrNull() == "--player-selftest") return runPlayerSelfTest(args.drop(1))
    DesktopAppVersion.name = NetworkBuildConfig.VERSION_NAME
    PosterMirrorConfig.host = NetworkBuildConfig.STATIC_HOST

    val component = DaggerDesktopComponent.factory().create(DesktopApplicationContext)
    DesktopEntryPoints.component = component
    DesktopViewModels.providers = component.viewModelProviders()
    DesktopViewModels.assistedFactories = component.assistedFactories()

    component.appLogCollector().start()
    // Пользовательские пороги «просмотрено» (на Android — AppStartupRunner).
    component.watchedEpisodeRuleSync().start()
    component.imageLoaderInstaller().install()

    val mainGraph = component.mainGraph()
    val siteApiConfig = component.siteApiConfig()
    // Один стор на окно — как у Activity на Android.
    val viewModelStoreOwner = object : ViewModelStoreOwner, HasDefaultViewModelProviderFactory {
        override val viewModelStore = ViewModelStore()
        override val defaultViewModelProviderFactory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T =
                DesktopViewModels.create(modelClass.java)
        }
    }

    application {
        // Сразу на прошлом месте, точнее — WindowMemory.restore ниже.
        val windowState = WindowMemory.initialBounds().let { b ->
            if (b == null) {
                rememberWindowState(size = DpSize(1280.dp, 820.dp))
            } else {
                rememberWindowState(
                    position = WindowPosition(b.x.dp, b.y.dp),
                    size = DpSize(b.width.dp, b.height.dp),
                )
            }
        }
        var showAbout by remember { mutableStateOf(false) }
        val mainWindow = remember { arrayOfNulls<java.awt.Window>(1) } // для onCloseRequest

        Window(
            onCloseRequest = {
                // В «картинке в картинке» положение окна уже сохранено при входе в неё.
                if (!MobilePlayerPipController.isInPictureInPictureMode) mainWindow[0]?.let(WindowMemory::save)
                viewModelStoreOwner.viewModelStore.clear()
                exitApplication()
            },
            state = windowState,
            title = "YummyTV",
            icon = AppIcon.painter(),
            // Esc — «Назад», если экран не обработал клавишу сам.
            onKeyEvent = { event ->
                val pip = MobilePlayerPipController.isInPictureInPictureMode
                val down = event.type == KeyEventType.KeyDown
                if (pip && down && (event.key == Key.Escape || event.key == Key.P)) {
                    exitPictureInPicture()
                    true
                } else if (pip && down && event.key == Key.Spacebar) {
                    su.afk.yummy.tv.desktop.shim.DesktopAppHooks.playPause()
                    true
                } else if (!pip && down && event.key == Key.P && su.afk.yummy.tv.desktop.shim.DesktopAppHooks.playerOpen) {
                    MobilePlayerPipController.isInPictureInPictureMode = true
                    true
                } else if (event.key == Key.Escape && event.type == KeyEventType.KeyDown) {
                    DesktopBackDispatcher.dispatch()
                } else if (event.key == Key.F1 && event.type == KeyEventType.KeyDown) {
                    showAbout = true
                    true
                } else if (event.key == Key.F11 && event.type == KeyEventType.KeyDown) {
                    su.afk.yummy.tv.desktop.shim.DesktopAppHooks.toggleFullscreen()
                    true
                } else {
                    false
                }
            },
        ) {
            androidx.compose.runtime.LaunchedEffect(Unit) {
                // Один раз, а не при каждой рекомпозиции: в «картинке в картинке» минимум меньше.
                window.minimumSize = Dimension(480, 600)
                su.afk.yummy.tv.desktop.platform.DarkTitleBar.apply(window)
                mainWindow[0] = window
                // После показа: до него Compose ещё ставит окно по WindowState и перетёр бы положение.
                while (!window.isShowing) kotlinx.coroutines.delay(10)
                WindowMemory.restore(window)
            }
            // Плеер: «не гасить экран» и «скрыть системные панели» (= полный экран окна).
            androidx.compose.runtime.DisposableEffect(Unit) {
                var keepAwakeToken: Any? = null
                android.view.DesktopViewHooks.onKeepScreenOn = { keep ->
                    javax.swing.SwingUtilities.invokeLater {
                        if (keep && keepAwakeToken == null) {
                            keepAwakeToken = su.afk.yummy.tv.desktop.platform.DesktopKeepAwake.acquire()
                        } else if (!keep) {
                            keepAwakeToken?.let(su.afk.yummy.tv.desktop.platform.DesktopKeepAwake::release)
                            keepAwakeToken = null
                        }
                    }
                }
                android.view.DesktopViewHooks.onFullscreen = { fullscreen ->
                    javax.swing.SwingUtilities.invokeLater {
                        BorderlessFullscreen.set(window, fullscreen)
                    }
                }
                onDispose {}
            }
            // Меню окна нет (полоса AWT-меню не вписывается в оформление): «О программе» — в
            // Настройки → «О приложении» и по F1, полный экран — F11, «Назад» — Esc / кнопка мыши.
            androidx.compose.runtime.DisposableEffect(Unit) {
                su.afk.yummy.tv.desktop.shim.DesktopAppHooks.showAbout = { showAbout = true }
                // Не WindowPlacement.Fullscreen: тот сворачивается, когда окно теряет фокус.
                su.afk.yummy.tv.desktop.shim.DesktopAppHooks.toggleFullscreen = {
                    BorderlessFullscreen.toggle(window)
                }
                onDispose {
                    su.afk.yummy.tv.desktop.shim.DesktopAppHooks.showAbout = {}
                    su.afk.yummy.tv.desktop.shim.DesktopAppHooks.toggleFullscreen = {}
                }
            }

            WindowLifecycle(window)
            PictureInPictureWindowEffect(window, windowState)

            BoxWithConstraints(
                // Кнопка «Назад» на мыши.
                Modifier.onPointerEvent(PointerEventType.Press) { event ->
                    if (event.button == PointerButton.Back) DesktopBackDispatcher.dispatch()
                },
            ) {
                val configuration = remember(maxWidth, maxHeight) {
                    Configuration().apply {
                        screenWidthDp = maxWidth.value.toInt()
                        screenHeightDp = maxHeight.value.toInt()
                        smallestScreenWidthDp = minOf(screenWidthDp, screenHeightDp)
                        orientation = if (screenWidthDp >= screenHeightDp) {
                            Configuration.ORIENTATION_LANDSCAPE
                        } else {
                            Configuration.ORIENTATION_PORTRAIT
                        }
                    }
                }
                CompositionLocalProvider(
                    LocalViewModelStoreOwner provides viewModelStoreOwner,
                    LocalConfiguration provides configuration,
                    LocalStaticBaseUrl provides siteApiConfig.staticBaseUrl,
                ) {
                    MobileAccountChooserHost(
                        onPrepareGraph = { accountChanged ->
                            if (accountChanged) mainGraph.resetForAccountChange()
                        },
                        onGraphReady = {},
                    ) { overlay -> mainGraph.MainGraph(overlay) }
                    ToastHost()
                    if (MobilePlayerPipController.isInPictureInPictureMode) PictureInPictureControls()
                }
            }

            if (showAbout) AboutDialog(onClose = { showAbout = false })
        }
    }
}

/** Жизненный цикл «процесса» следует за окном: свернули — STARTED→CREATED, развернули — RESUMED. */
@androidx.compose.runtime.Composable
private fun WindowLifecycle(window: java.awt.Window) {
    androidx.compose.runtime.DisposableEffect(window) {
        val owner = ProcessLifecycleOwner.get()
        owner.moveTo(Lifecycle.State.RESUMED)
        val listener = object : java.awt.event.WindowAdapter() {
            override fun windowIconified(e: java.awt.event.WindowEvent) = owner.moveTo(Lifecycle.State.CREATED)
            override fun windowDeiconified(e: java.awt.event.WindowEvent) = owner.moveTo(Lifecycle.State.RESUMED)
        }
        window.addWindowListener(listener)
        onDispose {
            window.removeWindowListener(listener)
            owner.moveTo(Lifecycle.State.CREATED)
        }
    }
}
