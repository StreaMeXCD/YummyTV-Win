package su.afk.yummy.tv.desktop.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import kotlinx.coroutines.delay
import su.afk.yummy.tv.desktop.platform.BorderlessFullscreen
import su.afk.yummy.tv.desktop.platform.WindowMemory
import su.afk.yummy.tv.desktop.shim.DesktopAppHooks
import su.afk.yummy.tv.feature.player.mobile.pip.MobilePlayerPipController
import java.awt.Dimension
import java.awt.Rectangle
import java.awt.Toolkit

private val PIP_SIZE = DpSize(480.dp, 300.dp) // 16:9 под видео + заголовок окна
private val PIP_MARGIN = 16.dp
private val NORMAL_MIN_SIZE = Dimension(480, 600)
private val PIP_MIN_SIZE = Dimension(256, 180)

/**
 * «Картинка в картинке» на Windows: то же окно сжимается в правый нижний угол экрана и встаёт
 * поверх остальных окон (как мини-режим обычных плееров). Плеер при этом в своём PiP-режиме:
 * без панелей и жестов. Выход восстанавливает прежние размер, положение и режим окна.
 */
@Composable
fun PictureInPictureWindowEffect(window: java.awt.Window, state: WindowState) {
    val pip = MobilePlayerPipController.isInPictureInPictureMode
    // Реальные границы окна, а не WindowState: позиция там может быть «по умолчанию системы».
    var saved by remember { mutableStateOf<Pair<WindowPlacement, Rectangle>?>(null) }
    var wasFullscreen by remember { mutableStateOf(false) }
    LaunchedEffect(pip) {
        if (pip) {
            // Закроют окно прямо в мини-режиме — при следующем запуске оно откроется как до него.
            if (saved == null) WindowMemory.save(window)
            if (saved == null && BorderlessFullscreen.isActive) {
                wasFullscreen = true
                BorderlessFullscreen.set(window, false)
                delay(150)
            }
            if (saved == null) saved = state.placement to window.bounds
            // Угол того монитора, где сейчас окно, за вычетом панели задач.
            val config = window.graphicsConfiguration
            val insets = Toolkit.getDefaultToolkit().getScreenInsets(config)
            val screen = config.bounds
            if (state.placement != WindowPlacement.Floating) {
                state.placement = WindowPlacement.Floating
                delay(150) // выход из развёрнутого/полноэкранного режима применяется асинхронно
            }
            // Границы задаются самому окну: WindowState подхватывает промежуточный размер от
            // смены minimumSize и перетирал бы им заданный.
            val w = PIP_SIZE.width.value.toInt()
            val h = PIP_SIZE.height.value.toInt()
            val m = PIP_MARGIN.value.toInt()
            window.minimumSize = PIP_MIN_SIZE
            window.bounds = Rectangle(
                screen.x + screen.width - insets.right - w - m,
                screen.y + screen.height - insets.bottom - h - m,
                w,
                h,
            )
            window.isAlwaysOnTop = true
        } else {
            val (placement, bounds) = saved ?: return@LaunchedEffect
            saved = null
            window.isAlwaysOnTop = false
            window.minimumSize = NORMAL_MIN_SIZE
            window.bounds = bounds
            if (placement != WindowPlacement.Floating) {
                delay(150)
                state.placement = placement
            }
            if (wasFullscreen) {
                wasFullscreen = false
                delay(150)
                BorderlessFullscreen.set(window, true)
            }
            window.toFront()
        }
    }
}

/** Управление поверх видео в мини-окне: клик — пауза, двойной клик или кнопка — вернуть окно. */
@Composable
fun PictureInPictureControls() {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    var playing by remember { mutableStateOf(DesktopAppHooks.isPlaying()) }
    LaunchedEffect(Unit) {
        while (true) {
            playing = DesktopAppHooks.isPlaying()
            delay(250)
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .hoverable(hover)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        DesktopAppHooks.playPause()
                        playing = DesktopAppHooks.isPlaying()
                    },
                    onDoubleTap = { exitPictureInPicture() },
                )
            },
    ) {
        AnimatedVisibility(
            visible = hovered || !playing,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f))) {
                PipButton(
                    onClick = {
                        DesktopAppHooks.playPause()
                        playing = DesktopAppHooks.isPlaying()
                    },
                    modifier = Modifier.align(Alignment.Center).size(56.dp),
                ) {
                    Icon(
                        if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playing) "Пауза" else "Смотреть",
                        modifier = Modifier.size(32.dp),
                    )
                }
                PipButton(
                    onClick = ::exitPictureInPicture,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(40.dp),
                ) {
                    Icon(Icons.Filled.OpenInFull, contentDescription = "Вернуть окно (Esc)")
                }
            }
        }
    }
}

@Composable
private fun PipButton(onClick: () -> Unit, modifier: Modifier, content: @Composable () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        shape = CircleShape,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = Color.Black.copy(alpha = 0.6f),
            contentColor = Color.White,
        ),
        modifier = modifier,
        content = content,
    )
}

fun exitPictureInPicture() {
    MobilePlayerPipController.isInPictureInPictureMode = false
}
